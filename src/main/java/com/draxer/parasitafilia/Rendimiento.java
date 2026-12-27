package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Medidor de costo del mod: cuánto tarda cada parte suya en el hilo del servidor, promediado en los últimos 5 segundos.
 * Se lee con /parasitafilia rendimiento, para saber si la lentitud de un mundo viene de aquí o de otro mod.
 */
public final class Rendimiento {
    private Rendimiento() {}

    public static final int PARASITOS = 0, BLOQUES = 1, SISTEMAS = 2, TICK = 3, COUNT = 4;
    private static final int WINDOW = 100;
    private static final long[] now = new long[COUNT];
    private static final long[][] ring = new long[COUNT][WINDOW];
    private static int cursor, filled;
    private static long tickStart;

    /** Suma lo que tardó algo que empezó en {@code start} (System.nanoTime()). Solo desde el hilo del servidor. */
    static void add(int section, long start) { now[section] += System.nanoTime() - start; }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void begin(ServerTickEvent.Pre event) {
        java.util.Arrays.fill(now, 0);
        tickStart = System.nanoTime();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void end(ServerTickEvent.Post event) {
        if (tickStart == 0) return;
        add(TICK, tickStart);
        for (int i = 0; i < COUNT; i++) ring[i][cursor] = now[i];
        cursor = (cursor + 1) % WINDOW;
        filled = Math.min(WINDOW, filled + 1);
    }

    /** Lo que tardó una parte en el último tick completo, en ms. */
    static double last(int section) { return now[section] / 1e6; }

    /** Promedio de la ventana, en ms por tick. */
    public static double average(int section) {
        if (filled == 0) return 0;
        long sum = 0;
        for (int i = 0; i < filled; i++) sum += ring[section][i];
        return sum / 1e6 / filled;
    }

    public static MutableComponent report(MinecraftServer server) {
        int total = 0, asleep = 0;
        for (ServerLevel level : server.getAllLevels())
            for (var e : level.getAllEntities()) if (e instanceof Parasite p) { total++; if (p.isResting()) asleep++; }
        double own = average(PARASITOS) + average(BLOQUES) + average(SISTEMAS), tick = average(TICK);
        MutableComponent out = Component.translatable("parasitafilia.perf.title").withStyle(ChatFormatting.GOLD);
        out.append(line("parasitafilia.perf.parasites", ms(average(PARASITOS)), total, asleep));
        out.append(line("parasitafilia.perf.blocks", ms(average(BLOQUES))));
        out.append(line("parasitafilia.perf.systems", ms(average(SISTEMAS))));
        out.append(line("parasitafilia.perf.total", ms(own), ms(tick), tick <= 0 ? 0 : Math.round(own / tick * 100))
            .withStyle(own < 5 ? ChatFormatting.GREEN : own < 15 ? ChatFormatting.YELLOW : ChatFormatting.RED));
        return out;
    }

    private static MutableComponent line(String key, Object... args) {
        return Component.literal("\n").append(Component.translatable(key, args)).withStyle(ChatFormatting.GRAY);
    }

    private static String ms(double v) { return String.format(java.util.Locale.ROOT, "%.2f", v); }
}
