package com.draxer.parasitafilia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Regulador de la colmena: ajustes de la infección para ESTE mundo, editables en partida con el ítem.
 * Se suman a la config del mod (multiplican sus velocidades). Solo el dueño de la partida individual,
 * un operador o alguien en creativo puede cambiarlos; el resto solo los ve.
 */
public final class Regulador extends SavedData {
    public static final int PAUSA = 0, GRACIA = 1, EXPANSION = 2, EVOLUCION = 3, CONTAGIO = 4, APARICION = 5, FOCOS = 6, ZONA_SEGURA = 7, ALDEAS = 8;
    public static final int COUNT = 9;
    public static final String[] KEYS = {"pausa", "gracia", "expansion", "evolucion", "contagio", "aparicion", "focos", "zona_segura", "aldeas"};
    /** Mínimo, máximo y paso de cada ajuste (los sí/no van de 0 a 1). */
    public static final double[][] RANGE = {{0, 1, 1}, {0, 60, 1}, {0, 3, 0.25}, {0, 3, 0.25}, {0, 2, 0.25}, {0, 1, 0.1}, {0, 10, 1}, {0, 512, 32}, {0, 1, 1}};
    public static final double[] DEFAULT = {0, 3, 1, 1, 1, 1, 3, 128, 1};
    public static final double[][] PRESETS = {
        {0, 10, 0.5, 0.5, 0.5, 0.5, 1, 256, 1},   // tranquila
        DEFAULT,                                   // normal
        {0, 0, 2, 2, 1.5, 1, 6, 0, 0},            // apocalipsis
    };

    private final double[] values = DEFAULT.clone();

    public static final Codec<Regulador> CODEC = Codec.DOUBLE.listOf().xmap(l -> {
        var r = new Regulador();
        for (int i = 0; i < Math.min(COUNT, l.size()); i++) r.values[i] = l.get(i);
        return r;
    }, r -> java.util.Arrays.stream(r.values).boxed().toList());
    public static final SavedDataType<Regulador> TYPE = new SavedDataType<>(Parasitafilia.id("regulador"), Regulador::new, CODEC, null);

    public static Regulador get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }
    public double value(int i) { return values[i]; }

    public void set(int i, double v) {
        if (i < 0 || i >= COUNT) return;
        double[] r = RANGE[i];
        v = Math.round(Math.max(r[0], Math.min(r[1], v)) / r[2]) * r[2];
        values[i] = v;
        setDirty();
    }

    public void preset(int p) {
        if (p < 0 || p >= PRESETS.length) return;
        System.arraycopy(PRESETS[p], 0, values, 0, COUNT);
        setDirty();
    }

    // ---- Lecturas rápidas para el resto del mod ----
    private static Regulador of(Level level) { return level.getServer() == null ? null : get(level.getServer()); }
    public static long day(MinecraftServer server) { return server.overworld().getOverworldClockTime() / 24000L; }

    /** ¿La infección está detenida (pausa o días de gracia)? */
    public static boolean dormant(Level level) {
        var r = of(level);
        if (r == null) return false;
        return r.values[PAUSA] >= 0.5 || day(level.getServer()) < (long) r.values[GRACIA];
    }

    public static double expansion(Level level) { var r = of(level); return r == null ? 1 : r.values[EXPANSION]; }
    public static double evolution(Level level) { var r = of(level); return r == null ? 1 : r.values[EVOLUCION]; }
    public static double contagion(Level level) { var r = of(level); return r == null ? 1 : r.values[CONTAGIO]; }
    public static double spawns(Level level) { var r = of(level); return r == null ? 1 : r.values[APARICION]; }
    public static int maxFocos(Level level) { var r = of(level); return r == null ? 3 : (int) r.values[FOCOS]; }

    /** Cerca del punto de aparición del mundo (zona segura) o, si se protegen, de una aldea. */
    public static boolean safeSpot(ServerLevel level, BlockPos pos) {
        var r = of(level);
        if (r == null || !level.dimension().equals(Level.OVERWORLD)) return false;
        int radius = (int) r.values[ZONA_SEGURA];
        if (radius > 0) {
            BlockPos spawn = level.getRespawnData().pos();
            long dx = spawn.getX() - pos.getX(), dz = spawn.getZ() - pos.getZ();
            if (dx * dx + dz * dz < (long) radius * radius) return true;
        }
        return r.values[ALDEAS] >= 0.5 && level.isCloseToVillage(pos, 6);
    }

    // ---- Permisos y red ----
    public static boolean canEdit(ServerPlayer p) {
        var server = p.level().getServer();
        if (p.isCreative() || server.isSingleplayer()) return true;
        return net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS).test(p.createCommandSourceStack());
    }

    public static void sync(ServerPlayer p, boolean open) {
        var r = get(p.level().getServer());
        var tag = new CompoundTag();
        for (int i = 0; i < COUNT; i++) tag.putDouble(KEYS[i], r.values[i]);
        PacketDistributor.sendToPlayer(p, new Red.Regulador(tag, canEdit(p), (int) day(p.level().getServer()), open));
    }

    public static void change(ServerPlayer p, int field, double value) {
        if (!canEdit(p)) return;
        var r = get(p.level().getServer());
        if (field >= 100) r.preset(field - 100); else r.set(field, value);
        for (var other : p.level().getServer().getPlayerList().getPlayers()) sync(other, false);
    }

    /** El dueño de la partida (u operador) recibe el regulador al entrar por primera vez. */
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !canEdit(p)) return;
        if (p.getPersistentData().getBooleanOr("pf_regulador_dado", false)) return;
        p.getPersistentData().putBoolean("pf_regulador_dado", true);
        p.getInventory().add(new ItemStack(Parasitafilia.REGULADOR.get()));
        p.sendSystemMessage(Component.translatable("parasitafilia.regulador.given").withStyle(ChatFormatting.DARK_AQUA));
    }

    public static final class ReguladorItem extends Item {
        public ReguladorItem(Properties p) { super(p); }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer sp) sync(sp, true);
            return InteractionResult.SUCCESS;
        }
    }
}
