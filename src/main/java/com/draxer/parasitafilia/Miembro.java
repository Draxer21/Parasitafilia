package com.draxer.parasitafilia;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Miembro cortado que vuela y rueda. Lo crea cada cliente; el servidor nunca lo tiene ni lo guarda. */
public class Miembro extends Entity {
    public static final int LIFE = 400;
    /** Lo que se dibuja (pieza del modelo y textura); lo pone y lo entiende solo el lado cliente. */
    public Object look;
    public BlockState gore = Blocks.REDSTONE_BLOCK.defaultBlockState();
    public float spin, spinO, spinSpeed = 28, heading;

    public Miembro(EntityType<?> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override protected void readAdditionalSaveData(ValueInput in) {}
    @Override protected void addAdditionalSaveData(ValueOutput out) {}
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean shouldBeSaved() { return false; }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide() || tickCount > LIFE) { discard(); return; }
        spinO = spin;
        boolean flying = !onGround();
        if (flying) spin += spinSpeed;
        else if (spinSpeed != 0) { spin = Math.round(spin / 180f) * 180 + 90; spinO = spin; spinSpeed = 0; }   // queda tumbado
        else if (tickCount > 60 && getDeltaMovement().horizontalDistanceSqr() < 1e-4) return;                     // quieto: no gasta nada
        setDeltaMovement(getDeltaMovement().add(0, -0.045, 0));
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(onGround() ? 0.6 : 0.98, 0.98, onGround() ? 0.6 : 0.98));
        if (flying && tickCount % 2 == 0)
            level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, gore), getX(), getY() + 0.1, getZ(), 0, 0, 0);
    }
}
