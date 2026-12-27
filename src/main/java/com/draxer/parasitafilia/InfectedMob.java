package com.draxer.parasitafilia;

import static com.draxer.parasitafilia.InfectedRoster.*;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Versión infectada de un mob vanilla. Usa el cuerpo del mob original (renderizado en el cliente con
 * un "doble" vanilla) cubierto de tejido parasitario, y el comportamiento de su arquetipo.
 */
public class InfectedMob extends Parasite implements RangedAttackMob {
    /** 0 = normal, 1 = cargando estallido (creeper), 2 = embestida (jefes). */
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(InfectedMob.class, EntityDataSerializers.INT);
    /** Etapa del creeper monstruoso: 0 normal, 1 Abominación, 2 Coloso (se reforma al estallar). */
    private static final EntityDataAccessor<Integer> CREEPER_TIER = SynchedEntityData.defineId(InfectedMob.class, EntityDataSerializers.INT);
    private int reformMass;
    /** Rasgos de lo que ha devorado (máscara de {@link Rasgos}). */
    private static final EntityDataAccessor<Integer> TRAITS = SynchedEntityData.defineId(InfectedMob.class, EntityDataSerializers.INT);
    private int devoured;
    private @Nullable LivingEntity prey;
    /** Lo que su vida "debería" ser por encima del tope de 1024 de Minecraft: el daño recibido se divide por esto. */
    private float toughness = 1;

    private int fuse;
    // ---- Creeper monstruoso: patas-lanza ----
    /** Acción sincronizada: 10+i = pata i levantada (preparando), 30+i = pata i clavándose. */
    public static final int SPEAR_WINDUP = 10, SPEAR_STRIKE = 30, SPEAR_WINDUP_TICKS = 14, SPEAR_RANGE = 7;
    private int spearLeg = -1, spearTicks, spearCooldown = 40;

    /** Qué patas extra tiene cada creeper (2 a 6 por lado según su id). Lo usan el servidor y el modelo. */
    public static boolean creeperLegShown(int seed, int i, int tier) {
        if (tier >= 1) return true;   // la Abominación y el Coloso tienen las doce
        int count = 2 + (i % 2 == 0 ? Math.floorMod(seed, 5) : Math.floorMod(seed / 5, 5));
        int k = i / 2;
        for (int j = 0; j < count; j++) if (Math.round(j * 5f / Math.max(1, count - 1)) == k) return true;
        return false;
    }

    /** Para la galería de capturas: fija la pose de lanza (preparando o clavando) de la primera pata visible del lado izquierdo. */
    public void showSpearPose(boolean striking) {
        for (int i = 0; i < 12; i += 2) if (creeperLegShown(getId(), i, creeperTier())) {
            setAction((striking ? SPEAR_STRIKE : SPEAR_WINDUP) + i);
            spearLeg = i;
            spearTicks = Integer.MIN_VALUE / 2;   // congelada: nunca llega a golpear ni a soltarse
            return;
        }
    }

