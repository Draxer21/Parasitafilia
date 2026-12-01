package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Biomasa parasitaria. Desde la fase 2 se extiende sobre tierra, hierba y arena;
 * ralentiza a los no-parásitos y cura a los parásitos. En fase 3+ puede incubar Rastreros.
 */
public final class BiomasaBlock extends Block {
    public BiomasaBlock(Properties properties) { super(properties); }

    public static boolean canConvert(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(Blocks.FARMLAND);
    }

    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int phase = Evolution.phase(level);
        if (phase < 2 || !Config.get(Config.BIOMASS, true) || Config.dimensionBlocked(level)) return;
        if (random.nextDouble() > Config.get(Config.BIOMASS_SPEED, 1.0)) return;
        if (PurificadorBlock.isProtected(level, pos)) return;
        // Cultivos cercanos se pudren
        BlockPos crop = pos.offset(random.nextInt(5) - 2, 1, random.nextInt(5) - 2);
        if (level.getBlockState(crop).is(BlockTags.CROPS) && random.nextInt(3) == 0)
            level.setBlockAndUpdate(crop, Blocks.DEAD_BUSH.defaultBlockState());
        int tries = phase >= 5 ? 3 : phase >= 4 ? 2 : 1;
        for (int i = 0; i < tries; i++) {
            if (random.nextInt(phase >= 4 ? 2 : 4) != 0) continue;
            BlockPos target = pos.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
            BlockState other = level.getBlockState(target);
            if (canConvert(other) && !level.getBlockState(target.above()).isSolidRender()) {
                level.setBlockAndUpdate(target, state);
                if (level.getBlockState(target.above()).canBeReplaced() && !level.getBlockState(target.above()).isAir())
                    level.removeBlock(target.above(), false);
            }
        }
        if (phase >= 3 && random.nextInt(40) == 0 && level.getBlockState(pos.above()).isAir()
            && level.getEntitiesOfClass(Parasite.class, new AABB(pos).inflate(16)).size() < 4) {
            ParasiteEntities.RASTRERO.get().spawn(level, pos.above(), EntitySpawnReason.SPAWNER);
        }
    }

    @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && entity instanceof LivingEntity living && level.getGameTime() % 20 == 0) {
            if (living instanceof Parasite) {
                living.heal(1);
            } else if (!(living instanceof net.minecraft.world.entity.player.Player p && (QuitinaArmor.fullSet(p) || Research.tier(p) >= 3))) {
                living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
                if (level.getRandom().nextInt(12) == 0) Parasitafilia.infect(living, null, 200, 0);
            }
        }
        super.stepOn(level, pos, state, entity);
    }

    /** Coloca biomasa alrededor de una posición (al morir un parásito o un asimilado). */
    public static void seed(ServerLevel level, BlockPos center, int count) {
        if (!Config.get(Config.BIOMASS, true) || Config.dimensionBlocked(level) || PurificadorBlock.isProtected(level, center)) return;
        var random = level.getRandom();
        for (int i = 0; i < count; i++) {
            BlockPos p = center.offset(random.nextInt(5) - 2, -1 - random.nextInt(2), random.nextInt(5) - 2);
            if (canConvert(level.getBlockState(p)) && level.getBlockState(p.relative(Direction.UP)).isAir())
                level.setBlockAndUpdate(p, Parasitafilia.BIOMASA.get().defaultBlockState());
        }
    }
}
