package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Base de todos los parásitos: no se atacan entre sí, contagian al golpear y alimentan la evolución. */
public abstract class Parasite extends Monster {
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> MUTATIONS =
        net.minecraft.network.syncher.SynchedEntityData.defineId(Parasite.class, net.minecraft.network.syncher.EntityDataSerializers.INT);

    /** Ticks que lleva siendo absorbido por un capullo de fusión (0 = no se está fusionando). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> FUSE =
        net.minecraft.network.syncher.SynchedEntityData.defineId(Parasite.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** Ticks restantes de su animación de nacimiento (0 = ya nació). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> BIRTH =
        net.minecraft.network.syncher.SynchedEntityData.defineId(Parasite.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** Etapa evolutiva individual: 0 primitivo, 1 adaptado, 2 puro. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> EVO =
        net.minecraft.network.syncher.SynchedEntityData.defineId(Parasite.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** Ticks restantes levantándose del suelo tras la conversión (0 = de pie). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> RISE =
        net.minecraft.network.syncher.SynchedEntityData.defineId(Parasite.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    public static final int FUSE_TICKS = 60, BIRTH_TICKS = 40, RISE_TICKS = 70;
    public static final int[] EVO_XP = {0, 8, 20};
    private int evoXp, abilityCooldown = 100;
    private boolean nearPlayer = true;
    /** En reposo: sin jugadores a 64 bloques ni nada que hacer, no piensa ni se mueve hasta que algo lo despierte. */
    private boolean resting;
    private int awakeUntil;
    static boolean benchNear, restEnabled = true;   // solo los cambia el banco de rendimiento
    private java.util.@org.jspecify.annotations.Nullable UUID cocoon;
    private boolean aiLocked;

