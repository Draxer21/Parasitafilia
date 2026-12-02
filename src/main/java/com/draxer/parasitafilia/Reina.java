package com.draxer.parasitafilia;

import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * La Reina (Primordial): jefe propio de la colmena, nace de un nodo maduro en la fase 5.
 * Grito que ciega y contagia, ráfagas de ácido, oleadas de parásitos y regeneración sobre biomasa.
 */
public class Reina extends Parasite {
    private final ServerBossEvent bossBar = new ServerBossEvent(UUID.randomUUID(), Component.empty(),
        BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_20);
    private int volley = 80, scream = 200, brood = 160, smashCooldown;

    public Reina(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 500;
        setPersistenceRequired();
        bossBar.setDarkenScreen(true).setPlayBossMusic(true);
    }

    @Override protected boolean canEvolve() { return false; }
    @Override protected boolean hasIntro() { return true; }
    @Override public int requiredPhase() { return 99; }
    @Override public int killValue() { return 100; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override protected void addAttackGoals() { goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true)); }

    @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); bossBar.addPlayer(player); }
    @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); bossBar.removePlayer(player); }

    @Override public boolean causeFallDamage(double distance, float multiplier, DamageSource source) { return false; }

    @Override public void aiStep() {
        super.aiStep();
        if (smashCooldown > 0) smashCooldown--;
        if (!(level() instanceof ServerLevel level)) return;
        bossBar.setName(getDisplayName().copy().withStyle(ChatFormatting.DARK_PURPLE));
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (tickCount % 20 == 0 && level.getBlockState(blockPosition().below()).is(Parasitafilia.BIOMASA.get())) heal(3);
        if (tickCount % 60 == 0) BiomasaBlock.seed(level, blockPosition(), 4);
        LivingEntity target = getTarget();
        if (target == null) return;
        boolean enraged = getHealth() < getMaxHealth() * 0.3f;
        if (--volley <= 0) {
            volley = enraged ? 45 : 80;
            for (int i = 0; i < 5; i++) Escupidor.spit(this, target, 1.2f + i * 0.12f);
            playSound(SoundEvents.WITHER_SHOOT, 2, 0.4f);
        }
        if (--scream <= 0) {
            scream = enraged ? 140 : 220;
            playSound(ParasiteSounds.RUGIDO_REINA.get(), 4, 1f);
            level.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY(0.7), getZ(), 1, 0, 0, 0, 0);
            for (var p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(24), e -> !e.isCreative() && !e.isSpectator())) {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0), this);
                p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 160, 0), this);
                Parasitafilia.infect(p, this, 600, 1);
            }
        }
        if (--brood <= 0) {
            brood = enraged ? 200 : 320;
            int count = 3 + Evolution.phaseAt(level, blockPosition());
            for (int i = 0; i < count; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                var column = blockPosition().offset((int) (Math.cos(a) * 5), 0, (int) (Math.sin(a) * 5));
                var mob = HiveEvents.waveType(level, 5).spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column), EntitySpawnReason.MOB_SUMMONED);
                if (mob != null) mob.setTarget(target);
            }
            playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 3, 0.4f);
        }
        if (enraged && !hasEffect(MobEffects.SPEED)) addEffect(new MobEffectInstance(MobEffects.SPEED, 400, 1));
    }

    @Override protected void onSuccessfulBite(ServerLevel level, LivingEntity victim) {
        boolean area = smashCooldown <= 0;
        if (area) smashCooldown = 50;
        Bruto.smash(this, level, victim, area);
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            Evolution.addAt(level, blockPosition(), -5000);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(0.5), getZ(), 4, 2, 2, 2, 0);
            for (var p : level.getServer().getPlayerList().getPlayers())
                p.sendSystemMessage(Component.translatable("parasitafilia.queen.defeated").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
    }

    @Override protected SoundEvent getAmbientSound() { return ParasiteSounds.RUGIDO_REINA.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.WARDEN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WARDEN_DEATH; }
    @Override public float getVoicePitch() { return 0.5f; }
}
