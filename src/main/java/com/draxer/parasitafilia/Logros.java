package com.draxer.parasitafilia;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Logros otorgados por código y libro guía de bienvenida. */
public final class Logros {
    /** Otorga un logro con criterio "trigger" (data/parasitafilia/advancement/<id>.json). */
    public static void award(ServerPlayer player, String id) {
        var holder = player.level().getServer().getAdvancements().get(Parasitafilia.id(id));
        if (holder != null) player.getAdvancements().award(holder, "trigger");
    }

    public static void awardAll(net.minecraft.server.MinecraftServer server, String id) {
        for (var p : server.getPlayerList().getPlayers()) award(p, id);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (Evolution.get(player.level().getServer()).maxPhase() >= 5) award(player, "apocalipsis");
        if (player.getPersistentData().getBooleanOr("parasitafilia_guia", false)) return;
        player.getPersistentData().putBoolean("parasitafilia_guia", true);
        player.getInventory().add(guide());
    }

    /** Libro guía de la colmena (texto traducible). */
    public static ItemStack guide() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> pages = new java.util.ArrayList<>();
        for (int i = 1; i <= 8; i++) pages.add(Filterable.passThrough(Component.translatable("parasitafilia.guide.page" + i)));
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Parasitafilia"), "Dr. Draxer", 0, pages, true));
        return book;
    }

    private Logros() {}
}
