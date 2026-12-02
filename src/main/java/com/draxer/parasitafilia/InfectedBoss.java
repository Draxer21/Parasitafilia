package com.draxer.parasitafilia;

import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Wither infectado y Dragón infectado: jefes con barra de vida, vuelo propio y ataques parasitarios.
 * - Wither: se mantiene sobre su presa, ráfagas de ácido, invoca Rastreros; bajo 50 % se acoraza y embiste.
 * - Dragón: vuela en círculos, embiste en picada, deja charcos de aliento contagioso e invoca Rastreros.
 */
public class InfectedBoss extends InfectedMob {
    private final ServerBossEvent bossBar = new ServerBossEvent(UUID.randomUUID(), Component.empty(),
        BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private int attackTimer = 40;
    private int summonTimer = 200;
    private int diveTimer = 160;
    private double orbit;

    public InfectedBoss(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        if (isDragon()) noPhysics = true;
        xpReward = isDragon() ? 600 : 300;
        setPersistenceRequired();
        bossBar.setDarkenScreen(true).setPlayBossMusic(true).setCreateWorldFog(isDragon());
    }

    @Override protected boolean canEvolve() { return false; }
    @Override protected boolean hasIntro() { return true; }

    public boolean isDragon() { return "ender_dragon".equals(sourceId()); }

    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean isPushable() { return false; }

    @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); bossBar.addPlayer(player); }
    @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); bossBar.removePlayer(player); }

    @Override public void aiStep() {
        super.aiStep();
        setDeltaMovement(getDeltaMovement().multiply(1, 0.6, 1));
        if (!(level() instanceof ServerLevel level)) return;
        bossBar.setName(getDisplayName().copy().withStyle(ChatFormatting.DARK_RED));
        bossBar.setProgress(getHealth() / getMaxHealth());
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            idle();
            return;
        }
        if (isDragon()) dragonTick(level, target); else witherTick(level, target);
        if (--summonTimer <= 0) {
            summonTimer = 260 + random.nextInt(140);
            int n = 2 + Evolution.phaseAt(level, blockPosition()) / 2;
            for (int i = 0; i < n; i++) {
                var larva = ParasiteEntities.RASTRERO.get().spawn(level, target.blockPosition().offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3), EntitySpawnReason.MOB_SUMMONED);
                if (larva != null) larva.setTarget(target);
            }
            playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 3, 0.5f);
        }
    }

    private void idle() {
        setAction(0);
        orbit += 0.02;
        Vec3 drift = new Vec3(Math.cos(orbit), Math.sin(orbit * 0.5) * 0.3, Math.sin(orbit)).scale(0.08);
        setDeltaMovement(getDeltaMovement().scale(0.9).add(drift));
        faceMovement();
    }

    private void witherTick(ServerLevel level, LivingEntity target) {
        boolean enraged = getHealth() < getMaxHealth() / 2;
        if (enraged && !hasEffect(MobEffects.RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 1));
        Vec3 wanted;
        if (enraged && action() == 2) {
            wanted = target.position().add(0, 1, 0);
            if (distanceToSqr(target) < 6) { doHurtTarget(level, target); setAction(0); diveTimer = 120; }
        } else {
            orbit += 0.03;
            wanted = target.position().add(Math.cos(orbit) * 6, 5, Math.sin(orbit) * 6);
        }
        moveToward(wanted, action() == 2 ? 0.9 : 0.45);
        lookAt(target, 30, 30);
        yBodyRot = getYRot();
        if (enraged && --diveTimer <= 0 && action() != 2) setAction(2);
        if (--attackTimer <= 0) {
            attackTimer = enraged ? 25 : 40;
            for (int i = 0; i < 3; i++) Escupidor.spit(this, target, 1.4f + i * 0.15f);
            playSound(SoundEvents.WITHER_SHOOT, 2, 0.6f);
        }
    }

    private void dragonTick(ServerLevel level, LivingEntity target) {
        Vec3 wanted;
        if (action() == 2) {
            wanted = target.position();
            if (distanceToSqr(target) < 25 || --diveTimer < -60) {
                if (distanceToSqr(target) < 25) doHurtTarget(level, target);
                setAction(0);
                diveTimer = 140 + random.nextInt(80);
            }
            moveToward(wanted, 1.3);
        } else {
            orbit += 0.025;
            wanted = target.position().add(Math.cos(orbit) * 22, 14 + Math.sin(orbit * 2) * 4, Math.sin(orbit) * 22);
            moveToward(wanted, 0.7);
            if (--diveTimer <= 0) {
                setAction(2);
                playSound(SoundEvents.ENDER_DRAGON_GROWL, 6, 0.6f);
            }
        }
        faceMovement();
        if (--attackTimer <= 0) {
            attackTimer = 90 + random.nextInt(40);
            var cloud = new AreaEffectCloud(level, target.getX(), target.getY(), target.getZ());
            cloud.setOwner(this);
            cloud.setRadius(4);
            cloud.setDuration(300);
            cloud.setRadiusPerTick((7 - 4) / 300f);
            cloud.setCustomParticle(net.minecraft.core.particles.PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0f));
            cloud.addEffect(new MobEffectInstance(MobEffects.INSTANT_DAMAGE, 1, 1));
            cloud.addEffect(new MobEffectInstance(Parasitafilia.CONTAGIO, 600, 2));
            level.addFreshEntity(cloud);
            playSound(SoundEvents.ENDER_DRAGON_SHOOT, 5, 0.6f);
            Escupidor.spit(this, target, 1.8f);
        }
        // Daño por contacto al embestir
        if (action() == 2) {
            for (var hit : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1), e -> !(e instanceof Parasite) && e.isAlive())) {
                if (hit.invulnerableTime == 0) doHurtTarget(level, hit);
            }
        }
    }

    private void moveToward(Vec3 wanted, double speed) {
        Vec3 diff = wanted.subtract(position());
        double len = diff.length();
        if (len < 0.5) return;
        Vec3 dir = diff.scale(1 / len);
        setDeltaMovement(getDeltaMovement().scale(0.85).add(dir.scale(speed * 0.15)));
    }

    private void faceMovement() {
        Vec3 dm = getDeltaMovement();
        if (dm.horizontalDistanceSqr() > 1.0E-4) {
            float yaw = (float) (Mth.atan2(dm.z, dm.x) * Mth.RAD_TO_DEG) - 90;
            // El modelo del dragón mira hacia atrás respecto a su movimiento
            if (isDragon()) yaw += 180;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 6));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof Parasite) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(0.5), getZ(), 3, 2, 2, 2, 0);
            Evolution.addAt(level, blockPosition(), -500);
            for (var player : level.getServer().getPlayerList().getPlayers())
                player.sendSystemMessage(Component.translatable("parasitafilia.boss.defeated", getDisplayName()).withStyle(ChatFormatting.GOLD));
        }
    }
}