    /** Levanta una pata del lado del objetivo, la sostiene temblando y la clava como una lanza. */
    private void tickSpear(ServerLevel level, LivingEntity target) {
        if (spearLeg >= 0) {
            spearTicks++;
            getNavigation().stop();
            if (target != null) getLookControl().setLookAt(target, 30, 30);
            if (spearTicks == SPEAR_WINDUP_TICKS) {
                setAction(SPEAR_STRIKE + spearLeg);
                playSound(SoundEvents.TRIDENT_THROW.value(), 1.5f, 0.6f);
                strike(level, target);
            }
            if (spearTicks >= SPEAR_WINDUP_TICKS + 8) {
                spearLeg = -1;
                setAction(0);
                spearCooldown = 30 + random.nextInt(30);
            }
            return;
        }
        if (--spearCooldown > 0 || target == null || fuse > 0) return;
        double d = Math.sqrt(distanceToSqr(target.getX(), getY(), target.getZ()));
        if (d < 2.5 || d > SPEAR_RANGE * (1 + 0.35 * Math.min(6, creeperTier())) || !hasLineOfSight(target)) return;
        // Lado del objetivo respecto al cuerpo: izquierda (patas pares) o derecha (impares)
        var look = getViewVector(1f);
        var to = target.position().subtract(position());
        boolean left = look.x * to.z - look.z * to.x < 0;
        java.util.List<Integer> legs = new java.util.ArrayList<>();
        for (int i = left ? 0 : 1; i < 12; i += 2) if (creeperLegShown(getId(), i, creeperTier())) legs.add(i);
        if (legs.isEmpty()) return;
        spearLeg = legs.get(random.nextInt(legs.size()));
        spearTicks = 0;
        setAction(SPEAR_WINDUP + spearLeg);
        playSound(SoundEvents.SPIDER_AMBIENT, 1.5f, 0.5f);
    }

