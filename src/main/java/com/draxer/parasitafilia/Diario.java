package com.draxer.parasitafilia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Diario del brote: crónica automática del servidor ("Día 12: la aldea del norte cayó"). */
public final class Diario extends SavedData {
    private record Entry(long day, String key, List<String> args) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("d").forGetter(Entry::day), Codec.STRING.fieldOf("k").forGetter(Entry::key),
            Codec.STRING.listOf().fieldOf("a").forGetter(Entry::args)).apply(i, Entry::new));
    }

    public static final Codec<Diario> CODEC = RecordCodecBuilder.create(i -> i.group(
        Entry.CODEC.listOf().fieldOf("entries").forGetter(d -> d.entries),
        Codec.LONG.listOf().optionalFieldOf("villages", List.of()).forGetter(d -> new ArrayList<>(d.villages))
    ).apply(i, Diario::new));
    public static final SavedDataType<Diario> TYPE = new SavedDataType<>(Parasitafilia.id("diario"), Diario::new, CODEC, null);

    private final List<Entry> entries = new ArrayList<>();
    private final Set<Long> villages = new HashSet<>();

    public Diario() {}
    private Diario(List<Entry> e, List<Long> v) { entries.addAll(e); villages.addAll(v); }

    public static Diario get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }

    public static void log(MinecraftServer server, String key, Object... args) {
        var d = get(server);
        List<String> a = new ArrayList<>();
        for (Object o : args) a.add(o instanceof Component c ? c.getString() : String.valueOf(o));
        d.entries.add(new Entry(server.overworld().getOverworldClockTime() / 24000L + 1, key, a));
        while (d.entries.size() > 120) d.entries.removeFirst();
        d.setDirty();
    }

    /** Marca una aldea como caída; devuelve false si ya lo estaba. */
    public boolean markVillage(long chunkKey) {
        boolean added = villages.add(chunkKey);
        if (added) setDirty();
        return added;
    }

    /** Libro "Diario del brote": se rehace al abrirlo. */
    public static final class Libro extends Item {
        public Libro(Properties p) { super(p); }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer sp && level.getServer() != null) {
                var d = get(level.getServer());
                List<Filterable<Component>> pages = new ArrayList<>();
                MutableComponent page = Component.translatable("parasitafilia.diary.title").copy().append(Component.literal("\n\n"));
                int lines = 0;
                if (d.entries.isEmpty()) page.append(Component.translatable("parasitafilia.diary.empty"));
                for (Entry e : d.entries) {
                    page.append(Component.translatable("parasitafilia.diary.day", e.day()).withStyle(net.minecraft.ChatFormatting.DARK_RED))
                        .append(Component.literal(" ")).append(Component.translatable(e.key(), e.args().toArray())).append(Component.literal("\n"));
                    if (++lines >= 4) { pages.add(Filterable.passThrough(page)); page = Component.empty().copy(); lines = 0; }
                }
                if (lines > 0 || pages.isEmpty()) pages.add(Filterable.passThrough(page));
                var stack = player.getItemInHand(hand);
                stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Diario"), "Parasitafilia", 0, pages, true));
                sp.openItemGui(stack, hand);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
