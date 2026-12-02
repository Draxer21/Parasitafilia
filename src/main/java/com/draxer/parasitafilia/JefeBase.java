package com.draxer.parasitafilia;

import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Base de los jefes propios: barra de jefe, persistencia y nunca desaparecen. */
public abstract class JefeBase extends Parasite {
    protected final ServerBossEvent bossBar;

    protected JefeBase(EntityType<? extends Monster> type, Level level, BossEvent.BossBarColor color) {
        super(type, level);
        bossBar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), color, BossEvent.BossBarOverlay.NOTCHED_10);
        bossBar.setDarkenScreen(true).setPlayBossMusic(true);
        setPersistenceRequired();
        xpReward = 300;
    }

    @Override protected boolean canEvolve() { return false; }
    @Override protected boolean hasIntro() { return true; }
    @Override public int requiredPhase() { return 99; }
    @Override public int killValue() { return 100; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); bossBar.addPlayer(player); }
    @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); bossBar.removePlayer(player); }

    @Override public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel) {
            bossBar.setName(getDisplayName().copy().withStyle(ChatFormatting.DARK_RED));
            bossBar.setProgress(getHealth() / getMaxHealth());
        }
    }

    protected void broadcast(ServerLevel level, String key, ChatFormatting... style) {
        for (var p : level.getServer().getPlayerList().getPlayers())
            if (p.level() == level && p.distanceToSqr(this) < 256 * 256) p.sendSystemMessage(Component.translatable(key, getDisplayName()).withStyle(style));
    }
}
