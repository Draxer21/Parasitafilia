package com.draxer.parasitafilia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Puntos de evolución globales (guardados en el Overworld). Al superar cada umbral
 * los parásitos avanzan de fase; las fases nunca retroceden por debajo de su umbral.
 */
public final class Evolution extends SavedData {
    /** Puntos necesarios para alcanzar cada fase (índice = fase). */
    public static final int[] THRESHOLDS = {0, 400, 1800, 5500, 14000, 36000};
    public static final int MAX_PHASE = THRESHOLDS.length - 1;

    public static final Codec<Evolution> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.LONG.fieldOf("points").forGetter(e -> e.points),
        Codec.INT.fieldOf("phase").forGetter(e -> e.phase)
    ).apply(i, Evolution::new));

    public static final SavedDataType<Evolution> TYPE = new SavedDataType<>(
        Parasitafilia.id("evolution"), Evolution::new, CODEC, null);

    private long points;
    private int phase;

    public Evolution() { this(0, 0); }
    private Evolution(long points, int phase) { this.points = points; this.phase = phase; }

    public static Evolution get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }
    public static Evolution get(ServerLevel level) { return get(level.getServer()); }
    public static int phase(ServerLevel level) { return get(level).phase; }

    public long points() { return points; }
    public int phase() { return phase; }

    /** Suma (o resta) puntos y anuncia los cambios de fase. */
    public void add(MinecraftServer server, long amount) {
        long floor = THRESHOLDS[phase];
        points = Math.max(floor, points + amount);
        int newPhase = phase;
        while (newPhase < MAX_PHASE && points >= THRESHOLDS[newPhase + 1]) newPhase++;
        if (newPhase != phase) {
            phase = newPhase;
            announce(server);
        }
        setDirty();
    }

    /** Fuerza una fase (comando). */
    public void setPhase(MinecraftServer server, int newPhase) {
        phase = Math.max(0, Math.min(MAX_PHASE, newPhase));
        points = THRESHOLDS[phase];
        setDirty();
        announce(server);
    }

    private void announce(MinecraftServer server) {
        Component msg = Component.translatable("parasitafilia.phase.reached", phase,
            Component.translatable("parasitafilia.phase." + phase)).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
        for (var player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(msg);
            player.level().playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.5f, 0.6f + phase * 0.1f);
        }
    }

    /** Multiplicador de vida/daño para parásitos recién aparecidos. */
    public static double statBonus(int phase) {
        return switch (phase) { case 4 -> 0.25; case 5 -> 0.5; default -> phase >= 3 ? 0.1 : 0; };
    }
}
