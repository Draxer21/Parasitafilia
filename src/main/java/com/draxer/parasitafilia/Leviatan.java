package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Leviatán: se forma cuando muchos infectados marinos se funden en el océano (fase 4+). Remolinos y crías. */
public class Leviatan extends JefeBase {
    private int whirl = 160, brood = 240;

    public Leviatan(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.BLUE);
        moveControl = new SmoothSwimmingMoveControl<>(this, 85, 10, 0.1f, 0.5f, false);
    }

    @Override protected PathNavigation createNavigation(Level level) { return new WaterBoundPathNavigation(this, level); }
    @Override protected boolean shouldFloat() { return false; }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override protected void addAttackGoals() { goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true)); }
    @Override protected void addWanderGoals() { goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 20)); }

    @Override public void travel(Vec3 input) {
        if (isInWater()) {
            moveRelative(getSpeed() * 0.6f, input);
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
        } else super.travel(input);
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) return;
        if (!isInWater()) addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2));
        if (getTarget() == null) return;
        if (--whirl <= 0) {
            whirl = 200;
            playSound(SoundEvents.CONDUIT_ATTACK_TARGET, 4, 0.4f);
            for (var p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(16), e -> e.isInWater() && !e.isCreative())) {
                Vec3 pull = position().subtract(p.position()).normalize().scale(0.9);
                p.push(pull.x, pull.y + 0.1, pull.z);
                p.hurtMarked = true;
                p.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 200, 1));
            }
            level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), getY(), getZ(), 80, 4, 2, 4, 0.2);
        }
        if (--brood <= 0) {
            brood = 300;
            for (String id : new String[]{"cod", "squid", "drowned"}) {
                var holder = ParasiteEntities.INFECTED.get(id);
                if (holder != null) {
                    var m = holder.get().spawn(level, blockPosition(), EntitySpawnReason.MOB_SUMMONED);
                    if (m != null) m.setTarget(getTarget());
                }
            }
        }
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            broadcast(level, "parasitafilia.leviathan.defeated", ChatFormatting.GOLD);
            Evolution.addAt(level, blockPosition(), -1000);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ELDER_GUARDIAN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ELDER_GUARDIAN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ELDER_GUARDIAN_DEATH; }
    @Override public float getVoicePitch() { return 0.5f; }
}
