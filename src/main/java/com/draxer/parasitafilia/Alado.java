package com.draxer.parasitafilia;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Alado: parásito volador que patrulla de noche y deja caer Rastreros sobre su presa. Fase 2+. */
public class Alado extends Parasite {
    private int dropCooldown = 100;

    public Alado(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 20, true);
        xpReward = 10;
    }

    @Override public int requiredPhase() { return 2; }
    @Override public int killValue() { return 12; }
    @Override protected boolean shouldFloat() { return false; }

    @Override protected PathNavigation createNavigation(Level level) {
        var nav = new FlyingPathNavigation(this, level);
        nav.setCanFloat(true);
        return nav;
    }

    @Override protected void addAttackGoals() { goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true)); }
    @Override protected void addWanderGoals() { goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 1.0)); }

    @Override public boolean causeFallDamage(double distance, float multiplier, DamageSource source) { return false; }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || getTarget() == null) return;
        var t = getTarget();
        double dx = t.getX() - getX(), dz = t.getZ() - getZ();
        if (--dropCooldown <= 0 && dx * dx + dz * dz < 25 && getY() > t.getY() + 3) {
            dropCooldown = 240 + random.nextInt(120);
            var larva = ParasiteEntities.RASTRERO.get().spawn(level, blockPosition().below(), EntitySpawnReason.MOB_SUMMONED);
            if (larva != null) larva.setTarget(t);
            playSound(SoundEvents.SLIME_SQUISH, 1, 0.6f);
        }
    }

    /** Forma pura: deja caer dos larvas a la vez. */
    @Override protected void pureAbility(ServerLevel level, net.minecraft.world.entity.LivingEntity target) {
        for (int i = 0; i < 2; i++) {
            var larva = ParasiteEntities.RASTRERO.get().spawn(level, blockPosition().below(), EntitySpawnReason.MOB_SUMMONED);
            if (larva != null) larva.setTarget(target);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PHANTOM_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PHANTOM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PHANTOM_DEATH; }
}
