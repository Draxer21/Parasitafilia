package com.draxer.parasitafilia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Hordas migratorias: grupos de parásitos que viajan de una colmena a otra (una zona por ciclo).
 * Si llegan, empujan la colmena destino hacia la fusión. Cerca de un jugador se materializan:
 * si las aniquilas, la migración fracasa.
 */
public final class Hordas extends SavedData {
    static final class Horda {
        long x, z, targetKey; int size, phase; final List<UUID> members = new ArrayList<>();
        static final Codec<Horda> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("x").forGetter(h -> h.x), Codec.LONG.fieldOf("z").forGetter(h -> h.z),
            Codec.LONG.fieldOf("t").forGetter(h -> h.targetKey), Codec.INT.fieldOf("s").forGetter(h -> h.size),
            Codec.INT.fieldOf("p").forGetter(h -> h.phase), UUIDUtil.CODEC.listOf().fieldOf("m").forGetter(h -> h.members)
        ).apply(i, (x, z, t, s, p, m) -> { Horda h = new Horda(); h.x = x; h.z = z; h.targetKey = t; h.size = s; h.phase = p; h.members.addAll(m); return h; }));
    }

    public static final Codec<Hordas> CODEC = Horda.CODEC.listOf().xmap(l -> { Hordas h = new Hordas(); h.list.addAll(l); return h; }, h -> h.list);
    public static final SavedDataType<Hordas> TYPE = new SavedDataType<>(Parasitafilia.id("hordas"), Hordas::new, CODEC, null);
    final List<Horda> list = new ArrayList<>();

    public static Hordas get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }

    /** Posiciones de las hordas (para el mapa). */
    public List<long[]> positions() {
        List<long[]> out = new ArrayList<>();
        for (Horda h : list) out.add(new long[]{h.x, h.z});
        return out;
    }

    static void tick(ServerLevel level, long ticks) {
        if (!Evolution.zonesEnabled()) return;
        var data = get(level);
        var zones = Zones.get(level);
        // Nuevas hordas desde colmenas de fase 2+ (cada ~5 min, como mucho 4 a la vez)
        if (ticks % 6000 == 0 && data.list.size() < 4) {
            var summary = zones.summary();
            for (long[] g : summary) {
                if (Zones.phaseFor(g[1]) < 2 || level.getRandom().nextInt(3) != 0) continue;
                long target = 0; int best = Integer.MAX_VALUE;
                for (long[] other : summary) {
                    if (other[0] == g[0]) continue;
                    int d = Math.abs(Zones.kx(other[0]) - Zones.kx(g[0])) + Math.abs(Zones.kz(other[0]) - Zones.kz(g[0]));
                    if (d > 1 && d < best && d <= 12) { best = d; target = other[0]; }
                }
                if (best == Integer.MAX_VALUE) continue;
                Horda h = new Horda();
                BlockPos from = Zones.center(g[0]);
                h.x = from.getX(); h.z = from.getZ(); h.targetKey = target;
                h.phase = Zones.phaseFor(g[1]); h.size = 4 + h.phase * 2;
                data.list.add(h);
                data.setDirty();
                break;
            }
        }
        // Avance, materialización y llegada
        for (var it = data.list.iterator(); it.hasNext(); ) {
            Horda h = it.next();
            BlockPos target = Zones.center(h.targetKey);
            if (!h.members.isEmpty()) {
                // Materializada: la posición es el centro de los miembros vivos
                h.members.removeIf(id -> !(level.getEntity(id) instanceof Parasite p) || !p.isAlive());
                if (h.members.isEmpty()) {
                    it.remove();
                    data.setDirty();
                    for (var p : level.players()) if (p.distanceToSqr(h.x, p.getY(), h.z) < 200 * 200)
                        p.sendSystemMessage(Component.translatable("parasitafilia.horde.destroyed").withStyle(ChatFormatting.GOLD));
                    Diario.log(level.getServer(), "parasitafilia.diary.horde_destroyed");
                    continue;
                }
                double cx = 0, cz = 0;
                for (UUID id : h.members) {
                    var m = (Parasite) level.getEntity(id);
                    cx += m.getX(); cz += m.getZ();
                    if (m.getTarget() == null) m.getNavigation().moveTo(target.getX(), m.getY(), target.getZ(), 1.0);
                }
                h.x = (long) (cx / h.members.size()); h.z = (long) (cz / h.members.size());
            } else {
                long dx = target.getX() - h.x, dz = target.getZ() - h.z;
                double len = Math.sqrt(dx * dx + dz * dz);
                double step = Zones.regionBlocks() * 0.5;
                if (len <= step) {
                    zones.add(level, target, Evolution.THRESHOLDS[Math.max(1, h.phase)] / 4);
                    it.remove();
                    data.setDirty();
                    Diario.log(level.getServer(), "parasitafilia.diary.horde_arrived", target.getX(), target.getZ());
                    continue;
                }
                h.x += (long) (dx / len * step); h.z += (long) (dz / len * step);
                var near = level.getNearestPlayer(h.x, 64, h.z, 96, false);
                if (near != null && level.isLoaded(new BlockPos((int) h.x, 64, (int) h.z))) materialize(level, h, near);
            }
            data.setDirty();
        }
    }

    private static void materialize(ServerLevel level, Horda h, net.minecraft.world.entity.player.Player near) {
        BlockPos center = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos((int) h.x, 64, (int) h.z));
        for (int i = 0; i < h.size; i++) {
            BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.offset(level.getRandom().nextInt(9) - 4, 0, level.getRandom().nextInt(9) - 4));
            var mob = HiveEvents.waveType(level, h.phase).spawn(level, p, EntitySpawnReason.EVENT);
            if (mob != null) { mob.setPersistenceRequired(); h.members.add(mob.getUUID()); }
        }
        near.sendSystemMessage(Component.translatable("parasitafilia.horde.near", center.getX(), center.getZ()).withStyle(ChatFormatting.RED));
    }
}