    /** El golpe: atraviesa todo lo que haya en la línea hacia el objetivo. */
    private void strike(ServerLevel level, LivingEntity target) {
        if (target == null) return;
        var from = position().add(0, getBbHeight() * 0.75, 0);
        var dir = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(from);
        double len = Math.min(SPEAR_RANGE * (1 + 0.35 * Math.min(6, creeperTier())) + 2, dir.length());
        var unit = dir.normalize();
        var end = from.add(unit.scale(len));
        float damage = (float) (getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 1.6 + evoStage() * 2);
        var box = new net.minecraft.world.phys.AABB(from, end).inflate(1.2);
        float mult = Rasgos.damageMultiplier(creeperTraits());
        for (var e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != this && e.isAlive() && (!(e instanceof Parasite) || e == prey))) {
            var p = e.position().add(0, e.getBbHeight() * 0.5, 0);
            double t = Math.max(0, Math.min(len, p.subtract(from).dot(unit)));
            if (p.distanceTo(from.add(unit.scale(t))) > 1.3) continue;
            if (e == prey) {   // la presa: ensartada y, si muere, devorada
                e.hurtServer(level, damageSources().generic(), damage * mult);
                if (!e.isAlive() || e.isDeadOrDying()) absorb(level, e);
                continue;
            }
            if (e.hurtServer(level, damageSources().mobAttack(this), damage * mult)) {
                e.push(unit.x * 0.9, 0.35, unit.z * 0.9);
                e.hurtMarked = true;
                Parasitafilia.infect(e, this, 200, 0);
                Rasgos.onHit(creeperTraits(), e, creeperTier());
            }
        }
        for (int i = 0; i <= 12; i++) {
            var q = from.add(unit.scale(len * i / 12));
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, q.x, q.y, q.z, 2, 0.05, 0.05, 0.05, 0.05);
        }
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,
            level.getBlockState(net.minecraft.core.BlockPos.containing(end).below())), end.x, end.y, end.z, 15, 0.3, 0.2, 0.3, 0.1);
        playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.5f, 0.5f);
    }
    private int teleportCooldown = 60;

    public InfectedMob(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = has(TANK) ? 25 : has(SMALL) ? 4 : 10;
        if (has(FLY)) {
            moveControl = new FlyingMoveControl<>(this, 20, true);
        }
    }

    // ---- Identidad ----
    public String sourceId() { return ParasiteEntities.sourceId(getType()); }

    /** Mercado oscuro: un simbionte entrega carne parasitaria a un aldeano infectado a cambio de algo robado. */
    private static final net.minecraft.world.item.Item[] MARKET = {
        net.minecraft.world.item.Items.EMERALD, net.minecraft.world.item.Items.IRON_INGOT, net.minecraft.world.item.Items.GOLD_INGOT,
        net.minecraft.world.item.Items.DIAMOND, net.minecraft.world.item.Items.ENDER_PEARL, net.minecraft.world.item.Items.EXPERIENCE_BOTTLE,
        net.minecraft.world.item.Items.GOLDEN_APPLE, net.minecraft.world.item.Items.SADDLE, net.minecraft.world.item.Items.NAME_TAG};

    @Override protected net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!sourceId().equals("villager") || !stack.is(Parasitafilia.CARNE_PARASITARIA.get()) || !Simbiosis.is(player))
            return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level) {
            int need = 4;
            if (stack.getCount() < need) {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("parasitafilia.market.need", need));
                return net.minecraft.world.InteractionResult.FAIL;
            }
            stack.consume(need, player);
            var item = MARKET[random.nextInt(MARKET.length)];
            int count = item == net.minecraft.world.item.Items.EMERALD || item == net.minecraft.world.item.Items.IRON_INGOT ? 2 + random.nextInt(5) : 1;
            if (random.nextInt(6) == 0) { item = Parasitafilia.NUCLEO_EVOLUTIVO.get(); count = 1; }
            var reward = new net.minecraft.world.item.ItemStack(item, count);
            if (!player.getInventory().add(reward)) player.drop(reward, false);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(1.0), getZ(), 6, 0.3, 0.3, 0.3, 0);
            playSound(SoundEvents.VILLAGER_TRADE, 1, 0.5f);
        }
        return net.minecraft.world.InteractionResult.SUCCESS;
    }
    public EntityType<?> sourceType() { return ParasiteEntities.sourceType(getType()); }
    protected boolean has(int flag) { return InfectedRoster.has(ParasiteEntities.sourceId(getType()), flag); }

    @Override public int requiredPhase() { return InfectedRoster.requiredPhase(sourceId()); }
    @Override public int killValue() { return has(BOSS) ? 200 : has(TANK) ? 20 : has(SMALL) ? 6 : 10; }
    @Override protected boolean canMutate() { return has(HUMANOID); }
    @Override protected boolean canRoot() { return !has(BOSS) && !has(FLY); }

    public int action() { return entityData.get(ACTION); }
    public int creeperTier() { return entityData.get(CREEPER_TIER); }

    @Override public net.minecraft.network.chat.Component getName() {
        if (creeperTier() > 0 && !hasCustomName()) return tierName(creeperTier());
        return super.getName();
    }

    public int reformMass() { return reformMass; }
    public int creeperTraits() { return entityData.get(TRAITS); }
    public int devoured() { return devoured; }
    public void setCreeperTraits(int mask, int eaten) {
        entityData.set(TRAITS, mask);
        devoured = eaten;
        applyTraitStats();
    }

    private void applyTraitStats() {
        var key = Parasitafilia.id("creeper_traits");
        int mask = creeperTraits();
        var armor = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        if (armor != null) {
            armor.removeModifier(key);
            if (Rasgos.has(mask, Rasgos.GOLEM)) armor.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(key, 12,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
        }
        var speed = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(key);
            if (Rasgos.has(mask, Rasgos.BESTIA) || Rasgos.has(mask, Rasgos.ARANA)) speed.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(key, 0.25,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    @Override public boolean fireImmune() { return Rasgos.has(creeperTraits(), Rasgos.FUEGO) || super.fireImmune(); }

    /** El creeper reformado caza a otros infectados y asimilados para devorarlos. */
    private void tickHunt(ServerLevel level) {
        if (prey != null && (!prey.isAlive() || prey.distanceToSqr(this) > 40 * 40)) prey = null;
        if (prey == null && tickCount % 20 == 0) {
            double best = Double.MAX_VALUE;
            for (var e : level.getEntitiesOfClass(Parasite.class, getBoundingBox().inflate(24), this::edible)) {
                double d = e.distanceToSqr(this);
                if (d < best) { best = d; prey = e; }
            }
        }
        if (prey == null) return;
        LivingEntity t = getTarget();
        if (t instanceof net.minecraft.world.entity.player.Player && t.isAlive()) return;   // los jugadores primero
        if (tickCount % 10 == 0) getNavigation().moveTo(prey, 1.15);
        getLookControl().setLookAt(prey, 30, 30);
        double reach = getBbWidth() / 2 + prey.getBbWidth() / 2 + 2.5;
        if (tickCount % 20 == 0 && distanceToSqr(prey) < reach * reach) bite(level, prey);
    }

    private boolean edible(Parasite e) {
        if (e == this || !e.isAlive() || e.isNoAi()) return false;
        if (e instanceof InfectedBoss || e instanceof JefeBase) return false;
        if (e instanceof InfectedMob im) return !im.sourceId().equals("creeper") || im.creeperTier() < creeperTier();
        return e instanceof Asimilado;
    }

    /** Mordida con la boca-flor: si la presa muere, se la come. */
    private void bite(ServerLevel level, LivingEntity victim) {
        float dmg = (float) getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 2.5f * Rasgos.damageMultiplier(creeperTraits());
        playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2f, 0.5f);
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Parasitafilia.BIOMASA.get().defaultBlockState()),
            victim.getX(), victim.getY(0.5), victim.getZ(), 30, 0.4, 0.4, 0.4, 0.2);
        victim.hurtServer(level, damageSources().generic(), dmg);
        if (!victim.isAlive() || victim.isDeadOrDying()) absorb(level, victim);
    }

    public void devourForTest(LivingEntity victim) { if (level() instanceof ServerLevel level) { bite(level, victim); } }

    /** Se come a la presa: crece, se cura y toma su rasgo. */
    private void absorb(ServerLevel level, LivingEntity victim) {
        int trait = Rasgos.of(victim);
        int mask = creeperTraits();
        int gained = -1;
        if (victim instanceof InfectedMob im && im.sourceId().equals("creeper")) {
            mask |= im.creeperTraits();              // otro creeper reformado: hereda todo lo que él traía
            reformMass += im.reformMass();
        }
        if (trait >= 0 && !Rasgos.has(mask, trait)) { mask |= 1 << trait; gained = trait; }
        devoured++;
        reformMass += 2 + (victim instanceof Parasite p ? p.evoStage() : 0);
        float frac = getHealth() / getMaxHealth();
        applyCreeperTier(creeperTier(), reformMass);
        setCreeperTraits(mask, devoured);
        setHealth(Math.min(getMaxHealth(), getMaxHealth() * frac + victim.getMaxHealth() * 2));
        level.sendParticles(ParticleTypes.SQUID_INK, victim.getX(), victim.getY(0.5), victim.getZ(), 40, 0.5, 0.5, 0.5, 0.05);
        playSound(SoundEvents.PLAYER_BURP, 3f, 0.4f);
        Rasgos.announce(level, this, victim, gained);
        victim.discard();
        if (victim == prey) prey = null;
    }

    public static net.minecraft.network.chat.MutableComponent tierName(int tier) {
        return tier <= 2 ? net.minecraft.network.chat.Component.translatable("parasitafilia.creeper.tier" + tier)
            : net.minecraft.network.chat.Component.translatable("parasitafilia.creeper.tierN", tier);
    }

    /** Multiplicador de poder: cada reforma multiplica (×1,6) y cada bloque de biomasa devorado en toda su historia suma un 10 %. Sin tope. */
    public static double tierPower(int tier, int mass) { return Math.pow(1.6, tier) * (1 + 0.1 * mass); }

    /** Al reformarse: más grande y fuerte según la etapa y toda la biomasa que comió su carne. */
    public void applyCreeperTier(int tier, int mass) {
        entityData.set(CREEPER_TIER, Math.max(0, tier));
        reformMass = mass;
        double power = tierPower(tier, mass);
        var key = Parasitafilia.id("creeper_tier");
        var hpAttr = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        double baseHp = hpAttr == null ? 20 : hpAttr.getBaseValue();
        // El tamaño crece ×1,2 por etapa, hasta 4 veces (más grande no cabe ni camina por el mundo)
        double size = Math.min(4.0, Math.pow(1.2, tier) * (1 + 0.01 * mass)) - 1;
        for (var e : java.util.Map.of(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, power - 1,
                net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, power - 1,
                net.minecraft.world.entity.ai.attributes.Attributes.SCALE, size,
                net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, 0.6 * tier,
                net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 0.25 * tier).entrySet()) {
            var inst = getAttribute(e.getKey());
            if (inst == null) continue;
            inst.removeModifier(key);
            inst.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(key, e.getValue(),
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        // Minecraft corta la vida máxima en 1024: lo que sobra se vuelve resistencia al daño
        toughness = (float) Math.max(1, baseHp * power / Math.max(1, getMaxHealth()));
        setHealth(getMaxHealth());
    }

    public float toughness() { return toughness; }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (toughness > 1 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) amount /= toughness;
        if (creeperTraits() != 0) {
            amount = Rasgos.onHurt(this, level, creeperTraits(), source, amount);
            if (amount <= 0) return false;
        }
        return super.hurtServer(level, source, amount);
    }
    protected void setAction(int value) { entityData.set(ACTION, value); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, 0);
        builder.define(CREEPER_TIER, 0);
        builder.define(TRAITS, 0);
    }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("CreeperTier", creeperTier());
        out.putInt("ReformMass", reformMass);
        out.putFloat("Toughness", toughness);
        out.putInt("Traits", creeperTraits());
        out.putInt("Devoured", devoured);
    }

    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        int tier = in.getIntOr("CreeperTier", 0);
        if (tier > 0) entityData.set(CREEPER_TIER, tier);
        reformMass = in.getIntOr("ReformMass", 0);
        toughness = in.getFloatOr("Toughness", 1f);
        entityData.set(TRAITS, in.getIntOr("Traits", 0));
        devoured = in.getIntOr("Devoured", 0);
        applyTraitStats();
    }

    // ---- Movimiento ----
    @Override protected PathNavigation createNavigation(Level level) {
        String id = ParasiteEntities.sourceId(getType());
        if (InfectedRoster.has(id, BOSS)) return super.createNavigation(level);
        if (InfectedRoster.has(id, FLY)) {
            var nav = new FlyingPathNavigation(this, level);
            nav.setCanFloat(true);
            return nav;
        }
        if (InfectedRoster.has(id, SWIM)) return new AmphibiousPathNavigation(this, level);
        return super.createNavigation(level);
    }

    @Override protected boolean shouldFloat() { return !InfectedRoster.has(ParasiteEntities.sourceId(getType()), SWIM); }
    @Override public boolean canBreatheUnderwater() { return true; }

    @Override public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return !has(FLY) && super.causeFallDamage(distance, multiplier, source);
    }

    @Override protected void addWanderGoals() {
        String id = ParasiteEntities.sourceId(getType());
        if (InfectedRoster.has(id, BOSS)) return;
        if (InfectedRoster.has(id, FLY)) goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        else if (InfectedRoster.has(id, SWIM)) {
            goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 40));
            goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        } else goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
    }

    @Override protected void addAttackGoals() {
        String id = ParasiteEntities.sourceId(getType());
        if (InfectedRoster.has(id, BOSS)) return;
        if (InfectedRoster.has(id, SMALL) && !InfectedRoster.has(id, FLY) && !InfectedRoster.has(id, SWIM))
            goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.4f));
        if (InfectedRoster.has(id, RANGED)) {
            goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 35, 55, InfectedRoster.has(id, FLY) ? 20f : 14f));
        } else {
            goalSelector.addGoal(2, new MeleeAttackGoal(this, InfectedRoster.has(id, TANK) ? 1.0 : 1.15, false));
        }
    }

    @Override public void performRangedAttack(LivingEntity target, float power) {
        Escupidor.spit(this, target, has(FLY) ? 1.6f : 1.3f);
        if (has(TANK) || sourceId().equals("ghast")) Escupidor.spit(this, target, 1.1f);
    }

    @Override protected void onSuccessfulBite(ServerLevel level, LivingEntity victim) {
        if (has(TANK)) Bruto.smash(this, level, victim, random.nextInt(3) == 0);
    }

    // ---- Comportamientos especiales ----
    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            tickRenderDummy();
            return;
        }
        if (!(level() instanceof ServerLevel server)) return;
        if (isFusing() || birthTicks() > 0) return;
        LivingEntity target = getTarget();
        // El enderman infectado se lleva la colmena al End en cuanto puede
        if (sourceId().equals("enderman") && !isNoAi() && tickCount % 20 == 0) {
            if (server.dimension().equals(Level.END)) EndInfeccion.fromWithin(server, this);
            else if (tickCount > 400 && !EndInfeccion.infected(server.getServer())) { EndInfeccion.cross(server, this); return; }
            else if (tickCount > 400 && random.nextInt(30) == 0) { EndInfeccion.cross(server, this); return; }
        }
        if (sourceId().equals("creeper")) {
            LivingEntity spearAt = target;
            if (creeperTier() > 0 && !isNoAi()) {
                tickHunt(server);
                if (!(target instanceof net.minecraft.world.entity.player.Player) && prey != null) spearAt = prey;
                if (tickCount % 20 == 0) Rasgos.tickSecond(this, server, creeperTraits(), tickCount / 20, target);
            }
            tickSpear(server, spearAt);
        }
        if (has(EXPLODE) && spearLeg < 0) {
            boolean close = target != null && distanceToSqr(target) < 9 && hasLineOfSight(target);
            fuse = Math.max(0, fuse + (close ? 1 : -1));
            setAction(fuse > 0 ? 1 : 0);
            if (fuse == 1 && close) playSound(SoundEvents.CREEPER_PRIMED, 1, 0.5f);
            if (fuse >= 30) burst(server);
        }
        if (tickCount % 400 == 0 && !has(BOSS) && !has(TANK) && Evolution.phaseAt(server, blockPosition()) >= 3
            && Config.get(Config.FUSION, true) && random.nextInt(6) == 0) tryFuse(server);
        if (tickCount % 200 == 0 && (sourceId().equals("villager") || sourceId().equals("zombie_villager") || sourceId().equals("wandering_trader"))) {
            // Aldeas infectadas: el contagio se propaga entre aldeanos cercanos
            for (var villager : server.getEntitiesOfClass(net.minecraft.world.entity.npc.villager.AbstractVillager.class, getBoundingBox().inflate(8)))
                Parasitafilia.infect(villager, this, 900, 0);
        }
        if (has(TELEPORT) && target != null && --teleportCooldown <= 0) {
            teleportCooldown = 80 + random.nextInt(80);
            if (distanceToSqr(target) > 36 || random.nextInt(3) == 0) {
                double a = random.nextDouble() * Math.PI * 2;
                double tx = target.getX() + Math.cos(a) * 3, tz = target.getZ() + Math.sin(a) * 3;
                double ox = getX(), oy = getY(), oz = getZ();
                if (randomTeleport(tx, target.getY(), tz, true)) {
                    server.sendParticles(ParticleTypes.PORTAL, ox, oy + 1, oz, 30, 0.3, 0.8, 0.3, 0.1);
                    server.playSound(null, ox, oy, oz, SoundEvents.ENDERMAN_TELEPORT, getSoundSource(), 1, 0.6f);
                }
            }
        }
    }

    /** Fusión: tres o más infectados juntos se funden en un Fusionado. */
    private void tryFuse(ServerLevel level) {
        if (isNoAi()) return;
        var others = level.getEntitiesOfClass(InfectedMob.class, getBoundingBox().inflate(4),
            m -> m != this && m.isAlive() && !m.isNoAi() && !(m instanceof InfectedBoss) && !m.has(TANK) && !m.isFusing() && m.birthTicks() == 0);
        if (others.size() < 2) return;
        var parts = new java.util.ArrayList<Parasite>();
        parts.add(this);
        for (int i = 0; i < Math.min(4, others.size()); i++) parts.add(others.get(i));
        CapulloFusion.begin(level, parts, CapulloFusion.RESULT_FUSIONADO);
    }

    /** Estallido del creeper infectado: explosión, nube de contagio y larvas. */
    public void burstForTest() { if (level() instanceof ServerLevel level) burst(level); }

    private void burst(ServerLevel level) {
        level.explode(this, getX(), getY(), getZ(), 2.5f + Math.min(5, creeperTier()) * 1.5f, Level.ExplosionInteraction.MOB);
        // Dentro de la infección, el creeper estalla en carne que se reforma en algo peor
        if (sourceId().equals("creeper") && !isOnFire() && Focos.infectedHere(level, blockPosition())) {
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Parasitafilia.BIOMASA.get().defaultBlockState()),
                getX(), getY(0.5), getZ(), 200, 2, 2, 2, 0.4);
            Reforma.from(level, this);
            Evolution.addAt(level, blockPosition(), 25);
            discard();
            return;
        }
        playSound(ParasiteSounds.ESTALLIDO.get(), 2, 0.8f);
        var cloud = new AreaEffectCloud(level, getX(), getY(), getZ());
        cloud.setRadius(3.5f);
        cloud.setDuration(200);
        cloud.setRadiusPerTick(-0.01f);
        cloud.setCustomParticle(ParticleTypes.SQUID_INK);
        cloud.addEffect(new MobEffectInstance(Parasitafilia.CONTAGIO, 600, 1));
        level.addFreshEntity(cloud);
        for (int i = 0; i < 3; i++) ParasiteEntities.RASTRERO.get().spawn(level, blockPosition(), EntitySpawnReason.MOB_SUMMONED);
        Evolution.addAt(level, blockPosition(), 15);
        discard();
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (has(SPLIT) && level() instanceof ServerLevel level) {
            int n = 2 + random.nextInt(2);
            for (int i = 0; i < n; i++) ParasiteEntities.RASTRERO.get().spawn(level, blockPosition(), EntitySpawnReason.MOB_SUMMONED);
        }
    }

    // ---- Sonidos según el arquetipo ----
    @Override public float getVoicePitch() { return super.getVoicePitch() * (has(SMALL) ? 0.8f : 0.6f); }

    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        var own = ParasiteSounds.vanilla(sourceId(), "ambient");
        if (own != null) return random.nextInt(3) == 0 ? ParasiteSounds.GRUNIDO.get() : own;
        if (has(TANK)) return SoundEvents.RAVAGER_AMBIENT;
        if (has(HUMANOID)) return SoundEvents.ZOMBIE_VILLAGER_AMBIENT;
        if (has(FLY)) return SoundEvents.PHANTOM_AMBIENT;
        if (has(SWIM)) return SoundEvents.GUARDIAN_AMBIENT;
        if (has(SMALL)) return SoundEvents.SILVERFISH_AMBIENT;
        return SoundEvents.HOGLIN_AMBIENT;
    }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        var own = ParasiteSounds.vanilla(sourceId(), "hurt");
        if (own != null) return own;
        if (has(TANK)) return SoundEvents.RAVAGER_HURT;
        if (has(HUMANOID)) return SoundEvents.ZOMBIE_VILLAGER_HURT;
        if (has(FLY)) return SoundEvents.PHANTOM_HURT;
        if (has(SMALL)) return SoundEvents.SILVERFISH_HURT;
        return SoundEvents.HOGLIN_HURT;
    }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() {
        var own = ParasiteSounds.vanilla(sourceId(), "death");
        if (own != null) return own;
        if (has(TANK)) return SoundEvents.RAVAGER_DEATH;
        if (has(HUMANOID)) return SoundEvents.ZOMBIE_VILLAGER_DEATH;
        if (has(FLY)) return SoundEvents.PHANTOM_DEATH;
        if (has(SMALL)) return SoundEvents.SILVERFISH_DEATH;
        return SoundEvents.HOGLIN_DEATH;
    }

    // ---- Doble vanilla para el renderizado (solo cliente) ----
    /** Copia vanilla del mob original usada solo para dibujarlo; nunca se añade al mundo. */
    public @Nullable Entity renderDummy;
    private boolean dummyTickFails;

    private void tickRenderDummy() {
        if (renderDummy == null) {
            try {
                renderDummy = sourceType().create(level(), EntitySpawnReason.LOAD);
            } catch (Throwable t) {
                if (!dummyTickFails) com.mojang.logging.LogUtils.getLogger().error("[Parasitafilia render] no se pudo crear el doble de {}", sourceType(), t);
                dummyTickFails = true;
            }
            if (renderDummy == null) return;
            // El renderizador de 26.2 lee el ID de la entidad (modelos de ítems, animaciones): el doble usa el del infectado
            renderDummy.setId(getId());
            renderDummy.setPos(getX(), getY(), getZ());
            renderDummy.setOldPosAndRot();
        }
        Entity d = renderDummy;
        d.setOldPosAndRot();
        syncDummy(d);
        // Rendimiento: lejos de la cámara (>80 bloques) el doble solo se mueve, sin simular su IA de animación
        var cam = net.minecraft.client.Minecraft.getInstance().getCameraEntity();
        if (cam != null && !has(BOSS) && cam.distanceToSqr(this) > 80 * 80) {
            if (d instanceof LivingEntity l) l.calculateEntityAnimation(has(FLY));
            return;
        }
        float walkBefore = d instanceof LivingEntity l ? l.walkAnimation.position() : 0;
        if (!dummyTickFails) {
            try {
                d.tick();
            } catch (Throwable t) {
                dummyTickFails = true;
                com.mojang.logging.LogUtils.getLogger().warn("[Parasitafilia render] el doble de {} no acepta tick(): {}", sourceType(), t.toString());
            }
        }
        syncDummy(d);
        if (d instanceof LivingEntity l && l.walkAnimation.position() == walkBefore) l.calculateEntityAnimation(has(FLY));
        if (d instanceof EnderDragon dragon && dummyTickFails) {
            dragon.oFlapTime = dragon.flapTime;
            dragon.flapTime += action() == 2 ? 0.035f : 0.08f;
            dragon.flightHistory.record(getY(), getYRot());
        }
    }

    private void syncDummy(Entity d) {
        d.setPos(getX(), getY(), getZ());
        d.setYRot(getYRot());
        d.setXRot(getXRot());
        d.yRotO = yRotO;
        d.xRotO = xRotO;
        d.tickCount = tickCount;
        d.setOnGround(onGround());
        if (d instanceof LivingEntity l) {
            l.yBodyRotO = yBodyRotO;
            l.yBodyRot = yBodyRot;
            l.yHeadRotO = yHeadRotO;
            l.yHeadRot = yHeadRot;
            l.hurtTime = hurtTime;
            l.hurtDuration = hurtDuration;
            l.deathTime = deathTime;
            l.oAttackAnim = oAttackAnim;
            l.attackAnim = attackAnim;
            l.swinging = swinging;
            l.swingTime = swingTime;
        }
        if (d instanceof Mob m) m.setAggressive(isAggressive());
        if (d instanceof Creeper c) c.setSwellDir(action() == 1 ? 1 : -1);
    }
}
