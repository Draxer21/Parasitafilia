package com.draxer.parasitafilia;

import java.util.ArrayDeque;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Gusano gigante: excava bajo tierra (atraviesa bloques) hacia su presa y emerge de golpe bajo ella.
 * Solo se le puede herir cuando está fuera. Aparece en zonas de fase 4+ cerca de los jugadores.
 */
public class Gusano extends JefeBase {
    private static final EntityDataAccessor<Boolean> SURFACED = SynchedEntityData.defineId(Gusano.class, EntityDataSerializers.BOOLEAN);
    public static final int SEGMENTS = 10;
    /** Historial de posiciones para dibujar los segmentos (cliente). */
    public final ArrayDeque<Vec3> trail = new ArrayDeque<>();
    private int timer = 60;

    public Gusano(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.YELLOW);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SURFACED, false);
    }

    public boolean surfaced() { return entityData.get(SURFACED); }
    @Override protected boolean shouldFloat() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean causeFallDamage(double d, float m, DamageSource s) { return false; }

    @Override protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Parasite.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, (t, l) -> !isOneOfThem(t)));
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!surfaced() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            trail.addFirst(position());
            while (trail.size() > SEGMENTS * 3) trail.removeLast();
            return;
        }
        if (!(level() instanceof ServerLevel level)) return;
        LivingEntity target = getTarget();
        Vec3 goal;
        if (target == null) {
            goal = position().add(Math.sin(tickCount * 0.02) * 3, -0.2, Math.cos(tickCount * 0.02) * 3);
            entityData.set(SURFACED, false);
        } else if (surfaced()) {
            // Arco sobre la superficie y vuelta a enterrarse
            goal = target.position().add(0, -8, 0);
            if (--timer <= 0) { entityData.set(SURFACED, false); timer = 80 + random.nextInt(60); }
        } else {
            goal = target.position().add(0, -6, 0);
            if (horizontalDistanceSqr(target) < 9 && --timer <= 0) {
                entityData.set(SURFACED, true);
                timer = 50;
                setDeltaMovement(0, 1.6, 0);
                emerge(level, target);
                return;
            }
        }
        Vec3 diff = goal.subtract(position());
        if (diff.lengthSqr() > 0.25) setDeltaMovement(getDeltaMovement().scale(0.85).add(diff.normalize().scale(surfaced() ? 0.06 : 0.12)));
        if (!surfaced() && tickCount % 4 == 0) {
            var state = level.getBlockState(blockPosition());
            if (!state.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), getX(), getY() + 6, getZ(), 6, 1, 0.2, 1, 0.1);
        }
        Vec3 dm = getDeltaMovement();
        if (dm.lengthSqr() > 1e-4) {
            setYRot((float) (Math.atan2(dm.z, dm.x) * 180 / Math.PI) - 90);
            setXRot((float) (-Math.atan2(dm.y, dm.horizontalDistance()) * 180 / Math.PI));
            yBodyRot = getYRot(); yHeadRot = getYRot();
        }
        if (surfaced()) for (var hit : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.5), e -> !(e instanceof Parasite)))
            if (hit.invulnerableTime == 0) doHurtTarget(level, hit);
    }

    private double horizontalDistanceSqr(LivingEntity t) { double dx = t.getX() - getX(), dz = t.getZ() - getZ(); return dx * dx + dz * dz; }

    private void emerge(ServerLevel level, LivingEntity target) {
        var state = level.getBlockState(target.blockPosition().below());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), target.getX(), target.getY(), target.getZ(), 120, 2, 0.5, 2, 0.3);
        level.playSound(null, target.blockPosition(), SoundEvents.RAVAGER_ROAR, getSoundSource(), 3, 0.4f);
        level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 1.5f, 0.6f);
        for (var e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3), e -> !(e instanceof Parasite))) {
            e.push(0, 1.1, 0);
            e.hurtMarked = true;
            doHurtTarget(level, e);
        }
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            broadcast(level, "parasitafilia.worm.defeated", ChatFormatting.GOLD);
            Evolution.addAt(level, blockPosition(), -800);
        }
    }
}
