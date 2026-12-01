package com.draxer.parasitafilia;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lista de los 90 mobs vanilla de 26.2 que tienen versión infectada, con su comportamiento.
 * El id interno es "infectado_" + id vanilla (p. ej. parasitafilia:infectado_cow).
 */
public final class InfectedRoster {
    public static final int FLY = 1, SWIM = 2, RANGED = 4, EXPLODE = 8, TELEPORT = 16, TANK = 32, HUMANOID = 64, BOSS = 128, SPLIT = 256, SMALL = 512;

    /** id vanilla → banderas de comportamiento. Orden estable (determina el registro). */
    public static final Map<String, Integer> MOBS = new LinkedHashMap<>();

    private static void add(int flags, String... ids) { for (String id : ids) MOBS.merge(id, flags, (a, b) -> a | b); }

    static {
        // Animales terrestres y criaturas
        add(0, "armadillo", "camel", "cat", "chicken", "cow", "donkey", "fox", "frog", "goat", "horse", "mooshroom",
            "mule", "ocelot", "panda", "pig", "rabbit", "sheep", "skeleton_horse", "wolf", "zombie_horse", "strider", "copper_golem");
        add(TANK, "camel", "camel_husk", "polar_bear", "sniffer", "iron_golem", "ravager", "warden", "hoglin", "zoglin",
            "giant", "creaking", "piglin_brute", "elder_guardian");
        add(RANGED, "llama", "trader_llama", "snow_golem");
        add(SMALL, "chicken", "rabbit", "frog", "armadillo", "endermite", "silverfish", "bat", "bee", "allay", "vex", "parrot",
            "cod", "salmon", "pufferfish", "tropical_fish", "tadpole", "cave_spider");
        // Voladores
        add(FLY, "allay", "bat", "bee", "parrot", "phantom", "vex");
        add(FLY | RANGED, "ghast", "happy_ghast", "blaze");
        // Acuáticos
        add(SWIM, "axolotl", "cod", "salmon", "pufferfish", "tropical_fish", "squid", "glow_squid", "dolphin", "tadpole",
            "turtle", "nautilus", "zombie_nautilus", "drowned");
        add(SWIM | RANGED, "guardian", "elder_guardian");
        // Monstruos y humanoides
        add(HUMANOID, "zombie", "husk", "drowned", "zombie_villager", "villager", "wandering_trader", "vindicator",
            "piglin", "piglin_brute", "zombified_piglin", "wither_skeleton", "giant");
        add(HUMANOID | RANGED, "skeleton", "stray", "bogged", "parched", "pillager", "evoker", "illusioner", "witch");
        add(RANGED, "breeze", "shulker");
        add(0, "spider", "cave_spider", "creaking");
        add(EXPLODE, "creeper");
        add(TELEPORT, "enderman", "endermite", "shulker");
        add(SPLIT, "slime", "magma_cube", "sulfur_cube");
        add(SMALL, "silverfish");
        // Jefes
        add(BOSS | FLY | RANGED, "wither", "ender_dragon");
    }

    public static boolean has(String id, int flag) { return (MOBS.getOrDefault(id, 0) & flag) != 0; }

    /** Fase mínima de aparición natural; los jefes solo aparecen por conversión. */
    public static int requiredPhase(String id) {
        if (has(id, BOSS)) return 99;
        if (has(id, TANK)) return 3;
        if (has(id, FLY) || has(id, RANGED) || has(id, EXPLODE)) return 2;
        return 1;
    }

    private InfectedRoster() {}
}
