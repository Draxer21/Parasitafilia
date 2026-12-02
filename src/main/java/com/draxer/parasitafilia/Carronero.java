package com.draxer.parasitafilia;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Carroñero: el médico de la colmena. No ataca; come biomasa y engorda (hasta 8 de masa),
 * y con la masa cura a los parásitos heridos cercanos. Si muere lleno, revienta en una nube de contagio.
 */
public class Carronero extends Parasite {
    private static final EntityDataAccessor<Integer> MASS = SynchedEntityData.defineId(Carronero.class, EntityDataSerializers.INT);
    public static final int MAX_MASS = 8;
    private Parasite patient;

    public Carronero(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 10; }

    @Override public int requiredPhase() { return 2; }
    @Override public int killValue() { return 5; }
    @Override protected boolean canFeed() { return true; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MASS, 1);
    }

    public int mass() { return entityData.get(MASS); }
    private void setMass(int m) {
        entityData.set(MASS, Math.max(0, Math.min(MAX_MASS, m)));
        var scale = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
        if (scale != null) scale.setBaseValue(0.8 + mass() * 0.08);
    }

    @Override protected void addAttackGoals() {
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 8, 0.9, 1.2, t -> !isOneOfThem(t)));
    }

    @Override protected void registerGoals() {
        super.registerGoals();
        targetSelector.removeAllGoals(g -> true);
    }

    @Override protected void onBiomassEaten(ServerLevel level) {
        heal(6);
        setMass(mass() + 1);
        playSound(ParasiteSounds.LATIDO.get(), 1, 1.4f - mass() * 0.06f);
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || isNoAi() || isFeeding()) return;
        if (mass() < 2) { tickFeeding(level, true); return; }
        // Busca un paciente herido
        if (tickCount % 20 == 0 && (patient == null || !patient.isAlive() || patient.getHealth() >= patient.getMaxHealth())) {
            patient = level.getEntitiesOfClass(Parasite.class, getBoundingBox().inflate(12),
                p -> p != this && !(p instanceof Carronero) && p.isAlive() && p.getHealth() < p.getMaxHealth() * 0.8f)
                .stream().min((a, b) -> Float.compare(a.getHealth() / a.getMaxHealth(), b.getHealth() / b.getMaxHealth())).orElse(null);
        }
        if (patient == null) {
            if (mass() < MAX_MASS) tickFeeding(level, true);
            return;
        }
        if (distanceToSqr(patient) > 9) {
            if (tickCount % 10 == 0) getNavigation().moveTo(patient, 1.1);
            return;
        }
        getNavigation().stop();
        getLookControl().setLookAt(patient);
        if (tickCount % 20 == 0) {
            patient.heal(Math.max(4, patient.getMaxHealth() * 0.15f));
            if (tickCount % 60 == 0) setMass(mass() - 1);
            var a = position().add(0, getBbHeight() * 0.6, 0);
            var b = patient.position().add(0, patient.getBbHeight() * 0.6, 0);
            for (int i = 0; i <= 8; i++) {
                var p = a.lerp(b, i / 8.0);
                level.sendParticles(ParticleTypes.DRIPPING_HONEY, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0);
            }
            level.sendParticles(ParticleTypes.HEART, patient.getX(), patient.getY(1.1), patient.getZ(), 1, 0.2, 0.2, 0.2, 0);
            playSound(SoundEvents.HONEY_DRINK.value(), 0.7f, 0.6f);
        }
    }

    @Override public void die(DamageSource source) {
        if (level() instanceof ServerLevel level && mass() >= 4) {
            var cloud = new AreaEffectCloud(level, getX(), getY(), getZ());
            cloud.setRadius(1.5f + mass() * 0.4f);
            cloud.setDuration(160);
            cloud.setRadiusPerTick(-0.01f);
            cloud.setCustomParticle(ParticleTypes.CRIMSON_SPORE);
            cloud.addEffect(new MobEffectInstance(Parasitafilia.CONTAGIO, 400, 0));
            level.addFreshEntity(cloud);
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), 40, 0.6, 0.6, 0.6, 0.15);
            playSound(ParasiteSounds.ESTALLIDO.get(), 1.5f, 0.7f);
        }
        super.die(source);
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Mass", mass());
    }

    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        setMass(in.getIntOr("Mass", 1));
    }
}
