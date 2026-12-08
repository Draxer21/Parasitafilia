package com.draxer.parasitafilia;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Gran Purificador: limpia y protege un cuadrado de 256×256 bloques centrado en él, a toda altura.
 * Recorre los 256 chunks del área uno a uno (solo los que están cargados): devuelve cada bloque de la colmena
 * a lo que debería haber ahí (pasto en la superficie, tierra justo debajo, piedra o pizarra profunda más abajo,
 * piedra del End o netherrack en esas dimensiones). Dentro del área la biomasa no crece, los focos no avanzan
 * y las cicatrices no se reinfectan; en cada pasada mata los focos del área y daña a los parásitos.
 * Clic derecho muestra el avance.
 */
public final class GranPurificador extends Block {
    public static final int HALF = 128;
    private static final int CHUNKS = (HALF * 2) / 16;           // 16 × 16 chunks
    private static final int PER_TICK_BLOCKS = 700;
    private static final Map<ResourceKey<Level>, Set<BlockPos>> ACTIVE = new ConcurrentHashMap<>();
    /** Por purificador: {chunk actual, bloques limpiados en la pasada, pasadas completas}. */
    private static final Map<BlockPos, int[]> PROGRESS = new ConcurrentHashMap<>();

    public GranPurificador(Properties p) { super(p); }

    public static boolean covers(Level level, BlockPos pos) {
        var set = ACTIVE.get(level.dimension());
        if (set == null || set.isEmpty()) return false;
        for (BlockPos c : set) if (Math.abs(c.getX() - pos.getX()) <= HALF && Math.abs(c.getZ() - pos.getZ()) <= HALF) return true;
        return false;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel server) {
            ACTIVE.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
            server.scheduleTick(pos, this, 5);
            Focos.get(server).killNear(server, pos, HALF + 64);
            server.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2f, 0.8f);
        }
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        var set = ACTIVE.get(level.dimension());
        if (set != null) set.remove(pos);
        PROGRESS.remove(pos);
        level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2f, 0.8f);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        int[] pr = PROGRESS.getOrDefault(pos, new int[3]);
        player.sendOverlayMessage(Component.translatable("parasitafilia.gran_purificador.progress",
            pr[0] * 100 / (CHUNKS * CHUNKS), pr[1], pr[2]).withStyle(ChatFormatting.AQUA));
        return InteractionResult.SUCCESS;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        ACTIVE.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
        int[] pr = PROGRESS.computeIfAbsent(pos.immutable(), k -> new int[3]);
        int budget = PER_TICK_BLOCKS;
        // Hasta 4 chunks por tick si están vacíos de colmena; se queda en uno si hay mucho que limpiar
        for (int step = 0; step < 4 && budget > 0; step++) {
            int idx = pr[0];
            int cx = (pos.getX() >> 4) - CHUNKS / 2 + idx % CHUNKS, cz = (pos.getZ() >> 4) - CHUNKS / 2 + idx / CHUNKS;
            int done = level.hasChunk(cx, cz) ? cleanChunk(level, cx, cz, budget) : 0;
            budget -= done;
            pr[1] += done;
            if (budget <= 0) break;                       // queda trabajo en este chunk
            pr[0]++;
            if (pr[0] >= CHUNKS * CHUNKS) {               // pasada completa
                pr[0] = 0;
                pr[2]++;
                pr[1] = 0;
                Focos.get(level).killNear(level, pos, HALF + 64);
                level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 2f, 1.2f);
            }
        }
        if (level.getGameTime() % 40 < 5) {
            var area = new AABB(pos.getX() - HALF, level.getMinY(), pos.getZ() - HALF, pos.getX() + HALF + 1, level.getMaxY(), pos.getZ() + HALF + 1);
            for (var parasite : level.getEntitiesOfClass(Parasite.class, area))
                if (!(parasite instanceof Reina) && !(parasite instanceof InfectedBoss) && !(parasite instanceof JefeBase))
                    parasite.hurtServer(level, level.damageSources().magic(), 2);
            level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 6, 0.3, 0.6, 0.3, 0.05);
        }
        level.scheduleTick(pos, this, 5);
    }

    /** Limpia la colmena de un chunk; devuelve cuántos bloques cambió (como mucho {@code budget}). */
    private static int cleanChunk(ServerLevel level, int cx, int cz, int budget) {
        var chunk = level.getChunk(cx, cz);
        var sections = chunk.getSections();
        int done = 0;
        for (int s = 0; s < sections.length && done < budget; s++) {
            var section = sections[s];
            if (section == null || section.hasOnlyAir() || !section.maybeHas(BiomasaBlock::isHiveBlock)) continue;
            int baseY = level.getSectionYFromSectionIndex(s) << 4;
            for (int y = 0; y < 16 && done < budget; y++)
                for (int z = 0; z < 16 && done < budget; z++)
                    for (int x = 0; x < 16 && done < budget; x++) {
                        if (!BiomasaBlock.isHiveBlock(section.getBlockState(x, y, z))) continue;
                        BlockPos p = new BlockPos((cx << 4) + x, baseY + y, (cz << 4) + z);
                        level.setBlock(p, restored(level, p), 2);
                        if (level.getRandom().nextInt(12) == 0)
                            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 2, 0.3, 0.1, 0.3, 0);
                        done++;
                    }
        }
        return done;
    }

    /** Qué bloque devolver en lugar de la colmena. */
    static BlockState restored(ServerLevel level, BlockPos p) {
        if (level.dimension().equals(Level.END)) return Blocks.END_STONE.defaultBlockState();
        if (level.dimension().equals(Level.NETHER)) return Blocks.NETHERRACK.defaultBlockState();
        int surface = level.getHeight(Heightmap.Types.OCEAN_FLOOR, p.getX(), p.getZ());
        if (p.getY() >= surface - 1) return level.canSeeSky(p.above()) ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState();
        if (p.getY() >= surface - 4) return Blocks.DIRT.defaultBlockState();
        return p.getY() < 0 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }
}
