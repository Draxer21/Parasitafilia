package com.draxer.parasitafilia;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Asimilado: cuerpo de un huésped controlado por el parásito (humanoide o bestia).
 * Cada víctima que consume lo acerca a mutar en un Bruto (desde la fase 3).
 */
public class Asimilado extends Parasite {
    private int devoured;

    public Asimilado(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 10; }

    public boolean isBeast() { return getType() == ParasiteEntities.ASIMILADO_BESTIA.get(); }

    @Override public int requiredPhase() { return 1; }
    @Override public int killValue() { return 12; }

    /** Llamado cuando este asimilado mata a algo. */
    public void onDevour(ServerLevel level, LivingEntity victim) {
        devoured++;
        heal(4);
        if (!isBeast() && devoured >= 3 && Evolution.phase(level) >= 3 && random.nextInt(3) == 0) mutate(level);
    }

    private void mutate(ServerLevel level) {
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

    @Override protected void addAdditionalSaveData(ValueOutput out) { super.addAdditionalSaveData(out); out.putInt("Devoured", devoured); }
    @Override protected void readAdditionalSaveData(ValueInput in) { super.readAdditionalSaveData(in); devoured = in.getIntOr("Devoured", 0); }

    @Override protected SoundEvent getAmbientSound() { return isBeast() ? SoundEvents.HOGLIN_ANGRY : SoundEvents.ZOMBIE_VILLAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return isBeast() ? SoundEvents.HOGLIN_HURT : SoundEvents.ZOMBIE_VILLAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return isBeast() ? SoundEvents.HOGLIN_DEATH : SoundEvents.ZOMBIE_VILLAGER_DEATH; }
}
