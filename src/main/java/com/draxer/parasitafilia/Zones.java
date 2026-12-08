package com.draxer.parasitafilia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Evolución por zonas (una instancia por dimensión).
 * El mundo se divide en regiones (por defecto 16×16 chunks = 256×256 bloques), cada una con sus puntos y su fase.
 * Regiones unidas forman una colmena (unión de conjuntos): comparten puntos y fase.
 * Cada ciclo:
 *  1. Una colmena de mayor fase presiona a sus regiones vecinas de menor fase sumándoles puntos
 *     hasta llevarlas a su nivel; al igualarlo, las absorbe y la fase pasa a ser común en toda la colmena.
 *  2. Colmenas vecinas de la misma fase se fusionan.
 *  3. Desde la fase 2, cada colmena busca la colmena infectada más cercana de nivel parecido y tiende
 *     un "puente" de infección hacia ella para unirse y crecer.
 */
public final class Zones extends SavedData {
    private record Entry(long key, long points, long parent, boolean frozen) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("k").forGetter(Entry::key),
            Codec.LONG.fieldOf("p").forGetter(Entry::points),
            Codec.LONG.fieldOf("r").forGetter(Entry::parent),
            Codec.BOOL.optionalFieldOf("f", false).forGetter(Entry::frozen)
        ).apply(i, Entry::new));
    }

    public static final Codec<Zones> CODEC = Entry.CODEC.listOf().xmap(Zones::fromEntries, Zones::toEntries);
    public static final SavedDataType<Zones> TYPE = new SavedDataType<>(Parasitafilia.id("zonas"), Zones::new, CODEC, null);

    /** Puntos de cada colmena (solo en su raíz) y de cada región aún suelta. */
    private final Map<Long, Long> points = new HashMap<>();
    /** Padre en la unión de conjuntos (ausente = es su propia raíz). */
    private final Map<Long, Long> parent = new HashMap<>();
    /** Colmenas congeladas por un administrador. */
    private final Set<Long> frozen = new HashSet<>();
    /** Tamaño de cada colmena (solo raíces; se reconstruye al cargar). */
    private final Map<Long, Integer> sizes = new HashMap<>();
    private boolean sizesDirty = true;

    public Zones() {}

    private static Zones fromEntries(List<Entry> entries) {
        Zones z = new Zones();
        for (Entry e : entries) {
            z.points.put(e.key(), e.points());
            if (e.parent() != e.key()) z.parent.put(e.key(), e.parent());
            if (e.frozen()) z.frozen.add(e.key());
        }
        return z;
    }

    private List<Entry> toEntries() {
        List<Entry> out = new ArrayList<>();
        for (var e : points.entrySet())
            out.add(new Entry(e.getKey(), e.getValue(), parent.getOrDefault(e.getKey(), e.getKey()), frozen.contains(e.getKey())));
        return out;
    }

    public static Zones get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }

    // ---- Geometría ----
    public static int regionBlocks() { return Config.get(Config.ZONE_CHUNKS, 16) * 16; }
    public static int rx(BlockPos pos) { return Math.floorDiv(pos.getX(), regionBlocks()); }
    public static int rz(BlockPos pos) { return Math.floorDiv(pos.getZ(), regionBlocks()); }
    public static long key(int rx, int rz) { return ((long) rx << 32) | (rz & 0xffffffffL); }
    public static long key(BlockPos pos) { return key(rx(pos), rz(pos)); }
    public static int kx(long key) { return (int) (key >> 32); }
    public static int kz(long key) { return (int) key; }
    /** Centro de la región, en bloques. */
    public static BlockPos center(long key) {
        int s = regionBlocks();
        return new BlockPos(kx(key) * s + s / 2, 64, kz(key) * s + s / 2);
    }

    // ---- Unión de conjuntos ----
    public long root(long k) {
        long r = k;
        while (parent.containsKey(r)) r = parent.get(r);
        long c = k;
        while (parent.containsKey(c) && parent.get(c) != r) { long n = parent.get(c); parent.put(c, r); c = n; }
        return r;
    }

    private void union(long a, long b) {
        long ra = root(a), rb = root(b);
        if (ra == rb) return;
        long merged = Math.max(points.getOrDefault(ra, 0L), points.getOrDefault(rb, 0L));
        // La raíz de la colmena más grande se conserva
        int sa = size(ra), sb = size(rb);
        if (sb > sa) { long t = ra; ra = rb; rb = t; }
        parent.put(rb, ra);
        sizes.put(ra, sa + sb);
        sizes.remove(rb);
        points.put(ra, merged);
        points.putIfAbsent(rb, 0L);
        if (frozen.remove(rb)) frozen.add(ra);
        setDirty();
    }

    public int size(long root) {
        if (sizesDirty) {
            sizes.clear();
            for (long k : points.keySet()) sizes.merge(root(k), 1, Integer::sum);
            sizesDirty = false;
        }
        return sizes.getOrDefault(root, points.containsKey(root) ? 1 : 0);
    }

    public long pointsOf(long root) { return points.getOrDefault(root, 0L); }
    public static int phaseFor(long pts) {
        int p = 0;
        while (p < Evolution.MAX_PHASE && pts >= Evolution.THRESHOLDS[p + 1]) p++;
        return p;
    }
    public int phaseAt(BlockPos pos) { return phaseFor(pointsOf(root(key(pos)))); }
    public boolean isFrozen(BlockPos pos) { return frozen.contains(root(key(pos))); }
    public void setFrozen(BlockPos pos, boolean value) {
        long r = root(key(pos));
        if (points.putIfAbsent(r, 0L) == null) sizesDirty = true;
        if (value) frozen.add(r); else frozen.remove(r);
        setDirty();
    }

    // ---- Puntos ----
    public void add(ServerLevel level, BlockPos pos, long amount) {
        if (!points.containsKey(key(pos))) sizesDirty = true;
        long r = root(key(pos));
        if (frozen.contains(r)) return;
        if (amount > 0) amount = Regulador.dormant(level) ? 0 : Math.round(amount * Config.get(Config.EVOLUTION_SPEED, 1.0) * Regulador.evolution(level) * (Clima.bloodMoon(level) ? 2 : 1));
        setPoints(level, r, pointsOf(r) + amount);
    }

    public void setPhase(ServerLevel level, BlockPos pos, int phase) {
        if (!points.containsKey(key(pos))) sizesDirty = true;
        long r = root(key(pos));
        int p = Math.max(0, Math.min(Evolution.MAX_PHASE, phase));
        points.put(r, (long) Evolution.THRESHOLDS[p]);
        setDirty();
        announce(level, r, p, true);
    }

    private void setPoints(ServerLevel level, long root, long value) {
        int before = phaseFor(pointsOf(root));
        long floor = Evolution.THRESHOLDS[before];
        long next = Math.max(floor, value);
        points.put(root, next);
        setDirty();
        int after = phaseFor(next);
        if (after != before) announce(level, root, after, after > before);
    }

    /** Jugadores cuya posición pertenece a la colmena. */
    public List<ServerPlayer> playersIn(ServerLevel level, long root) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players()) if (root(key(p.blockPosition())) == root) out.add(p);
        return out;
    }

    private void announce(ServerLevel level, long root, int phase, boolean event) {
        Component msg = Component.translatable("parasitafilia.phase.reached_zone", phase,
            Component.translatable("parasitafilia.phase." + phase), size(root)).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
        var players = playersIn(level, root);
        for (var player : players) {
            player.sendSystemMessage(msg);
            level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.5f, 0.6f + phase * 0.1f);
        }
        if (event) HiveEvents.phaseEvent(level, players, phase);
        if (event && phase >= 2) {
            var c = center(root);
            Diario.log(level.getServer(), "parasitafilia.diary.phase", phase, c.getX(), c.getZ());
        }
        if (phase >= 5) for (var p : players) Logros.award(p, "apocalipsis");
        Evolution.get(level).noteMaxPhase(phase);
    }

    // ---- Propagación entre zonas ----
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** Un ciclo de presión, fusión y búsqueda (cada ~30 s). */
    public void spread(ServerLevel level) {
        if (points.isEmpty()) return;
        int cleanBudget = 1;
        double mult = Config.get(Config.ZONE_SPREAD, 1.0);
        // Agrupar regiones por colmena
        Map<Long, List<Long>> groups = new HashMap<>();
        for (long k : new ArrayList<>(points.keySet())) groups.computeIfAbsent(root(k), x -> new ArrayList<>()).add(k);
        List<Long> roots = new ArrayList<>(groups.keySet());
        roots.sort((a, b) -> Integer.compare(phaseFor(pointsOf(b)), phaseFor(pointsOf(a))));
        for (long r : roots) {
            r = root(r);
            int p = phaseFor(pointsOf(r));
            if (p < 1 || frozen.contains(r)) continue;
            for (long member : groups.getOrDefault(r, List.of())) {
                for (int[] d : DIRS) {
                    long n = key(kx(member) + d[0], kz(member) + d[1]);
                    long rn = root(n);
                    if (rn == r) continue;
                    long np = pointsOf(rn);
                    int q = phaseFor(np);
                    if (q == p && np > 0) { union(r, rn); r = root(r); continue; }
                    if (q > p || frozen.contains(rn)) continue;
                    // Las regiones sanas solo las invade una colmena en fase 5, muy lentamente
                    boolean clean = np <= 0;
                    if (clean && (p < 5 || cleanBudget <= 0)) continue;
                    if (clean) { cleanBudget--; if (!points.containsKey(n)) sizesDirty = true; }
                    // Empuje proporcional al umbral de la fase (llega en ~25 ciclos; las sanas, en ~125)
                    long push = clean ? Math.max(1L, (long) (Evolution.THRESHOLDS[1] * 0.05 * mult))
                        : Math.max(5L * p, (long) (Evolution.THRESHOLDS[p] * 0.04 * mult));
                    points.put(rn, Math.max(np, Math.min(Evolution.THRESHOLDS[p], np + push)));
                    setDirty();
                    if (points.get(rn) >= Evolution.THRESHOLDS[p]) {
                        union(r, rn);
                        r = root(r);
                        for (var pl : playersIn(level, r))
                            pl.sendSystemMessage(Component.translatable("parasitafilia.zone.absorbed", size(r)).withStyle(ChatFormatting.DARK_PURPLE));
                    }
                }
            }
            if (p >= 2) seek(level, r, groups.getOrDefault(r, List.of()), mult);
        }
    }

    /** Busca la colmena infectada más cercana de nivel parecido y empuja infección hacia ella. */
    private void seek(ServerLevel level, long r, List<Long> members, double mult) {
        int p = phaseFor(pointsOf(r));
        long bestFrom = 0, bestTo = 0;
        int bestDist = Integer.MAX_VALUE;
        for (long other : points.keySet()) {
            long ro = root(other);
            if (ro == r || pointsOf(ro) <= 0 || Math.abs(phaseFor(pointsOf(ro)) - p) > 1) continue;
            for (long m : members) {
                int dist = Math.abs(kx(m) - kx(other)) + Math.abs(kz(m) - kz(other));
                if (dist > 1 && dist <= 8 && dist < bestDist) { bestDist = dist; bestFrom = m; bestTo = other; }
            }
        }
        if (bestDist == Integer.MAX_VALUE) return;
        int sx = Integer.signum(kx(bestTo) - kx(bestFrom)), sz = Integer.signum(kz(bestTo) - kz(bestFrom));
        long step = Math.abs(kx(bestTo) - kx(bestFrom)) >= Math.abs(kz(bestTo) - kz(bestFrom))
            ? key(kx(bestFrom) + sx, kz(bestFrom)) : key(kx(bestFrom), kz(bestFrom) + sz);
        long rs = root(step);
        if (rs == r || frozen.contains(rs)) return;
        long sp = pointsOf(rs);
        // Nunca empuja hacia abajo a una colmena de fase igual o mayor
        if (phaseFor(sp) >= p) { if (phaseFor(sp) == p) union(r, rs); return; }
        long push = Math.max(10L * p, (long) (Evolution.THRESHOLDS[p] * 0.03 * mult));
        if (!points.containsKey(rs)) sizesDirty = true;
        points.put(rs, Math.max(sp, Math.min(Evolution.THRESHOLDS[p], sp + push)));
        setDirty();
        if (points.get(rs) >= Evolution.THRESHOLDS[p]) union(r, rs);
    }

    /** Colmenas de esta dimensión ordenadas por fase (para el comando). */
    public List<long[]> summary() {
        Map<Long, Integer> sizes = new HashMap<>();
        for (long k : points.keySet()) sizes.merge(root(k), 1, Integer::sum);
        List<long[]> out = new ArrayList<>();
        sizes.forEach((r, n) -> { if (pointsOf(r) > 0) out.add(new long[]{r, pointsOf(r), n}); });
        out.sort((a, b) -> Long.compare(b[1], a[1]));
        return out;
    }

    /** Fase de las regiones vecinas (para el mapa de infección). */
    public int phaseOfRegion(int rx, int rz) { return phaseFor(pointsOf(root(key(rx, rz)))); }
    public boolean sameHive(int ax, int az, int bx, int bz) { return root(key(ax, az)) == root(key(bx, bz)); }

    /** Vacuna atmosférica: disuelve la colmena de esa posición; cada región queda suelta y en fase 0. */
    public void cleanse(ServerLevel level, BlockPos pos) {
        long r = root(key(pos));
        for (long k : new java.util.ArrayList<>(points.keySet())) if (root(k) == r) { points.put(k, 0L); parent.remove(k); }
        frozen.remove(r);
        sizesDirty = true;
        setDirty();
    }

    /** Reinicia todas las zonas (al destruir el Corazón de la colmena). */
    public void resetAll() { points.clear(); parent.clear(); frozen.clear(); sizes.clear(); sizesDirty = true; setDirty(); }
}
