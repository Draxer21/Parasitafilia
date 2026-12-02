package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Títulos en pantalla: cambio de zona y presentación de jefes. */
public final class Avisos {
    static final ChatFormatting[] COLORS = {ChatFormatting.GRAY, ChatFormatting.GREEN, ChatFormatting.YELLOW, ChatFormatting.GOLD, ChatFormatting.RED, ChatFormatting.DARK_RED};

    public static void title(ServerPlayer p, Component title, Component subtitle, int in, int stay, int out) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(in, stay, out));
        p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    static void zoneChanged(ServerPlayer p, int phase, int trend, int size, long oldPhase) {
        if (phase == 0 && oldPhase == 0) return;
        if (phase == 0) {
            p.sendOverlayMessage(Component.translatable("parasitafilia.zone.clean").withStyle(ChatFormatting.GREEN));
            return;
        }
        Component title = Component.translatable("parasitafilia.zone.enter").withStyle(COLORS[phase], ChatFormatting.BOLD);
        Component sub = Component.translatable("parasitafilia.zone.enter.sub", phase, Component.translatable("parasitafilia.phase." + phase),
            Component.translatable("parasitafilia.trend." + (trend > 0 ? "up" : trend < 0 ? "down" : "flat")), size).withStyle(COLORS[phase]);
        title(p, title, sub, 10, 50, 20);
    }

    /** Presentación de un jefe la primera vez que el jugador lo ve. */
    public static void bossIntro(ServerPlayer p, LivingEntity boss) {
        String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType()).getPath();
        var seen = p.getPersistentData().getCompoundOrEmpty("pf_jefes_vistos");
        if (seen.getBooleanOr(id, false)) return;
        seen.putBoolean(id, true);
        p.getPersistentData().put("pf_jefes_vistos", seen);
        title(p, boss.getDisplayName().copy().withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
            Component.translatable("parasitafilia.intro." + id).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), 15, 70, 25);
        p.level().playSound(null, p.blockPosition(), ParasiteSounds.RUGIDO_REINA.get(), SoundSource.HOSTILE, 1.5f, 0.6f);
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2, false, false));
    }

    private Avisos() {}
}
