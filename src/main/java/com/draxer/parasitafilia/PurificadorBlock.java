package com.draxer.parasitafilia;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Purificador: limpia la biomasa en un radio de 10, impide que crezca ahí y quema a los parásitos cercanos. */
public final class PurificadorBlock extends Block {
    public static final int RADIUS = 10;
    private static final Map<ResourceKey<Level>, Set<BlockPos>> ACTIVE = new ConcurrentHashMap<>();

    public PurificadorBlock(Properties properties) { super(properties); }

    public static boolean isProtected(Level level, BlockPos pos) {
        if (GranPurificador.covers(level, pos)) return true;
        var set = ACTIVE.get(level.dimension());
        if (set == null || set.isEmpty()) return false;
        for (BlockPos p : set) if (p.distSqr(pos) <= RADIUS * RADIUS) return true;
        return false;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide()) {
            ACTIVE.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
            level.scheduleTick(pos, this, 20);
        }
    }

    @Override protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        var set = ACTIVE.get(level.dimension());
        if (set != null) set.remove(pos);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        ACTIVE.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
        int cleaned = 0;
        for (int i = 0; i < 400 && cleaned < 24; i++) {
            BlockPos p = pos.offset(random.nextInt(RADIUS * 2 + 1) - RADIUS, random.nextInt(RADIUS * 2 + 1) - RADIUS, random.nextInt(RADIUS * 2 + 1) - RADIUS);
            if (p.distSqr(pos) > RADIUS * RADIUS) continue;
            if (BiomasaBlock.isHiveBlock(level.getBlockState(p))) {
                level.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState());
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 3, 0.3, 0.1, 0.3, 0);
                cleaned++;
            }
        }
        for (var parasite : level.getEntitiesOfClass(Parasite.class, new AABB(pos).inflate(RADIUS)))
            if (!(parasite instanceof Reina) && !(parasite instanceof InfectedBoss)) parasite.hurtServer(level, level.damageSources().magic(), 2);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.02);
        level.scheduleTick(pos, this, 40);
    }
}
