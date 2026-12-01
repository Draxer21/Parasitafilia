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
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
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
        int phase = Evolution.phase(accessor.getLevel());
        if (phase < ParasiteEntities.requiredPhase(type)) return false;
        if (!EntitySpawnReason.isSpawner(reason) && reason == EntitySpawnReason.NATURAL && random.nextInt(5) > phase) return false;
        return phase >= 3
            ? Monster.checkAnyLightMonsterSpawnRules(type, accessor, reason, pos, random)
            : Monster.checkMonsterSpawnRules(type, accessor, reason, pos, random);
    }
}
