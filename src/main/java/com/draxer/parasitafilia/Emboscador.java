package com.draxer.parasitafilia;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Emboscador: se entierra (en biomasa, tierra o hierba) y salta cuando alguien pasa cerca. Fase 1+. */
public class Emboscador extends Parasite {
    private static final EntityDataAccessor<Boolean> BURIED = SynchedEntityData.defineId(Emboscador.class, EntityDataSerializers.BOOLEAN);
    private int restless;

    public Emboscador(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 9; }

    @Override public int requiredPhase() { return 1; }
    @Override public int killValue() { return 10; }
    @Override protected boolean canRoot() { return true; }

    public boolean isBuried() { return entityData.get(BURIED); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BURIED, false);
    }

    @Override public boolean isInvisible() { return isBuried() || super.isInvisible(); }
    @Override public boolean isPushable() { return !isBuried() && super.isPushable(); }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) return;
        LivingEntity target = getTarget();
        if (isBuried()) {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            getNavigation().stop();
            var prey = level.getNearestPlayer(this, 4.5);
            if (prey instanceof Player p && !p.isCreative() && !p.isSpectator() && !isOneOfThem(p)) {
                entityData.set(BURIED, false);
                setTarget(p);
                var dir = p.position().subtract(position()).normalize();
                setDeltaMovement(dir.x * 0.9, 0.55, dir.z * 0.9);
                var state = level.getBlockState(blockPosition().below());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), getX(), getY(), getZ(), 30, 0.5, 0.2, 0.5, 0.1);
                playSound(SoundEvents.RAVAGER_ROAR, 0.8f, 1.6f);
            }
        } else if (target == null && onGround()) {
            if (++restless > 160 && level.getBlockState(blockPosition().below()).isSolid()) {
                restless = 0;
                entityData.set(BURIED, true);
                playSound(SoundEvents.ROOTED_DIRT_BREAK, 1, 0.7f);
            }
        } else restless = 0;
    }

    /** Forma pura: se vuelve invisible un momento y salta sobre su presa. */
    @Override protected void pureAbility(ServerLevel level, LivingEntity target) {
        addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 60, 0));
        var dir = target.position().subtract(position()).normalize();
        setDeltaMovement(dir.x * 1.1, 0.5, dir.z * 1.1);
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isBuried()) entityData.set(BURIED, false);
        return super.hurtServer(level, source, amount);
    }
}
