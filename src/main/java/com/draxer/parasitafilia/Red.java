package com.draxer.parasitafilia;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Sincronización servidor → cliente: estado de la zona del jugador y etapa visible del contagio de cada jugador. */
public final class Red {
    /** Estado para el HUD, la niebla y la música del propio jugador. */
    public record Estado(int phase, int trend, int size, boolean bloodMoon, boolean acidRain) implements CustomPacketPayload {
        public static final Type<Estado> TYPE = new Type<>(Parasitafilia.id("estado"));
        public static final StreamCodec<ByteBuf, Estado> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Estado::phase, ByteBufCodecs.VAR_INT, Estado::trend, ByteBufCodecs.VAR_INT, Estado::size,
            ByteBufCodecs.BOOL, Estado::bloodMoon, ByteBufCodecs.BOOL, Estado::acidRain, Estado::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Etapa visible del contagio de un jugador (0 sano, 1-5 etapas, 9 simbionte). */
    public record Contagio(int entityId, int stage) implements CustomPacketPayload {
        public static final Type<Contagio> TYPE = new Type<>(Parasitafilia.id("contagio"));
        public static final StreamCodec<ByteBuf, Contagio> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Contagio::entityId, ByteBufCodecs.VAR_INT, Contagio::stage, Contagio::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Si la colmena llegó al End (el dragón se dibuja infectado). */
    public record Dragon(boolean infected, boolean hydra) implements CustomPacketPayload {
        public static final Type<Dragon> TYPE = new Type<>(Parasitafilia.id("dragon"));
        public static final StreamCodec<ByteBuf, Dragon> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Dragon::infected, ByteBufCodecs.BOOL, Dragon::hydra, Dragon::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    private static final Map<UUID, Integer> LAST_DRAGON = new HashMap<>();