    protected Parasite(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public boolean isResting() { return resting && getNavigation().isDone(); }
    /** Los jefes y los que trabajan solos (Recolector) nunca reposan. */
    protected boolean canRest() { return !hasIntro(); }

    @Override public void tick() {
        if (!(level() instanceof ServerLevel)) { super.tick(); return; }
        long start = System.nanoTime();
        super.tick();
        Rendimiento.add(Rendimiento.PARASITOS, start);
    }

    /** En reposo se salta la IA y el movimiento vanilla (objetivos, caminos y física de andar), que es casi todo su costo. */
    @Override public boolean isEffectiveAi() { return super.isEffectiveAi() && !(resting && getNavigation().isDone()); }

    private void updateRest(ServerLevel level) {
        nearPlayer = benchNear || level.getNearestPlayer(this, 64) != null;
        boolean rest = restEnabled && !nearPlayer && canRest() && getTarget() == null && tickCount > awakeUntil && getNavigation().isDone()
            && onGround() && !isInWater() && !isOnFire() && !isPassenger() && !isVehicle();
        if (rest && !resting) setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        resting = rest;
    }

    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MUTATIONS, 0);
        builder.define(FUSE, 0);
        builder.define(BIRTH, 0);
        builder.define(EVO, 0);
        builder.define(RISE, 0);
    }

    // ---- Evolución por especie ----
    public int evoStage() { return entityData.get(EVO); }
    /** Jefes, nodos y capullos no evolucionan individualmente. */
    protected boolean canEvolve() { return true; }
    /** Jefes: presentación con título la primera vez que un jugador se acerca. */
    protected boolean hasIntro() { return false; }

    public void addEvoXp(int amount) {
        if (!canEvolve() || evoStage() >= 2 || !Config.get(Config.SPECIES_EVOLUTION, true)) return;
        evoXp += amount;
        if (evoXp >= EVO_XP[evoStage() + 1]) evolve();
    }

    /** Sube de etapa con una breve animación (tiembla y crece) y aplica sus mejoras. */
    public void evolve() {
        int stage = evoStage() + 1;
        entityData.set(EVO, stage);
        var key = Parasitafilia.id("evo_" + stage);
        double hp = stage == 1 ? 0.3 : 0.7, dmg = stage == 1 ? 0.2 : 0.5, size = stage == 1 ? 0.1 : 0.25;
        addEvoModifier(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, key, hp);
        addEvoModifier(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, key, dmg);
        addEvoModifier(net.minecraft.world.entity.ai.attributes.Attributes.SCALE, key, size);
        setHealth(getMaxHealth());
        entityData.set(BIRTH, 30);
        lockAi(true);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), 40, getBbWidth() / 2, getBbHeight() / 2, getBbWidth() / 2, 0.1);
            playSound(ParasiteSounds.RUGIDO_REINA.get(), 1.2f, 1.4f - stage * 0.2f);
        }
    }

    private void addEvoModifier(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, net.minecraft.resources.Identifier key, double value) {
        var inst = getAttribute(attr);
        if (inst != null && !inst.hasModifier(key)) inst.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
            key, value, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    // ---- Alimentarse de la colmena: heridos, buscan biomasa y la absorben para curarse ----
    private net.minecraft.core.BlockPos feedPos;
    private int feedTicks, feedCooldown;
    public static final int FEED_TICKS = 40;

    /** ¿Puede esta forma curarse comiendo biomasa? (los jefes no). */
    protected boolean canFeed() { return canEvolve(); }
    public boolean isFeeding() { return feedTicks > 0; }

    /** Busca el bloque de biomasa más cercano (radio horizontal r, ±4 en altura). */
    protected net.minecraft.core.BlockPos findBiomass(ServerLevel level, int r) {
        net.minecraft.core.BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        var o = blockPosition();
        for (var p : net.minecraft.core.BlockPos.betweenClosed(o.offset(-r, -4, -r), o.offset(r, 4, r))) {
            if (!BiomasaBlock.isHiveBlock(level.getBlockState(p))) continue;
            double d = p.distSqr(o);
            if (d < bestD) { bestD = d; best = p.immutable(); }
        }
        return best;
    }

    /** Lógica de alimentación. Devuelve true mientras esté ocupado comiendo (bloquea el resto de su IA). */
    protected boolean tickFeeding(ServerLevel level, boolean wants) {
        if (feedTicks > 0) {
            if (feedPos == null || !BiomasaBlock.isHiveBlock(level.getBlockState(feedPos))) { feedTicks = 0; feedPos = null; return false; }
            getNavigation().stop();
            getLookControl().setLookAt(feedPos.getX() + 0.5, feedPos.getY() + 0.5, feedPos.getZ() + 0.5);
            if (feedTicks % 5 == 0) {
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, level.getBlockState(feedPos)),
                    feedPos.getX() + 0.5, feedPos.getY() + 1, feedPos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.1);
                playSound(net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(), 0.8f, 0.6f + random.nextFloat() * 0.2f);
            }
            if (--feedTicks == 0) {
                // En la dimensión colmena el suelo se regenera: no se gasta
                if (!level.dimension().equals(Colmena.DIMENSION)) level.setBlock(feedPos, net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 3);
                onBiomassEaten(level);
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, getX(), getY(1.0), getZ(), 2, 0.3, 0.2, 0.3, 0);
                feedPos = null;
                feedCooldown = 40;
            }
            return true;
        }
        if (!wants || --feedCooldown > 0) { if (!wants) feedPos = null; return false; }
        if (feedPos == null || !BiomasaBlock.isHiveBlock(level.getBlockState(feedPos))) {
            feedPos = findBiomass(level, 12);
            if (feedPos == null) { feedCooldown = 60; return false; }
        }
        if (distanceToSqr(feedPos.getX() + 0.5, feedPos.getY() + 1, feedPos.getZ() + 0.5) <= 4.5) {
            feedTicks = FEED_TICKS;
            return true;
        }
        if (tickCount % 10 == 0) getNavigation().moveTo(feedPos.getX() + 0.5, feedPos.getY() + 1, feedPos.getZ() + 0.5, 1.15);
        setTarget(null);
        return true;
    }

    /** Qué pasa al terminar de absorber un bloque. Por defecto: recupera el 30 % de su vida. */
    protected void onBiomassEaten(ServerLevel level) { heal(getMaxHealth() * 0.3f); }

    /** Herido (≤40 %) y sin jugadores a menos de 8 bloques: se va a comer. */
    private boolean wantsToFeed(ServerLevel level) {
        return canFeed() && getHealth() <= getMaxHealth() * 0.4f && !isFusing() && level.getNearestPlayer(this, 8) == null;
    }

    /** Habilidad de la forma pura (cada ~5 s con objetivo). Por defecto: aura de contagio. */
    protected void pureAbility(ServerLevel level, LivingEntity target) {
        for (var e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3), e -> !(e instanceof Parasite) && e.isAlive()))
            Parasitafilia.infect(e, this, 300, 1);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY(0.5), getZ(), 30, 1.5, 0.5, 1.5, 0);
    }

    // ---- Conversión visible: el cadáver se levanta ----
    public int riseTicks() { return entityData.get(RISE); }
    /** 1 = recién caído en el suelo, 0 = de pie. */
    public float riseProgress(float partial) { return riseTicks() > 0 ? Math.max(0f, (riseTicks() - partial) / RISE_TICKS) : 0f; }

    public void startRising() {
        entityData.set(RISE, RISE_TICKS);
        lockAi(true);
    }

    // ---- Fusión animada ----
    public int fuseTicks() { return entityData.get(FUSE); }
    public int birthTicks() { return entityData.get(BIRTH); }
    public boolean isFusing() { return fuseTicks() > 0; }
    /** 0..1: cuánto avanzó su absorción (para encoger y temblar en el cliente). */
    public float fuseProgress(float partial) { return isFusing() ? Math.min(1f, (fuseTicks() + partial) / FUSE_TICKS) : 0f; }
    /** 0..1: cuánto le falta para terminar de nacer (1 = recién salido). */
    public float birthProgress(float partial) { return birthTicks() > 0 ? Math.max(0f, (birthTicks() - partial) / BIRTH_TICKS) : 0f; }

    /** Empieza a ser arrastrado hacia un capullo de fusión. */
    public void startFusing(CapulloFusion capullo) {
        cocoon = capullo.getUUID();
        entityData.set(FUSE, 1);
        lockAi(true);
        super.setTarget(null);
        getNavigation().stop();
    }

    /** Inicia la animación de nacimiento (sale del capullo creciendo, sin atacar). */
    public void startBirth() {
        entityData.set(BIRTH, BIRTH_TICKS);
        lockAi(true);
    }

    private void lockAi(boolean lock) { aiLocked = lock; setNoAi(lock); }

    /** Avanza la fusión o el nacimiento; devuelve true si el parásito está "ocupado" este tick. */
    private boolean tickFusion(ServerLevel level) {
        if (riseTicks() > 0) {
            int r = riseTicks() - 1;
            entityData.set(RISE, r);
            // Si lo queman antes de levantarse, no se levanta
            if (isOnFire()) { hurtServer(level, level.damageSources().inFire(), 1000); return true; }
            if (r % 10 == 0) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK, getX(), getY(0.2), getZ(), 6, getBbWidth() / 2, 0.1, getBbWidth() / 2, 0.02);
                playSound(net.minecraft.sounds.SoundEvents.SLIME_SQUISH_SMALL, 0.7f, 0.5f + random.nextFloat() * 0.3f);
            }
            if (r == 0) {
                lockAi(false);
                playSound(getAmbientSound() == null ? ParasiteSounds.GRUNIDO.get() : getAmbientSound(), 1.5f, 0.6f);
            }
            return true;
        }
        if (birthTicks() > 0) {
            int b = birthTicks() - 1;
            entityData.set(BIRTH, b);
            if (b % 8 == 0) level.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), 12, getBbWidth() / 2, getBbHeight() / 3, getBbWidth() / 2, 0.05);
            if (b == 0) {
                lockAi(false);
                playSound(ParasiteSounds.RUGIDO_REINA.get(), 2.5f, 1.2f);
            }
            return true;
        }
        if (!isFusing()) return false;
        var target = cocoon == null ? null : level.getEntity(cocoon);
        if (!(target instanceof CapulloFusion capullo) || !capullo.isAlive()) {
            // El capullo murió: la fusión se interrumpe y el parásito vuelve en sí, aturdido
            entityData.set(FUSE, 0);
            cocoon = null;
            lockAi(false);
            addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 60, 2));
            return false;
        }
        int t = fuseTicks() + 1;
        entityData.set(FUSE, t);
        var to = capullo.position().subtract(position());
        double pull = 0.03 + 0.07 * t / FUSE_TICKS;
        setPos(position().add(to.scale(pull)));
        setYRot(getYRot() + (random.nextFloat() - 0.5f) * 20);
        yBodyRot = getYRot();
        if (t % 4 == 0) {
            // Hilos de carne entre el parásito y el capullo
            for (int i = 1; i < 8; i++) {
                var at = position().add(0, getBbHeight() / 2, 0).add(to.add(0, capullo.getBbHeight() / 2 - getBbHeight() / 2, 0).scale(i / 8.0));
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
            }
        }
        if (t % 10 == 0) playSound(net.minecraft.sounds.SoundEvents.SLIME_SQUISH, 0.8f, 0.5f + t / (float) FUSE_TICKS);
        if (t >= FUSE_TICKS || to.lengthSqr() < 0.3) {
            capullo.absorb(this);
            discard();
        }
        return true;
    }

    public int mutations() { return entityData.get(MUTATIONS); }
    public boolean has(Mutation m) { return m.in(mutations()); }

    /** Fija las mutaciones (al nacer) y aplica sus atributos. */
    public void mutate(int mask) {
        entityData.set(MUTATIONS, mask);
        Mutation.apply(this, mask);
        if (has(Mutation.COMANDANTE)) setGlowingTag(true);
    }

    @Override public net.minecraft.network.chat.Component getName() {
        var base = super.getName();
        if (hasCustomName()) return base;
        net.minecraft.network.chat.Component named = evoStage() > 0
            ? net.minecraft.network.chat.Component.translatable("parasitafilia.evo_name." + evoStage(), base) : base;
        if (mutations() == 0) return named;
        return net.minecraft.network.chat.Component.translatable("parasitafilia.mutated_name", named, Mutation.describe(mutations()));
    }

    /** Puntos de evolución que gana la colmena cuando este parásito mata algo. */
    public int killValue() { return 10; }
    /** Duración base del contagio que provoca (ticks). */
    protected int infectionTicks() { return 600; }
    /** Fase mínima para aparecer de forma natural. */
    public abstract int requiredPhase();

    protected int phase() {
        return level() instanceof ServerLevel server ? Evolution.phaseAt(server, blockPosition()) : 0;
    }

    @Override protected void registerGoals() {
        if (shouldFloat()) goalSelector.addGoal(0, new FloatGoal(this));
        addAttackGoals();
        addWanderGoals();
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Parasite.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
            (target, level) -> !isOneOfThem(target) && perceives(target)));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Animal.class, 20, true, false,
            (target, level) -> Evolution.phaseAt(level, target.blockPosition()) >= 1));
    }

    protected boolean shouldFloat() { return true; }

    protected void addWanderGoals() {
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
    }

    // ---- Devorar y mutar ----
    private int devoured;

    /** Si este parásito puede mutar en Bruto tras devorar víctimas (fase 3+). */
    protected boolean canMutate() { return false; }

    /** Llamado cuando este parásito mata a algo. */
    public void onDevour(ServerLevel level, LivingEntity victim) {
        devoured++;
        addEvoXp(victim instanceof Player ? 6 : 3);
        heal(4);
        if (canMutate() && devoured >= 3 && Evolution.phaseAt(level, blockPosition()) >= 3 && random.nextInt(3) == 0) mutateIntoBrute(level);
    }

    protected void mutateIntoBrute(ServerLevel level) {
        var bruto = ParasiteEntities.BRUTO.get().create(level, EntitySpawnReason.CONVERSION);
        if (bruto == null) return;
        bruto.snapTo(getX(), getY(), getZ(), getYRot(), getXRot());
        if (hasCustomName()) bruto.setCustomName(getCustomName());
        bruto.setTarget(getTarget());
        level.addFreshEntity(bruto);
        level.playSound(null, blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, getSoundSource(), 1.2f, 0.5f);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, getX(), getY(1), getZ(), 1, 0, 0, 0, 0);
        discard();
    }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Devoured", devoured);
        out.putInt("Mutations", mutations());
        out.putBoolean("FusionLock", aiLocked);
        out.putInt("Evo", evoStage());
        out.putInt("EvoXp", evoXp);
    }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        devoured = in.getIntOr("Devoured", 0);
        entityData.set(MUTATIONS, in.getIntOr("Mutations", 0));
        if (in.getBooleanOr("FusionLock", false)) setNoAi(false);
        entityData.set(EVO, in.getIntOr("Evo", 0));
        evoXp = in.getIntOr("EvoXp", 0);
    }

    /** Sigilo: agachado solo te notan a 7 bloques; con el neutralizador de olor, a 5. */
    protected boolean perceives(LivingEntity target) {
        if (target == getLastHurtByMob()) return true;
        double d = distanceTo(target);
        if (target.hasEffect(Parasitafilia.SIN_OLOR)) return d < 5;
        if (target.isCrouching()) return d < 7;
        return true;
    }

    /** Rastro de sangre: huelen a jugadores heridos (≤40 % de vida) a 48 bloques. */
    private void trackScent(ServerLevel level) {
        if (this instanceof Recolector) return;
        for (var p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(48), pl -> !pl.isCreative() && !pl.isSpectator()
                && pl.getHealth() <= pl.getMaxHealth() * 0.4f && !isOneOfThem(pl) && !pl.hasEffect(Parasitafilia.SIN_OLOR))) {
            setTarget(p);
            getNavigation().moveTo(p, 1.1);
            return;
        }
    }

    /** Un jugador en la última etapa del contagio es ignorado: "es uno de ellos". */
    public static boolean isOneOfThem(LivingEntity target) {
        if (target instanceof Player player && Simbiosis.is(player)) return true;
        var effect = target.getEffect(Parasitafilia.CONTAGIO);
        return effect != null && effect.getAmplifier() >= 4;
    }

    // ---- Mente colmena (fase 4+): avisa a los parásitos cercanos al ver a un jugador ----
    private int lastAlert = -1000;

    @Override public void setTarget(@org.jspecify.annotations.Nullable LivingEntity target) {
        if (target != null && (isFusing() || birthTicks() > 0 || riseTicks() > 0)) return;
        LivingEntity previous = getTarget();
        if (target != null) resting = false;
        super.setTarget(target);
        if (target instanceof Player player && previous != target && level() instanceof ServerLevel level
            && tickCount - lastAlert > 100 && (Evolution.phaseAt(level, blockPosition()) >= 4 || Clima.bloodMoon(level))) {
            lastAlert = tickCount;
            for (var other : level.getEntitiesOfClass(Parasite.class, getBoundingBox().inflate(24), p -> p != this && p.getTarget() == null)) {
                other.lastAlert = other.tickCount;
                other.setTargetQuietly(player);
            }
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SCULK_SOUL, getX(), getY(1.1), getZ(), 4, 0.2, 0.2, 0.2, 0.02);
        }
    }

    void setTargetQuietly(@org.jspecify.annotations.Nullable LivingEntity target) { if (target != null) resting = false; super.setTarget(target); }

    // ---- Adaptación y bonificaciones de daño ----
    @Override public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (source.getEntity() instanceof Parasite && !(source.getEntity() == this)) return false;
        Evolution.Adapt type = classify(source);
        if (type != null && Config.get(Config.ADAPTATION, true)) {
            int adapt = Evolution.get(level).adaptation(type);
            amount *= 1 - 0.2f * adapt;
        }
        if (source.getEntity() instanceof Player player) amount *= Research.damageMultiplier(player);
        resting = false;                 // un golpe, aunque venga de lejos, lo despierta 10 s
        awakeUntil = tickCount + 200;
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && type != null && source.getEntity() instanceof Player) Evolution.get(level).recordDamage(level.getServer(), type, amount);
        return hurt;
    }

    static Evolution.Adapt classify(net.minecraft.world.damagesource.DamageSource source) {
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) return Evolution.Adapt.FUEGO;
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) return Evolution.Adapt.EXPLOSION;
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) return Evolution.Adapt.PROYECTIL;
        if (source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC) || source.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC)) return Evolution.Adapt.MAGIA;
        if (source.getEntity() != null && source.getEntity() == source.getDirectEntity()) return Evolution.Adapt.CUERPO_A_CUERPO;
        return null;
    }

    // ---- Raíces y fusión ----
    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || !isAlive()) return;
        if (tickFusion(level)) return;
        // Comer biomasa va antes del reposo: un herido se cura aunque no haya nadie cerca
        if (tickFeeding(level, wantsToFeed(level))) return;
        if ((tickCount + getId()) % 40 == 0) updateRest(level);
        if (hasIntro() && tickCount % 20 == 0)
            for (var pl : level.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class, getBoundingBox().inflate(40), pl -> !pl.isSpectator()))
                Avisos.bossIntro(pl, this);
        if (!nearPlayer && !(this instanceof JefeBase) && !(this instanceof Nodo)) return;
        if (tickCount % 2400 == 0) addEvoXp(1);
        if (evoStage() >= 2 && getTarget() != null && --abilityCooldown <= 0) {
            abilityCooldown = 100 + random.nextInt(40);
            pureAbility(level, getTarget());
        }
        if (tickCount % 40 == 0 && getTarget() == null) trackScent(level);
        if (has(Mutation.REGENERADOR) && tickCount % 30 == 0) heal(1);
        if (has(Mutation.COMANDANTE) && tickCount % 100 == 0) {
            for (var other : level.getEntitiesOfClass(Parasite.class, getBoundingBox().inflate(16), p -> p != this)) {
                other.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.STRENGTH, 140, 0));
                other.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 140, 0));
                if (other.getTarget() == null && getTarget() != null) other.setTargetQuietly(getTarget());
            }
        }
        if (tickCount % 200 != 0) return;
        int phase = Evolution.phaseAt(level, blockPosition());
        if (canRoot() && phase >= 2 && Config.get(Config.NODES, true) && random.nextInt(12) == 0
            && level.getBlockState(blockPosition().below()).is(Parasitafilia.BIOMASA.get())
            && level.getEntitiesOfClass(Nodo.class, getBoundingBox().inflate(48)).isEmpty()) {
            var nodo = ParasiteEntities.NODO.get().spawn(level, blockPosition(), EntitySpawnReason.CONVERSION);
            if (nodo != null) {
                level.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.SCULK_SHRIEKER_SHRIEK, getSoundSource(), 2, 0.5f);
                discard();
            }
        }
    }

    /** Si este parásito puede echar raíces para formar un nodo. */
    protected boolean canRoot() { return false; }

    protected void addAttackGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
    }

    @Override public boolean canAttack(LivingEntity target) {
        return !(target instanceof Parasite) && super.canAttack(target);
    }

    @Override public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (!super.doHurtTarget(level, target)) return false;
        if (target instanceof LivingEntity victim && !(victim instanceof Parasite)) {
            int phase = Evolution.phaseAt(level, blockPosition());
            int amp = phase / 2 + (level.getDifficulty() == Difficulty.HARD ? 1 : 0);
            Parasitafilia.infect(victim, this, infectionTicks() + phase * 200, Math.min(amp, 3));
            mutationBite(victim);
            onSuccessfulBite(level, victim);
        }
        return true;
    }

    protected void onSuccessfulBite(ServerLevel level, LivingEntity victim) {}

    /** Efectos de las mutaciones al morder. */
    private void mutationBite(LivingEntity victim) {
        if (has(Mutation.VENENOSO)) victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 120, 1), this);
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        if (has(Mutation.EXPLOSIVO))
            level.explode(this, getX(), getY(), getZ(), 2.0f, Level.ExplosionInteraction.NONE);
        if (has(Mutation.COMANDANTE)) {
            // Sin su comandante, la manada se desorganiza
            for (var other : level.getEntitiesOfClass(Parasite.class, getBoundingBox().inflate(16), p -> p != this)) {
                other.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 200, 1));
                other.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 200, 1));
                other.setTargetQuietly(null);
            }
        }
    }

    @Override public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance effect) {
        return !effect.is(Parasitafilia.CONTAGIO) && super.canBeAffected(effect);
    }

    @Override protected SoundEvent getAmbientSound() { return ParasiteSounds.GRUNIDO.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return ParasiteSounds.DOLOR.get(); }
    @Override protected SoundEvent getDeathSound() { return ParasiteSounds.MUERTE.get(); }
    @Override public float getVoicePitch() { return super.getVoicePitch() * 0.7f; }

    /** Regla de aparición natural: oscuridad como un monstruo y fase suficiente (desde fase 3 también de día). */
    public static boolean checkSpawn(EntityType<? extends Monster> type, ServerLevelAccessor accessor, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (accessor.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (Config.dimensionBlocked(accessor.getLevel())) return false;
        if (reason == EntitySpawnReason.NATURAL && random.nextDouble() > Config.get(Config.SPAWN_CHANCE, 1.0) * Regulador.spawns(accessor.getLevel())) return false;
        if ((reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION)
            && (Regulador.dormant(accessor.getLevel()) || Regulador.safeSpot(accessor.getLevel(), pos))) return false;
        if (reason == EntitySpawnReason.NATURAL && accessor.getEntitiesOfClass(Parasite.class,
                new net.minecraft.world.phys.AABB(pos).inflate(48), p -> true).size() >= Config.get(Config.MAX_NEARBY, 30) * (Clima.bloodMoon(accessor.getLevel()) ? 2 : 1)) return false;
        int phase = Evolution.phaseAt(accessor.getLevel(), pos);
        if (phase < ParasiteEntities.requiredPhase(type)) return false;
        // Solo surgen donde ya hay infección: zonas infectadas, biomas teñidos o cerca de un foco subterráneo
        boolean natural = reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION;
        if (natural && !Focos.infectedHere(accessor.getLevel(), pos)) return false;
        boolean moon = Clima.bloodMoon(accessor.getLevel());
        if (!moon && !EntitySpawnReason.isSpawner(reason) && reason == EntitySpawnReason.NATURAL && random.nextInt(5) > Math.max(1, phase)) return false;
        return phase >= 3
            ? Monster.checkAnyLightMonsterSpawnRules(type, accessor, reason, pos, random)
            : Monster.checkMonsterSpawnRules(type, accessor, reason, pos, random);
    }
}
