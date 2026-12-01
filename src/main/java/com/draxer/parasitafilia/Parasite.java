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
    protected Parasite(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    /** Puntos de evolución que gana la colmena cuando este parásito mata algo. */
    public int killValue() { return 10; }
    /** Duración base del contagio que provoca (ticks). */
    protected int infectionTicks() { return 600; }
    /** Fase mínima para aparecer de forma natural. */
    public abstract int requiredPhase();

    protected int phase() {
        return level() instanceof ServerLevel server ? Evolution.phase(server) : 0;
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
            (target, level) -> Evolution.phase(level) >= 1));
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
        if (canMutate() && devoured >= 3 && Evolution.phase(level) >= 3 && random.nextInt(3) == 0) mutateIntoBrute(level);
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
    }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        devoured = in.getIntOr("Devoured", 0);
    }

    /** Un jugador en la última etapa del contagio es ignorado: "es uno de ellos". */
    public static boolean isOneOfThem(LivingEntity target) {
        var effect = target.getEffect(Parasitafilia.CONTAGIO);
        return effect != null && effect.getAmplifier() >= 4;
    }

    // ---- Mente colmena (fase 4+): avisa a los parásitos cercanos al ver a un jugador ----
    private int lastAlert = -1000;

    @Override public void setTarget(@org.jspecify.annotations.Nullable LivingEntity target) {
        LivingEntity previous = getTarget();
        super.setTarget(target);
        if (target instanceof Player player && previous != target && level() instanceof ServerLevel level
            && tickCount - lastAlert > 100 && Evolution.phase(level) >= 4) {
            lastAlert = tickCount;
            for (var other : level.getEntitiesOfClass(Parasite.class, getBoundingBox().inflate(24), p -> p != this && p.getTarget() == null)) {
                other.lastAlert = other.tickCount;
                other.setTargetQuietly(player);
            }
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SCULK_SOUL, getX(), getY(1.1), getZ(), 4, 0.2, 0.2, 0.2, 0.02);
        }
    }

    void setTargetQuietly(LivingEntity target) { super.setTarget(target); }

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
        if (!(level() instanceof ServerLevel level) || tickCount % 200 != 0 || !isAlive()) return;
        int phase = Evolution.phase(level);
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
            int phase = Evolution.phase(level);
            int amp = phase / 2 + (level.getDifficulty() == Difficulty.HARD ? 1 : 0);
            Parasitafilia.infect(victim, this, infectionTicks() + phase * 200, Math.min(amp, 3));
            onSuccessfulBite(level, victim);
        }
        return true;
    }

    protected void onSuccessfulBite(ServerLevel level, LivingEntity victim) {}

    @Override public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance effect) {
        return !effect.is(Parasitafilia.CONTAGIO) && super.canBeAffected(effect);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SILVERFISH_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SLIME_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SLIME_DEATH; }
    @Override public float getVoicePitch() { return super.getVoicePitch() * 0.7f; }

    /** Regla de aparición natural: oscuridad como un monstruo y fase suficiente (desde fase 3 también de día). */
    public static boolean checkSpawn(EntityType<? extends Monster> type, ServerLevelAccessor accessor, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (accessor.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (Config.dimensionBlocked(accessor.getLevel())) return false;
        if (reason == EntitySpawnReason.NATURAL && random.nextDouble() > Config.get(Config.SPAWN_CHANCE, 1.0)) return false;
        int phase = Evolution.phase(accessor.getLevel());
        if (phase < ParasiteEntities.requiredPhase(type)) return false;
        if (!EntitySpawnReason.isSpawner(reason) && reason == EntitySpawnReason.NATURAL && random.nextInt(5) > phase) return false;
        return phase >= 3
            ? Monster.checkAnyLightMonsterSpawnRules(type, accessor, reason, pos, random)
            : Monster.checkMonsterSpawnRules(type, accessor, reason, pos, random);
    }
}
