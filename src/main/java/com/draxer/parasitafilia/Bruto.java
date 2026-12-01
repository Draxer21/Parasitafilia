package com.draxer.parasitafilia;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Bruto: mole de carne mutada. Sus golpes lanzan por los aires y sacuden a todo lo cercano. Fase 3+. */
public class Bruto extends Parasite {
    private int slamCooldown;

    public Bruto(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 30; }

    @Override public int requiredPhase() { return 3; }
    @Override public int killValue() { return 25; }

    @Override protected void onSuccessfulBite(ServerLevel level, LivingEntity victim) {
        Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1).normalize();
        victim.push(away.x * 1.4, 0.55, away.z * 1.4);
        victim.hurtMarked = true;
        if (slamCooldown <= 0) {
            slamCooldown = 80;
            var state = level.getBlockState(blockPosition().below());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), getX(), getY() + 0.1, getZ(), 40, 1.5, 0.1, 1.5, 0.15);
            playSound(SoundEvents.RAVAGER_STEP, 1.5f, 0.6f);
            for (var near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.5, 1, 3.5),
                    e -> e != victim && !(e instanceof Parasite) && e.isAlive())) {
                near.hurtServer(level, damageSources().mobAttack(this), 5);
                Vec3 push = near.position().subtract(position()).multiply(1, 0, 1).normalize();
                near.push(push.x * 0.8, 0.4, push.z * 0.8);
            }
        }
    }

    @Override public void aiStep() {
        super.aiStep();
        if (slamCooldown > 0) slamCooldown--;
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 0.55f + random.nextFloat() * 0.1f; }
}
