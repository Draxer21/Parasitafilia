package com.draxer.parasitafilia;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;

/** Bestiario (libro que se rehace con tus datos al abrirlo) y Mapa de infección. */
public final class HerramientasItems {
    public static final class Bestiario extends Item {
        public Bestiario(Properties p) { super(p); }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer sp && level instanceof ServerLevel) {
                var stack = player.getItemInHand(hand);
                List<Filterable<Component>> pages = new ArrayList<>();
                MutableComponent first = Component.translatable("parasitafilia.bestiary.book.title").copy()
                    .append(Component.literal("\n\n")).append(Research.status(player)).append(Component.literal("\n\n"))
                    .append(Component.translatable("parasitafilia.bestiary.book.intro"));
                pages.add(Filterable.passThrough(first));
                var data = player.getPersistentData().getCompoundOrEmpty("parasitafilia_bestiary");
                for (String id : new java.util.TreeSet<>(data.keySet())) {
                    MutableComponent page = Component.translatable("entity.parasitafilia." + id).copy().withStyle(net.minecraft.ChatFormatting.BOLD)
                        .append(Component.literal("\n\n")).append(Component.translatable("parasitafilia.bestiary.book.kills", data.getIntOr(id, 0)))
                        .append(Component.literal("\n\n")).append(Component.translatable(weaknessKey(id)));
                    pages.add(Filterable.passThrough(page));
                }
                if (data.isEmpty()) pages.add(Filterable.passThrough(Component.translatable("parasitafilia.bestiary.book.empty")));
                stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Bestiario"), player.getName().getString(), 0, pages, true));
                sp.openItemGui(stack, hand);
            }
            return InteractionResult.SUCCESS;
        }

        static String weaknessKey(String id) {
            if (id.startsWith("infectado_")) return "parasitafilia.weakness.infectado";
            return switch (id) {
                case "rastrero", "escupidor", "bruto", "nodo", "alado", "emboscador", "fusionado", "reina", "gusano", "leviatan", "corazon_colmena", "excavador", "recolector", "carronero" -> "parasitafilia.weakness." + id;
                default -> "parasitafilia.weakness.generic";
            };
        }
    }

    public static final class Mapa extends Item {
        public Mapa(Properties p) { super(p); }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel server) {
                player.sendSystemMessage(Comandos.map(server, player.blockPosition()));
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 40);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private HerramientasItems() {}
}
