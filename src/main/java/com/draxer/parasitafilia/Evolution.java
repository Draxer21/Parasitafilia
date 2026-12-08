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

    /** Tipos de daño a los que la colmena puede adaptarse. */
    public enum Adapt { FUEGO, PROYECTIL, EXPLOSION, MAGIA, CUERPO_A_CUERPO }
    /** Daño acumulado necesario para cada nivel de adaptación (1-3). */
    public static final int[] ADAPT_THRESHOLDS = {350, 1100, 2600};

    public static final Codec<Evolution> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.LONG.fieldOf("points").forGetter(e -> e.points),
        Codec.INT.fieldOf("phase").forGetter(e -> e.phase),
        Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("adapt", java.util.Map.of()).forGetter(e -> e.adaptDamage),
        Codec.INT.optionalFieldOf("max_phase", 0).forGetter(e -> e.maxPhase)
    ).apply(i, Evolution::new));

    public static final SavedDataType<Evolution> TYPE = new SavedDataType<>(
        Parasitafilia.id("evolution"), Evolution::new, CODEC, null);

    private long points;
    private int phase;
    private final java.util.Map<String, Double> adaptDamage = new java.util.HashMap<>();
    private int maxPhase;

    public Evolution() { this(0, 0, java.util.Map.of(), 0); }
    private Evolution(long points, int phase, java.util.Map<String, Double> adapt, int maxPhase) {
        this.points = points; this.phase = phase; this.adaptDamage.putAll(adapt); this.maxPhase = maxPhase;
    }

    /** Fase más alta alcanzada por cualquier zona (para jefes y eventos globales). */
    public int maxPhase() { return Math.max(maxPhase, phase); }
    public void noteMaxPhase(int p) { if (p > maxPhase) { maxPhase = p; setDirty(); } }

    public static boolean zonesEnabled() { return Config.get(Config.ZONES, true); }

    /** Fase en una posición: la de su zona (o la global si las zonas están desactivadas). */
    public static int phaseAt(ServerLevel level, net.minecraft.core.BlockPos pos) {
        return zonesEnabled() ? Zones.get(level).phaseAt(pos) : phase(level);
    }

    /** Suma puntos de evolución donde ocurrió algo. */
    public static void addAt(ServerLevel level, net.minecraft.core.BlockPos pos, long amount) {
        if (zonesEnabled()) Zones.get(level).add(level, pos, amount);
        else get(level).add(level.getServer(), amount);
    }

    /** Nivel de adaptación (0-3) de la colmena a un tipo de daño. */
    public int adaptation(Adapt type) {
        double dmg = adaptDamage.getOrDefault(type.name(), 0.0);
        int level = 0;
        while (level < ADAPT_THRESHOLDS.length && dmg >= ADAPT_THRESHOLDS[level]) level++;
        return level;
    }

    public java.util.Map<String, Double> adaptDamage() { return adaptDamage; }

    /** Registra daño recibido por parásitos y anuncia nuevas adaptaciones. */
    public void recordDamage(MinecraftServer server, Adapt type, double amount) {
        int before = adaptation(type);
        adaptDamage.merge(type.name(), amount, Double::sum);
        int after = adaptation(type);
        setDirty();
        if (after > before) {
            Component msg = Component.translatable("parasitafilia.adapt.gained",
                Component.translatable("parasitafilia.adapt." + type.name().toLowerCase(java.util.Locale.ROOT)), after)
                .withStyle(ChatFormatting.DARK_PURPLE);
            for (var player : server.getPlayerList().getPlayers()) player.sendSystemMessage(msg);
        }
    }

    /** Reinicia la adaptación (comando). */
    public void resetAdaptation() { adaptDamage.clear(); setDirty(); }

    public static Evolution get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }
    public static Evolution get(ServerLevel level) { return get(level.getServer()); }
    public static int phase(ServerLevel level) { return get(level).phase; }

    public long points() { return points; }
    public int phase() { return phase; }

    /** Suma (o resta) puntos y anuncia los cambios de fase. */
    public void add(MinecraftServer server, long amount) {
        if (amount > 0) amount = Regulador.dormant(server.overworld()) ? 0 : Math.round(amount * Config.get(Config.EVOLUTION_SPEED, 1.0) * Regulador.evolution(server.overworld()));
        long floor = THRESHOLDS[phase];
        points = Math.max(floor, points + amount);
        int newPhase = phase;
        while (newPhase < MAX_PHASE && points >= THRESHOLDS[newPhase + 1]) newPhase++;
        if (newPhase != phase) {
            phase = newPhase;
            announce(server);
            noteMaxPhase(phase);
            for (var level : server.getAllLevels()) HiveEvents.phaseEvent(level, level.players(), phase);
            if (phase >= 5) Logros.awardAll(server, "apocalipsis");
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
