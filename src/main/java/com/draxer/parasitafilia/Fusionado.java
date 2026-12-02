package com.draxer.parasitafilia;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Fusionado: varios infectados fundidos en una sola masa. Lento, enorme y con golpes de área. Fase 3+. */
public class Fusionado extends Parasite {
    private int smashCooldown;

    public Fusionado(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 35; }

    @Override public int requiredPhase() { return 3; }
    @Override public int killValue() { return 30; }

    @Override protected void addAttackGoals() { goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false)); }

    /** Suma la vida de los infectados absorbidos (al menos la base, hasta el doble). */
    public void absorb(float health) {
        var max = getAttribute(Attributes.MAX_HEALTH);
        if (max != null) max.setBaseValue(Math.min(240, Math.max(max.getBaseValue(), health * 0.8)));
        setHealth(getMaxHealth());
    }

    @Override protected void onSuccessfulBite(ServerLevel level, LivingEntity victim) {
        boolean area = smashCooldown <= 0;
        if (area) smashCooldown = 60;
        Bruto.smash(this, level, victim, area);
    }

    /** Forma pura: absorbe a un infectado cercano para curarse. */
    @Override protected void pureAbility(ServerLevel level, LivingEntity target) {
        var food = level.getEntitiesOfClass(InfectedMob.class, getBoundingBox().inflate(6), m -> !(m instanceof InfectedBoss) && !m.isFusing());
        if (food.isEmpty()) { Bruto.smash(this, level, target, distanceToSqr(target) < 36); return; }
        var m = food.getFirst();
        heal(m.getHealth());
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK, m.getX(), m.getY(0.5), m.getZ(), 30, 0.5, 0.5, 0.5, 0.1);
        m.discard();
    }

    @Override public void aiStep() {
        super.aiStep();
        if (smashCooldown > 0) smashCooldown--;
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WARDEN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 0.5f + random.nextFloat() * 0.1f; }
}
