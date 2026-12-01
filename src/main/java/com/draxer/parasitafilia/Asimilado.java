package com.draxer.parasitafilia;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Asimilado genérico: cuerpo de un jugador (humanoide) o de un mob de otro mod (bestia)
 * controlado por el parásito. Los mobs vanilla tienen su propia versión infectada ({@link InfectedMob}).
 */
public class Asimilado extends Parasite {
    public Asimilado(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 10; }

    public boolean isBeast() { return getType() == ParasiteEntities.ASIMILADO_BESTIA.get(); }

    @Override public int requiredPhase() { return 1; }
    @Override protected boolean canRoot() { return true; }
    @Override public int killValue() { return 12; }
    @Override protected boolean canMutate() { return !isBeast(); }

    @Override protected SoundEvent getAmbientSound() { return isBeast() ? SoundEvents.HOGLIN_ANGRY : SoundEvents.ZOMBIE_VILLAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return isBeast() ? SoundEvents.HOGLIN_HURT : SoundEvents.ZOMBIE_VILLAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return isBeast() ? SoundEvents.HOGLIN_DEATH : SoundEvents.ZOMBIE_VILLAGER_DEATH; }
}
