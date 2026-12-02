package com.draxer.parasitafilia;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Capullo de fusión: masa de carne que se forma donde varios infectados se funden.
 * 1) Arrastra a sus participantes (3 s), 2) late cada vez más rápido mientras se hincha,
 * 3) revienta y nace el resultado (Fusionado o Leviatán) con la vida y mutaciones sumadas.
 * Si lo matas antes de que eclosione, la fusión fracasa.
 */
public class CapulloFusion extends Parasite {
    private static final EntityDataAccessor<Integer> MASS = SynchedEntityData.defineId(CapulloFusion.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(CapulloFusion.class, EntityDataSerializers.INT);
    public static final int RESULT_FUSIONADO = 0, RESULT_LEVIATAN = 1;
    public static final int HATCH_TICKS = 120;

    private final List<UUID> participants = new ArrayList<>();
    private float storedHealth;
    private int mutationMask;
    private int result;

    public CapulloFusion(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 15;
        setPersistenceRequired();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MASS, 0);
        builder.define(AGE, 0);
    }

    public int mass() { return entityData.get(MASS); }
    public int age() { return entityData.get(AGE); }

    @Override protected boolean canEvolve() { return false; }
    @Override public int requiredPhase() { return 99; }
    @Override public int killValue() { return 0; }
    @Override public boolean isPushable() { return false; }
    @Override protected boolean shouldFloat() { return false; }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override protected void registerGoals() {}

    /** Crea un capullo en el centro de los participantes y los empieza a arrastrar. */
    public static CapulloFusion begin(ServerLevel level, List<? extends Parasite> parts, int result) {
        Vec3 center = Vec3.ZERO;
        for (var p : parts) center = center.add(p.position());
        center = center.scale(1.0 / parts.size());
        var capullo = ParasiteEntities.CAPULLO.get().create(level, EntitySpawnReason.CONVERSION);
        if (capullo == null) return null;
        capullo.result = result;
        capullo.snapTo(center.x, center.y, center.z, 0, 0);
        level.addFreshEntity(capullo);
        for (var p : parts) {
            capullo.participants.add(p.getUUID());
            p.startFusing(capullo);
        }
        level.playSound(null, capullo.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, capullo.getSoundSource(), 1.5f, 0.6f);
        return capullo;
    }

    /** Un participante llegó al centro y es absorbido. */
    public void absorb(Parasite p) {
        participants.remove(p.getUUID());
        storedHealth += p.getHealth();
        mutationMask |= p.mutations();
        entityData.set(MASS, mass() + 1);
        refreshDimensions();
        heal(10);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), 25, 0.5, 0.5, 0.5, 0.08);
            level.playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH, getSoundSource(), 1.5f, 0.4f);
        }
    }

    @Override public net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        return super.getDefaultDimensions(pose).scale(0.8f + Math.min(6, mass()) * 0.2f);
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MASS.equals(key)) refreshDimensions();
    }

    @Override public void aiStep() {
        super.aiStep();
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (!(level() instanceof ServerLevel level)) return;
        int age = age() + 1;
        entityData.set(AGE, age);
        // Latido que se acelera
        int beat = Math.max(6, 24 - age / 6);
        if (age % beat == 0) {
            playSound(ParasiteSounds.LATIDO.get(), 1.2f, 0.7f + age / (float) HATCH_TICKS * 0.6f);
            level.sendParticles(ParticleTypes.FALLING_SPORE_BLOSSOM, getX(), getY(1), getZ(), 6, getBbWidth() / 2, 0.1, getBbWidth() / 2, 0);
        }
        participants.removeIf(id -> !(level.getEntity(id) instanceof Parasite p) || !p.isAlive());
        if (age > Parasite.FUSE_TICKS + 20 && participants.isEmpty() && mass() < 2) {
            // No llegó suficiente masa: se pudre
            spawnAtLocation(level, new ItemStack(Parasitafilia.CARNE_PARASITARIA.get(), 2 + mass()));
            level.sendParticles(ParticleTypes.SMOKE, getX(), getY(0.5), getZ(), 20, 0.4, 0.4, 0.4, 0.02);
            discard();
            return;
        }
        if (age >= HATCH_TICKS && participants.isEmpty()) hatch(level);
    }

    private void hatch(ServerLevel level) {
        EntityType<? extends Parasite> type = result == RESULT_LEVIATAN ? ParasiteEntities.LEVIATAN.get() : ParasiteEntities.FUSIONADO.get();
        var born = type.create(level, EntitySpawnReason.CONVERSION);
        if (born == null) { discard(); return; }
        born.snapTo(getX(), getY(), getZ(), random.nextFloat() * 360, 0);
        if (born instanceof Fusionado f) f.absorb(storedHealth);
        level.addFreshEntity(born);
        if (mutationMask != 0) born.mutate(mutationMask & ~Mutation.COMANDANTE.bit() | (mutationMask & Mutation.COMANDANTE.bit()));
        born.startBirth();
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(0.5), getZ(), 2, 0.5, 0.5, 0.5, 0);
        level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), 80, 1.2, 1.2, 1.2, 0.15);
        level.playSound(null, blockPosition(), ParasiteSounds.ESTALLIDO.get(), getSoundSource(), 2.5f, 0.7f);
        if (result == RESULT_LEVIATAN)
            for (var p : level.players()) if (p.distanceToSqr(this) < 200 * 200)
                p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("parasitafilia.leviathan.born")
                    .withStyle(net.minecraft.ChatFormatting.DARK_AQUA, net.minecraft.ChatFormatting.BOLD));
        discard();
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), 40, 0.8, 0.8, 0.8, 0.1);
            if (source.getEntity() instanceof net.minecraft.world.entity.player.Player)
                Evolution.addAt(level, blockPosition(), -20L * Math.max(1, mass()));
        }
    }

    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SLIME_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SLIME_DEATH; }
}
