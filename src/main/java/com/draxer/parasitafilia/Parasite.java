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

    protected Parasite(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MUTATIONS, 0);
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
        if (hasCustomName() || mutations() == 0) return base;
        return net.minecraft.network.chat.Component.translatable("parasitafilia.mutated_name", base, Mutation.describe(mutations()));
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
            (target, level) -> !isOneOfThem(target)));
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
    }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        devoured = in.getIntOr("Devoured", 0);
        entityData.set(MUTATIONS, in.getIntOr("Mutations", 0));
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
        LivingEntity previous = getTarget();
        super.setTarget(target);
        if (target instanceof Player player && previous != target && level() instanceof ServerLevel level
            && tickCount - lastAlert > 100 && Evolution.phaseAt(level, blockPosition()) >= 4) {
            lastAlert = tickCount;
            for (var other : level.getEntitiesOfClass(Parasite.class, getBoundingBox().inflate(24), p -> p != this && p.getTarget() == null)) {
                other.lastAlert = other.tickCount;
                other.setTargetQuietly(player);
            }
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SCULK_SOUL, getX(), getY(1.1), getZ(), 4, 0.2, 0.2, 0.2, 0.02);
        }
    }

    void setTargetQuietly(@org.jspecify.annotations.Nullable LivingEntity target) { super.setTarget(target); }

    // ---- Adaptación y bonificaciones de daño ----
    @Override public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (source.getEntity() instanceof Parasite && !(source.getEntity() == this)) return false;
        Evolution.Adapt type = classify(source);
        if (type != null && Config.get(Config.ADAPTATION, true)) {
            int adapt = Evolution.get(level).adaptation(type);
            amount *= 1 - 0.2f * adapt;
        }
        if (source.getEntity() instanceof Player player) amount *= Research.damageMultiplier(player);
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
        if (reason == EntitySpawnReason.NATURAL && random.nextDouble() > Config.get(Config.SPAWN_CHANCE, 1.0)) return false;
        if (reason == EntitySpawnReason.NATURAL && accessor.getEntitiesOfClass(Parasite.class,
                new net.minecraft.world.phys.AABB(pos).inflate(48), p -> true).size() >= Config.get(Config.MAX_NEARBY, 30)) return false;
        int phase = Evolution.phaseAt(accessor.getLevel(), pos);
        if (phase < ParasiteEntities.requiredPhase(type)) return false;
        if (!EntitySpawnReason.isSpawner(reason) && reason == EntitySpawnReason.NATURAL && random.nextInt(5) > phase) return false;
        return phase >= 3
            ? Monster.checkAnyLightMonsterSpawnRules(type, accessor, reason, pos, random)
            : Monster.checkMonsterSpawnRules(type, accessor, reason, pos, random);
    }
}
