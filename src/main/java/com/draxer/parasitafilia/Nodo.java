package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Nodo de colmena: masa inmóvil que crece (niveles 1-3), extiende biomasa, genera parásitos
 * y alimenta la evolución mientras viva. En fase 5, un nodo de nivel 3 puede engendrar a la Reina.
 * Destruirlo hace retroceder la evolución.
 */
public class Nodo extends Parasite {
    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(Nodo.class, EntityDataSerializers.INT);
    private int age;

    public Nodo(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 40;
        setPersistenceRequired();
    }

    public int nodeLevel() { return entityData.get(LEVEL); }

    @Override protected boolean canEvolve() { return false; }
    @Override public int requiredPhase() { return 99; }

    /** El nivel se ve en el nombre (útil con Jade/WTHIT). */
    @Override public Component getName() {
        return hasCustomName() ? super.getName() : Component.translatable("parasitafilia.node.name", super.getName(), nodeLevel());
    }
    @Override public int killValue() { return 5; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected boolean shouldFloat() { return false; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LEVEL, 1);
    }

    @Override protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Parasite.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (t, l) -> !isOneOfThem(t)));
    }

    @Override public void aiStep() {
        super.aiStep();
        setDeltaMovement(new Vec3(0, Math.min(0, getDeltaMovement().y), 0));
        if (!(level() instanceof ServerLevel level)) {
            if (random.nextInt(4) == 0) level().addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, getRandomX(1), getRandomY(), getRandomZ(1), 0, 0.05, 0);
            return;
        }
        age++;
        int lvl = nodeLevel();
        int phase = Evolution.phaseAt(level, blockPosition());
        if (age % 1200 == 0) Evolution.addAt(level, blockPosition(), 10L * lvl);
        if (age % 6000 == 0 && lvl < 3) grow(level);
        if (age % 100 == 0) BiomasaBlock.seed(level, blockPosition(), 2 + lvl);
        if (age % (220 - lvl * 40) == 0) spawnMinion(level, phase, lvl);
        if (getTarget() instanceof Player target && age % 50 == 0 && distanceToSqr(target) < 196 && hasLineOfSight(target))
            Escupidor.spit(this, target, 1.4f);
        if (lvl >= 3 && phase >= 5 && age % 2400 == 0 && random.nextInt(4) == 0
            && level.getEntitiesOfClass(Reina.class, getBoundingBox().inflate(160)).isEmpty()) {
            var queen = ParasiteEntities.REINA.get().spawn(level, blockPosition().above(), EntitySpawnReason.MOB_SUMMONED);
            if (queen != null) {
                for (var p : level.getServer().getPlayerList().getPlayers())
                    p.sendSystemMessage(Component.translatable("parasitafilia.queen.born").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            }
        }
    }

    /** Un Recolector le entregó botín: acelera su crecimiento. */
    public void feed() {
        age += 1500;
        heal(20);
        playSound(ParasiteSounds.LATIDO.get(), 1.5f, 1.3f);
    }

    private void grow(ServerLevel level) {
        int lvl = nodeLevel() + 1;
        entityData.set(LEVEL, lvl);
        var health = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(150 + (lvl - 1) * 75);
        heal(75);
        refreshDimensions();
        level.playSound(null, blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, getSoundSource(), 3, 0.4f);
    }

    private void spawnMinion(ServerLevel level, int phase, int lvl) {
        if (level.getEntitiesOfClass(Parasite.class, getBoundingBox().inflate(16), p -> !(p instanceof Nodo)).size() >= 5 + lvl * 2) return;
        double a = random.nextDouble() * Math.PI * 2;
        BlockPos column = blockPosition().offset((int) (Math.cos(a) * 4), 0, (int) (Math.sin(a) * 4));
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        var mob = HiveEvents.waveType(level, Math.min(phase, 2 + lvl)).spawn(level, pos, EntitySpawnReason.MOB_SUMMONED);
        if (mob != null && getTarget() != null) mob.setTarget(getTarget());
    }

    @Override public net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        return super.getDefaultDimensions(pose).scale(0.75f + nodeLevel() * 0.25f);
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (LEVEL.equals(key)) refreshDimensions();
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            Evolution.addAt(level, blockPosition(), -150L * nodeLevel());
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), 60, 1, 1, 1, 0.1);
            for (var p : level.getServer().getPlayerList().getPlayers())
                if (p.distanceToSqr(this) < 128 * 128)
                    p.sendSystemMessage(Component.translatable("parasitafilia.node.destroyed").withStyle(ChatFormatting.GOLD));
        }
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("NodeLevel", nodeLevel());
        out.putInt("NodeAge", age);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(LEVEL, in.getIntOr("NodeLevel", 1));
        age = in.getIntOr("NodeAge", 0);
    }

    @Override protected SoundEvent getAmbientSound() { return ParasiteSounds.LATIDO.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SCULK_BLOCK_BREAK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SCULK_SHRIEKER_BREAK; }
    @Override public int getAmbientSoundInterval() { return 160; }
}
