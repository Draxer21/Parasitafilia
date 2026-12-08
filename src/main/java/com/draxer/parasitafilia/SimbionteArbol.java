package com.draxer.parasitafilia;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Árbol de habilidades del simbionte: tres ramas de tres nodos. Cada nodo cuesta puntos (se ganan devorando
 * y descansando sobre la colmena) y pide el anterior de su rama. Ácido y Llamada son habilidades activas:
 * se elige una en el panel y se usa con el Órgano simbionte agachado.
 */
public final class SimbionteArbol {
    private SimbionteArbol() {}

    public static final int DEPREDADOR = 0, COLMENA = 1, ADAPTACION = 2;
    public static final int GARRAS = 0, ACIDO = 1, FRENESI = 2, LLAMADA = 3, CAMUFLAJE = 4, MENTE = 5, SALTO = 6, PIEL = 7, REGENERACION = 8;
    public static final int COUNT = 9;
    /** Coste de cada nodo, en el orden de los ids. */
    public static final int[] COST = {5, 10, 20, 8, 15, 25, 4, 12, 22};
    public static final String[] KEYS = {"garras", "acido", "frenesi", "llamada", "camuflaje", "mente", "salto", "piel", "regeneracion"};

    private static final String SPENT = "parasitafilia_simbionte_gastado", MASK = "parasitafilia_simbionte_nodos", ACTIVE = "parasitafilia_simbionte_activa";

    public static int branch(int node) { return node / 3; }
    public static int tier(int node) { return node % 3; }
    public static boolean isActive(int node) { return node == ACIDO || node == LLAMADA; }

    public static int mask(Player p) { return p.getPersistentData().getIntOr(MASK, 0); }
    public static int spent(Player p) { return p.getPersistentData().getIntOr(SPENT, 0); }
    public static int available(Player p) { return SimbionteHabilidades.points(p) - spent(p); }
    public static int active(Player p) { return p.getPersistentData().getIntOr(ACTIVE, -1); }
    public static boolean has(Player p, int node) { return Simbiosis.is(p) && (mask(p) & (1 << node)) != 0; }
    public static boolean has(int mask, int node) { return (mask & (1 << node)) != 0; }

    /** ¿Se puede comprar este nodo con esta máscara y estos puntos libres? */
    public static boolean canUnlock(int mask, int available, int node) {
        if (node < 0 || node >= COUNT || has(mask, node) || available < COST[node]) return false;
        return tier(node) == 0 || has(mask, node - 1);
    }

    public static boolean unlock(ServerPlayer p, int node) {
        if (!Simbiosis.is(p) || !canUnlock(mask(p), available(p), node)) return false;
        p.getPersistentData().putInt(MASK, mask(p) | (1 << node));
        p.getPersistentData().putInt(SPENT, spent(p) + COST[node]);
        if (isActive(node) && active(p) < 0) p.getPersistentData().putInt(ACTIVE, node);
        p.level().playSound(null, p.blockPosition(), ParasiteSounds.LATIDO.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1.4f);
        p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("parasitafilia.symbiont.unlock",
            net.minecraft.network.chat.Component.translatable("parasitafilia.symbiont.node." + KEYS[node]))
            .withStyle(net.minecraft.ChatFormatting.DARK_PURPLE, net.minecraft.ChatFormatting.BOLD));
        return true;
    }

    public static void select(ServerPlayer p, int node) {
        if (isActive(node) && has(p, node)) p.getPersistentData().putInt(ACTIVE, node);
    }

    /** Si el simbionte se cura, el árbol se olvida (los puntos ganados se quedan por si vuelve). */
    public static void reset(Player p) {
        p.getPersistentData().putInt(MASK, 0);
        p.getPersistentData().putInt(SPENT, 0);
        p.getPersistentData().putInt(ACTIVE, -1);
    }

    public static void sync(ServerPlayer p, boolean open) {
        PacketDistributor.sendToPlayer(p, new Red.Simbionte(Simbiosis.is(p), SimbionteHabilidades.points(p), spent(p), mask(p), active(p), open));
    }
}
