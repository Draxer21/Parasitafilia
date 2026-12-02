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

    /** Desde la fase 2 se sube a monturas (caballos, arañas, cerdos, camellos...) y las controla. */
    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        var vehicle = getVehicle();
        if (vehicle instanceof net.minecraft.world.entity.Mob mount && !(mount instanceof Parasite)) {
            if (tickCount % 10 == 0 && getTarget() != null) mount.getNavigation().moveTo(getTarget(), 1.3);
            if (tickCount % 200 == 0 && mount.isAlive()) Parasitafilia.infect(mount, this, 400, 0);
            return;
        }
        if (vehicle == null && tickCount % 40 == 0 && Evolution.phaseAt(level, blockPosition()) >= 2) {
            for (var m : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, getBoundingBox().inflate(2.5),
                    m -> !(m instanceof Parasite) && !m.isVehicle() && (m instanceof net.minecraft.world.entity.animal.equine.AbstractHorse
                        || m instanceof net.minecraft.world.entity.monster.spider.Spider || m instanceof net.minecraft.world.entity.animal.pig.Pig
                        || m instanceof net.minecraft.world.entity.animal.camel.Camel || m instanceof net.minecraft.world.entity.monster.Strider))) {
                if (startRiding(m, true, false)) break;
            }
        }
    }

    /** Forma pura: escupe una larva hacia su presa. */
    @Override protected void pureAbility(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.LivingEntity target) {
        if (level.getEntitiesOfClass(Rastrero.class, getBoundingBox().inflate(16)).size() > 12) return;
        var larva = ParasiteEntities.RASTRERO.get().spawn(level, blockPosition(), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        if (larva != null) {
            var dir = target.position().subtract(position()).normalize();
            larva.setDeltaMovement(dir.x * 0.8, 0.45, dir.z * 0.8);
            larva.setTarget(target);
        }
        playSound(ParasiteSounds.ESCUPITAJO.get(), 1, 0.7f);
    }

    @Override protected void addAttackGoals() {
        goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.4f));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
    }

    @Override protected SoundEvent getAmbientSound() { return ParasiteSounds.CHIRRIDO.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SILVERFISH_DEATH; }
}
