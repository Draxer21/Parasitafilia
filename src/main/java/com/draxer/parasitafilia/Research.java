package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;

/**
 * Investigación y bestiario del jugador (guardados en sus datos persistentes, se conservan al morir).
 * Niveles: 1 (+10 % daño a parásitos), 2 (contagio recibido -40 %), 3 (inmune a la biomasa),
 * 4 (+25 % daño y el contagio no pasa de la etapa III).
 */
public final class Research {
    public static final int[] TIERS = {10, 30, 70, 150};
    private static final String KEY = "parasitafilia_research";
    private static final String BESTIARY = "parasitafilia_bestiary";

    public static int points(Player player) { return player.getPersistentData().getIntOr(KEY, 0); }

    public static int tier(Player player) {
        int pts = points(player), t = 0;
        while (t < TIERS.length && pts >= TIERS[t]) t++;
        return t;
    }

    public static void addPoints(Player player, int amount) {
        int before = tier(player);
        player.getPersistentData().putInt(KEY, points(player) + amount);
        int after = tier(player);
        if (after >= 4 && player instanceof net.minecraft.server.level.ServerPlayer sp) Logros.award(sp, "investigador");
        if (after > before)
            player.sendSystemMessage(Component.translatable("parasitafilia.research.tier", after,
                Component.translatable("parasitafilia.research.tier." + after)).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
    }

    public static float damageMultiplier(Player player) {
        float m = 1;
        int t = tier(player);
        if (t >= 4) m += 0.25f; else if (t >= 1) m += 0.10f;
        if (QuitinaArmor.antiParasiteWeapon(player.getMainHandItem())) m += 0.35f;
        return m;
    }

    /** Ajusta duración/nivel de un contagio que va a recibir el jugador. */
    public static int[] adjustInfection(Player player, int ticks, int amplifier) {
        int t = tier(player);
        if (t >= 2) ticks = (int) (ticks * 0.6);
        if (QuitinaArmor.fullSet(player)) ticks /= 2;
        if (t >= 4) amplifier = Math.min(amplifier, 2);
        return new int[]{ticks, amplifier};
    }

    public static void recordKill(Player player, Parasite parasite) {
        CompoundTag data = player.getPersistentData().getCompoundOrEmpty(BESTIARY);
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(parasite.getType()).getPath();
        data.putInt(id, data.getIntOr(id, 0) + 1);
        player.getPersistentData().put(BESTIARY, data);
    }

    public static MutableComponent bestiary(Player player) {
        CompoundTag data = player.getPersistentData().getCompoundOrEmpty(BESTIARY);
        MutableComponent out = Component.translatable("parasitafilia.bestiary.title", data.size()).withStyle(ChatFormatting.GOLD);
        for (String id : new java.util.TreeSet<>(data.keySet())) {
            out.append(Component.literal("\n - ")).append(Component.translatable("entity.parasitafilia." + id))
                .append(Component.literal(": " + data.getIntOr(id, 0)));
        }
        return out;
    }

    public static MutableComponent status(Player player) {
        int t = tier(player);
        String next = t < TIERS.length ? String.valueOf(TIERS[t]) : "-";
        return Component.translatable("parasitafilia.research.status", t, points(player), next).withStyle(ChatFormatting.AQUA);
    }

    /** Copia investigación y bestiario al reaparecer. */
    public static void copy(Player from, Player to) {
        to.getPersistentData().putInt(KEY, points(from));
        to.getPersistentData().put(BESTIARY, from.getPersistentData().getCompoundOrEmpty(BESTIARY).copy());
        to.getPersistentData().putBoolean("parasitafilia_simbionte", from.getPersistentData().getBooleanOr("parasitafilia_simbionte", false));
        to.getPersistentData().putBoolean("parasitafilia_guia", from.getPersistentData().getBooleanOr("parasitafilia_guia", false));
        to.getPersistentData().putLong("parasitafilia_inmune", from.getPersistentData().getLongOr("parasitafilia_inmune", 0L));
    }

    private Research() {}
}
