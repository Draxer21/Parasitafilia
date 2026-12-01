package com.draxer.parasitafilia;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Rastrero: larva rápida que salta sobre su presa. Es la primera forma de la infestación. */
public class Rastrero extends Parasite {
    public Rastrero(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 4; }

    @Override public int requiredPhase() { return 0; }
    @Override protected boolean canRoot() { return true; }
    @Override public int killValue() { return 8; }
    @Override protected int infectionTicks() { return 400; }

    @Override protected void addAttackGoals() {
        goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.4f));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SILVERFISH_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SILVERFISH_DEATH; }
}
