package com.draxer.parasitafilia;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Cicatrices: bloques de biomasa que la carne reformante devoró y dejó como tierra.
 * Mientras quede biomasa tocándolos, la colmena los vuelve a infectar muy rápido, en cadena
 * (cada cicatriz recuperada contagia a las de al lado) y desborda un poco sobre el terreno vecino.
 * Una cicatriz sin biomasa cerca espera un día de juego antes de olvidarse.
 */
public final class Cicatrices extends SavedData {
    public static final long LIFETIME = 24000;
    public static final int PER_TICK = 48;
    private final Map<Long, Long> scars = new LinkedHashMap<>();

    public static final Codec<Cicatrices> CODEC = Codec.LONG.listOf().xmap(l -> {
        var c = new Cicatrices();
        for (int i = 0; i + 1 < l.size(); i += 2) c.scars.put(l.get(i), l.get(i + 1));
        return c;
    }, c -> {
        List<Long> l = new ArrayList<>();
        c.scars.forEach((k, v) -> { l.add(k); l.add(v); });
        return l;
    });
    public static final SavedDataType<Cicatrices> TYPE = new SavedDataType<>(Parasitafilia.id("cicatrices"), Cicatrices::new, CODEC, null);

    public static Cicatrices get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }
    public int size() { return scars.size(); }

    public static void mark(ServerLevel level, BlockPos pos) {
        var data = get(level);
        data.scars.put(pos.asLong(), level.getGameTime() + LIFETIME);
        data.setDirty();
    }

    /** Cada 5 ticks: recupera las cicatrices que tocan biomasa. Devuelve cuántas volvieron. */
    public static int tick(ServerLevel level) {
        var data = get(level);
        if (data.scars.isEmpty()) return 0;
        long now = level.getGameTime();
        int done = 0, checked = 0;
        List<Long> back = new ArrayList<>();
        Map<Long, Long> requeue = new LinkedHashMap<>();
        List<BlockPos> grow = new ArrayList<>();
        var it = data.scars.entrySet().iterator();
        while (it.hasNext() && checked < PER_TICK) {
            var e = it.next();
            BlockPos p = BlockPos.of(e.getKey());
            if (!level.isLoaded(p)) continue;
            checked++;
            var st = level.getBlockState(p);
            if (!st.is(Blocks.DIRT) && !st.is(Blocks.COARSE_DIRT)) { it.remove(); continue; }   // alguien lo cambió
            if (PurificadorBlock.isProtected(level, p)) { it.remove(); continue; }                // un purificador la sanó
            if (!touchesHive(level, p)) {
                it.remove();
                if (now <= e.getValue()) requeue.put(e.getKey(), e.getValue());   // al final de la cola
                continue;
            }
            grow.add(p);   // se aplica al final: así avanza como una ola, una capa cada 5 ticks
            level.sendParticles(ParticleTypes.SQUID_INK, p.getX() + 0.5, p.getY() + 1.05, p.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.01);
            if (level.getRandom().nextInt(4) == 0) level.playSound(null, p, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.8f, 0.6f);
            // Desborde: la carne recuperada sigue avanzando un bloque sobre el terreno de al lado
            Direction d = Direction.getRandom(level.getRandom());
            BlockPos q = p.relative(d);
            if (BiomasaBlock.canConvert(level.getBlockState(q)) && !PurificadorBlock.isProtected(level, q)) back.add(q.asLong());
            it.remove();
            done++;
        }
        data.scars.putAll(requeue);
        for (BlockPos g : grow) level.setBlock(g, Parasitafilia.BIOMASA.get().defaultBlockState(), 3);
        for (long q : back) {
            BlockPos b = BlockPos.of(q);
            if (BiomasaBlock.canConvert(level.getBlockState(b))) level.setBlock(b, Parasitafilia.BIOMASA.get().defaultBlockState(), 3);
        }
        if (done > 0 || checked > 0) data.setDirty();
        return done;
    }

    private static boolean touchesHive(ServerLevel level, BlockPos p) {
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1)))
            if (!q.equals(p) && BiomasaBlock.isHiveBlock(level.getBlockState(q))) return true;
        return false;
    }
}