    /** Estado del árbol del simbionte (servidor → cliente); open abre el panel. */
    public record Simbionte(boolean symbiont, int earned, int spent, int mask, int active, boolean open) implements CustomPacketPayload {
        public static final Type<Simbionte> TYPE = new Type<>(Parasitafilia.id("simbionte"));
        public static final StreamCodec<ByteBuf, Simbionte> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, Simbionte::symbiont, ByteBufCodecs.VAR_INT, Simbionte::earned, ByteBufCodecs.VAR_INT, Simbionte::spent,
            ByteBufCodecs.VAR_INT, Simbionte::mask, ByteBufCodecs.INT, Simbionte::active, ByteBufCodecs.BOOL, Simbionte::open, Simbionte::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Acción en el panel (cliente → servidor): 0 desbloquear nodo, 1 elegir habilidad activa. */
    public record SimbionteAccion(int kind, int node) implements CustomPacketPayload {
        public static final Type<SimbionteAccion> TYPE = new Type<>(Parasitafilia.id("simbionte_accion"));
        public static final StreamCodec<ByteBuf, SimbionteAccion> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SimbionteAccion::kind, ByteBufCodecs.VAR_INT, SimbionteAccion::node, SimbionteAccion::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Ajustes del regulador de la colmena (servidor → cliente). */
    public record Regulador(net.minecraft.nbt.CompoundTag values, boolean canEdit, int day, boolean open) implements CustomPacketPayload {
        public static final Type<Regulador> TYPE = new Type<>(Parasitafilia.id("regulador"));
        public static final StreamCodec<ByteBuf, Regulador> CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, Regulador::values, ByteBufCodecs.BOOL, Regulador::canEdit, ByteBufCodecs.VAR_INT, Regulador::day,
            ByteBufCodecs.BOOL, Regulador::open, Regulador::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Cambio en el regulador (cliente → servidor): campo y valor; campo 100+ aplica un preset. */
    public record ReguladorCambio(int field, double value) implements CustomPacketPayload {
        public static final Type<ReguladorCambio> TYPE = new Type<>(Parasitafilia.id("regulador_cambio"));
        public static final StreamCodec<ByteBuf, ReguladorCambio> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ReguladorCambio::field, ByteBufCodecs.DOUBLE, ReguladorCambio::value, ReguladorCambio::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Muerte de un parásito: el cliente hace saltar los trozos de carne. */
    public record Trozos(double x, double y, double z, int count) implements CustomPacketPayload {
        public static final Type<Trozos> TYPE = new Type<>(Parasitafilia.id("trozos"));
        public static final StreamCodec<ByteBuf, Trozos> CODEC = StreamCodec.composite(ByteBufCodecs.DOUBLE, Trozos::x, ByteBufCodecs.DOUBLE, Trozos::y,
            ByteBufCodecs.DOUBLE, Trozos::z, ByteBufCodecs.VAR_INT, Trozos::count, Trozos::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** A un mob le cortaron un miembro: cada cliente lo hace volar. */
    public record Corte(int entityId, int limb, double px, double pz) implements CustomPacketPayload {
        public static final Type<Corte> TYPE = new Type<>(Parasitafilia.id("corte"));
        public static final StreamCodec<ByteBuf, Corte> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Corte::entityId, ByteBufCodecs.VAR_INT, Corte::limb,
            ByteBufCodecs.DOUBLE, Corte::px, ByteBufCodecs.DOUBLE, Corte::pz, Corte::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void register(IEventBus bus) { bus.addListener(Red::payloads); }

    private static void payloads(RegisterPayloadHandlersEvent event) {
        var reg = event.registrar("1").optional();
        reg.playToClient(Estado.TYPE, Estado.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.apply(p)));
        reg.playToClient(Corte.TYPE, Corte.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.cut.cut(p.entityId(), p.limb(), p.px(), p.pz())));
        reg.playToClient(Trozos.TYPE, Trozos.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.chunks.burst(p.x(), p.y(), p.z(), Math.min(12, p.count()))));
        reg.playToClient(Contagio.TYPE, Contagio.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.STAGES.put(p.entityId(), p.stage())));
        reg.playToClient(Regulador.TYPE, Regulador.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.regulador(p)));
        reg.playToServer(ReguladorCambio.TYPE, ReguladorCambio.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) com.draxer.parasitafilia.Regulador.change(sp, p.field(), p.value());
        }));
        reg.playToClient(Simbionte.TYPE, Simbionte.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.symbiont(p)));
        reg.playToServer(SimbionteAccion.TYPE, SimbionteAccion.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            if (p.kind() == 0) SimbionteArbol.unlock(sp, p.node());
            else if (p.kind() == 1) SimbionteArbol.select(sp, p.node());
            SimbionteArbol.sync(sp, false);
        }));
        reg.playToClient(Dragon.TYPE, Dragon.CODEC, (p, ctx) -> ctx.enqueueWork(() -> { ClientBridge.dragonInfected = p.infected(); ClientBridge.hydra = p.hydra(); }));
    }

    // ---- Lado servidor ----
    private static final Map<UUID, Integer> LAST_STAGE = new HashMap<>();
    private static final Map<UUID, long[]> LAST_ZONE = new HashMap<>();
    private static final Map<Long, Long> LAST_POINTS = new HashMap<>();
    private static final Map<Long, Integer> TREND = new HashMap<>();

    public static int stageOf(ServerPlayer p) {
        if (Simbiosis.is(p)) return 9;
        var e = p.getEffect(Parasitafilia.CONTAGIO);
        return e == null ? 0 : Math.min(5, e.getAmplifier() + 1);
    }

    /** Llamado cada 20 ticks por jugador. */
    static void tickPlayer(ServerLevel level, ServerPlayer player, boolean bloodMoon, boolean acidRain) {
        int phase = Evolution.phaseAt(level, player.blockPosition());
        int size = 1, trend = 0;
        long root = 0;
        if (Evolution.zonesEnabled()) {
            var z = Zones.get(level);
            root = z.root(Zones.key(player.blockPosition()));
            size = z.size(root);
            trend = TREND.getOrDefault(root, 0);
        }
        PacketDistributor.sendToPlayer(player, new Estado(phase, trend, size, bloodMoon, acidRain));
        boolean dragon = EndInfeccion.infected(level.getServer());
        boolean hydra = EndInfeccion.hydra(level.getServer());
        int code = (dragon ? 1 : 0) | (hydra ? 2 : 0);
        Integer lastDragon = LAST_DRAGON.put(player.getUUID(), code);
        if (lastDragon == null || lastDragon != code || level.getGameTime() % 200 < 20) PacketDistributor.sendToPlayer(player, new Dragon(dragon, hydra));
        // Aviso al cambiar de zona
        long[] last = LAST_ZONE.get(player.getUUID());
        long dim = level.dimension().identifier().hashCode();
        if (last == null || last[0] != root || last[1] != phase || last[2] != dim) {
            if (last != null) Avisos.zoneChanged(player, phase, trend, size, last[1]);
            LAST_ZONE.put(player.getUUID(), new long[]{root, phase, dim});
        }
        // Contagio visible
        int stage = stageOf(player);
        Integer prev = LAST_STAGE.put(player.getUUID(), stage);
        if (prev == null || prev != stage) PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new Contagio(player.getId(), stage));
    }

    /** Cada minuto: tendencia (creciendo/estable/retrocediendo) de las colmenas con jugadores. */
    static void sampleTrends(ServerLevel level) {
        if (!Evolution.zonesEnabled()) return;
        var z = Zones.get(level);
        for (var p : level.players()) {
            long root = z.root(Zones.key(p.blockPosition()));
            long now = z.pointsOf(root);
            Long before = LAST_POINTS.put(root, now);
            TREND.put(root, before == null ? 0 : Long.compare(now, before));
        }
    }

    /** Al empezar a ver a otro jugador, le enviamos su etapa de contagio. */
    static void startTracking(ServerPlayer viewer, ServerPlayer target) {
        PacketDistributor.sendToPlayer(viewer, new Contagio(target.getId(), stageOf(target)));
    }

    private Red() {}
}
