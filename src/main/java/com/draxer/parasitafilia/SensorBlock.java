package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;

/** Sensor de infección: emite redstone (más fuerte cuanto más cerca) si hay parásitos a 16 bloques. */
public final class SensorBlock extends Block {
    public static final IntegerProperty POWER = BlockStateProperties.POWER;

    public SensorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWER, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(POWER); }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide()) level.scheduleTick(pos, this, 10);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        double best = Double.MAX_VALUE;
        for (var p : level.getEntitiesOfClass(Parasite.class, new AABB(pos).inflate(16))) best = Math.min(best, p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)));
        int power = best == Double.MAX_VALUE ? 0 : Math.max(1, 15 - (int) Math.sqrt(best));
        if (power != state.getValue(POWER)) level.setBlockAndUpdate(pos, state.setValue(POWER, power));
        level.scheduleTick(pos, this, 20);
    }

    @Override protected boolean isSignalSource(BlockState state) { return true; }
    @Override protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return state.getValue(POWER); }

    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWER) > 0 && random.nextInt(3) == 0)
            level.addParticle(new DustParticleOptions(0xC8203A, 1.0f), pos.getX() + random.nextDouble(), pos.getY() + 1.05, pos.getZ() + random.nextDouble(), 0, 0, 0);
    }
}
