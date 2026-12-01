package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Corazón de la colmena: jefe final, inmóvil, en la dimensión de la colmena.
 * Latigazos de tentáculos, lluvia de ácido y oleadas. Al morir, la evolución de TODAS las zonas se reinicia.
 */
public class CorazonColmena extends JefeBase {
    private int lash = 60, rain = 120, brood = 200;

    public CorazonColmena(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
        xpReward = 1000;
    }

    @Override protected boolean shouldFloat() { return false; }
    @Override public boolean isPushable() { return false; }

    @Override protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Parasite.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, (t, l) -> true));
    }

    @Override public void aiStep() {
        super.aiStep();
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (!(level() instanceof ServerLevel level)) return;
        if (tickCount % 30 == 0) playSound(ParasiteSounds.LATIDO.get(), 4, 0.5f);
        boolean enraged = getHealth() < getMaxHealth() / 3;
        var players = level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(40), p -> !p.isCreative() && !p.isSpectator());
        if (players.isEmpty()) { if (tickCount % 20 == 0) heal(5); return; }
        if (--lash <= 0) {
            lash = enraged ? 40 : 70;
            for (var p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(7), e -> !e.isCreative())) {
                p.push(0, 1.2, 0);
                p.hurtMarked = true;
                doHurtTarget(level, p);
            }
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), 80, 4, 1, 4, 0.2);
            playSound(ParasiteSounds.RUGIDO_REINA.get(), 4, 0.6f);
        }
        if (--rain <= 0) {
            rain = enraged ? 60 : 110;
            for (var p : players) for (int i = 0; i < 3; i++) Escupidor.spit(this, p, 1.0f + i * 0.2f);
        }
        if (--brood <= 0) {
            brood = enraged ? 160 : 260;
            for (int i = 0; i < 4 + (enraged ? 3 : 0); i++) {
                double a = random.nextDouble() * Math.PI * 2;
                var column = blockPosition().offset((int) (Math.cos(a) * 9), 0, (int) (Math.sin(a) * 9));
                var mob = HiveEvents.waveType(level, 5).spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column), EntitySpawnReason.MOB_SUMMONED);
                if (mob != null) mob.setTarget(players.get(random.nextInt(players.size())));
            }
        }
        if (enraged && tickCount % 100 == 0)
            for (var p : players) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0), this);
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        var server = level.getServer();
        for (var l : server.getAllLevels()) Zones.get(l).resetAll();
        Evolution.get(server).setPhase(server, 0);
        Evolution.get(server).resetAdaptation();
        for (var p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("parasitafilia.heart.defeated").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            Logros.award(p, "corazon");
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(0.5), getZ(), 6, 3, 3, 3, 0);
        Colmena.buildReturnPortal(level, blockPosition().offset(0, 0, 0));
    }

    @Override protected SoundEvent getAmbientSound() { return ParasiteSounds.LATIDO.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return ParasiteSounds.DOLOR.get(); }
    @Override protected SoundEvent getDeathSound() { return ParasiteSounds.MUERTE.get(); }
    @Override public float getVoicePitch() { return 0.4f; }
}
