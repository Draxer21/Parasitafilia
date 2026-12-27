package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.Parasitafilia;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Trozos de carne de las muertes: existen solo en el cliente, así el servidor no los simula ni los guarda. */
@EventBusSubscriber(modid = Parasitafilia.MODID, value = Dist.CLIENT)
public final class Trozos {
    private Trozos() {}

    private static final int MAX = 150;
    private record Chunk(ItemEntity entity, int until) {}
    private static final ArrayDeque<Chunk> ALIVE = new ArrayDeque<>();
    /** IDs negativos y propios: nunca chocan con los que reparte el servidor. */
    private static int nextId = -1_500_000_000;
    private static int clock;

    public static void burst(double x, double y, double z, int count) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        if (Boolean.getBoolean("parasitafilia.clienttest"))
            com.mojang.logging.LogUtils.getLogger().info("[Parasitafilia clienttest] trozos visuales: {} en {} {} {}", count, (int) x, (int) y, (int) z);
        var r = level.getRandom();
        for (int i = 0; i < count; i++) {
            if (ALIVE.size() >= MAX) ALIVE.poll().entity.discard();
            var it = new ItemEntity(level, x, y, z, new ItemStack(Parasitafilia.CARNE_PARASITARIA.get()));
            it.setId(nextId++);
            it.setDeltaMovement((r.nextDouble() - 0.5) * 0.5, 0.25 + r.nextDouble() * 0.35, (r.nextDouble() - 0.5) * 0.5);
            level.addEntity(it);
            ALIVE.add(new Chunk(it, clock + 100 + r.nextInt(80)));
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) { ALIVE.clear(); return; }
        if (mc.isPaused()) return;
        clock++;
        if (!ALIVE.isEmpty()) ALIVE.removeIf(c -> {
            if (c.entity.isRemoved()) return true;
            if (c.entity.level() == mc.level && clock < c.until) return false;
            c.entity.discard();
            return true;
        });
    }
}
