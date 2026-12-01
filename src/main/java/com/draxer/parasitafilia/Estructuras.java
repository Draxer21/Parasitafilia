package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Estructuras del mundo: colmena subterránea, laboratorio abandonado y puesto de cuarentena. */
public final class Estructuras {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Parasitafilia.MODID);

    static {
        FEATURES.register("colmena", Colmena::new);
        FEATURES.register("laboratorio_abandonado", Laboratorio::new);
        FEATURES.register("puesto_cuarentena", Puesto::new);
    }

    static void register(IEventBus bus) { FEATURES.register(bus); }

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, Parasitafilia.id("chests/" + name));
    }

    private static void chest(WorldGenLevel level, RandomSource random, BlockPos pos, String table, Direction facing) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), 2);
        RandomizableContainer.setBlockEntityLootTable(level, random, pos, loot(table));
    }

    private static boolean enabled() { return Config.get(Config.STRUCTURES, true); }

    /** Colmena subterránea: cueva esférica de carne con un nodo y un cofre con botín. */
    static final class Colmena extends Feature<NoneFeatureConfiguration> {
        Colmena() { super(NoneFeatureConfiguration.CODEC); }

        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            if (!enabled()) return false;
            WorldGenLevel level = ctx.level();
            RandomSource random = ctx.random();
            BlockPos center = ctx.origin();
            int r = 5 + random.nextInt(3);
            if (!level.getBlockState(center).isSolid()) return false;
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-r - 1, -r - 1, -r - 1), center.offset(r + 1, r + 1, r + 1))) {
                double d = Math.sqrt(p.distSqr(center)) + random.nextDouble() * 0.8;
                BlockState current = level.getBlockState(p);
                if (current.is(Blocks.BEDROCK)) continue;
                if (d < r - 0.5) level.setBlock(p, Blocks.CAVE_AIR.defaultBlockState(), 2);
                else if (d < r + 1 && !current.isAir() && current.getFluidState().isEmpty())
                    level.setBlock(p, BiomasaBlock.decoration(random, 4), 2);
            }
            BlockPos floor = center.below(r - 1);
            chest(level, random, floor.east(2), "colmena", Direction.WEST);
            var nodo = ParasiteEntities.NODO.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (nodo != null) {
                nodo.snapTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, random.nextFloat() * 360, 0);
                nodo.setPersistenceRequired();
                level.addFreshEntityWithPassengers(nodo);
            }
            return true;
        }
    }

    /** Laboratorio abandonado: sala de ladrillo con un laboratorio, un cofre de investigación y telarañas. */
    static final class Laboratorio extends Feature<NoneFeatureConfiguration> {
        Laboratorio() { super(NoneFeatureConfiguration.CODEC); }

        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            if (!enabled()) return false;
            WorldGenLevel level = ctx.level();
            RandomSource random = ctx.random();
            BlockPos base = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, ctx.origin());
            if (!level.getBlockState(base.below()).isSolid()) return false;
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 0; y <= 4; y++) {
                BlockPos p = base.offset(x, y, z);
                boolean edge = Math.abs(x) == 3 || Math.abs(z) == 3;
                BlockState state;
                if (y == 0) state = random.nextInt(6) == 0 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState();
                else if (y == 4) state = random.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.STONE_BRICK_SLAB.defaultBlockState();
                else if (edge) state = (y == 2 && (x == 0 || z == 0)) ? Blocks.GLASS_PANE.defaultBlockState()
                    : random.nextInt(4) == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
                else state = Blocks.AIR.defaultBlockState();
                level.setBlock(p, state, 2);
            }
            for (int y = 0; y < 3; y++) level.setBlock(base.offset(0, 1 + y, -3), y < 2 ? Blocks.AIR.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(base.offset(1, 1, 2), Parasitafilia.LABORATORIO.get().defaultBlockState(), 2);
            chest(level, random, base.offset(-2, 1, 2), "laboratorio", Direction.SOUTH);
            level.setBlock(base.offset(2, 1, -1), Blocks.BREWING_STAND.defaultBlockState(), 2);
            for (int i = 0; i < 4; i++) level.setBlock(base.offset(random.nextInt(5) - 2, 3, random.nextInt(5) - 2), Blocks.COBWEB.defaultBlockState(), 2);
            for (int i = 0; i < 5; i++) {
                BlockPos p = base.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
                level.setBlock(p, BiomasaBlock.decoration(random, 2), 2);
            }
            return true;
        }
    }

    /** Puesto de cuarentena: cerca de barricada, fogata, barriles y un cofre de suministros. */
    static final class Puesto extends Feature<NoneFeatureConfiguration> {
        Puesto() { super(NoneFeatureConfiguration.CODEC); }

        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            if (!enabled()) return false;
            WorldGenLevel level = ctx.level();
            RandomSource random = ctx.random();
            BlockPos center = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, ctx.origin());
            if (!level.getBlockState(center.below()).isSolid() || !level.getBlockState(center.below()).getFluidState().isEmpty()) return false;
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                boolean edge = Math.abs(x) == 4 || Math.abs(z) == 4;
                BlockPos ground = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, center.offset(x, 0, z));
                if (edge && !(x == 0 && z == -4)) {
                    level.setBlock(ground, random.nextInt(5) == 0 ? Blocks.COBBLESTONE_WALL.defaultBlockState() : Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
                    if (random.nextInt(3) == 0) level.setBlock(ground.above(), Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
                }
            }
            level.setBlock(center, Blocks.CAMPFIRE.defaultBlockState(), 2);
            chest(level, random, center.offset(2, 0, 2), "puesto", Direction.NORTH);
            level.setBlock(center.offset(-2, 0, 2), Blocks.BARREL.defaultBlockState(), 2);
            level.setBlock(center.offset(-2, 0, -2), Blocks.HAY_BLOCK.defaultBlockState(), 2);
            level.setBlock(center.offset(2, 0, -2), Parasitafilia.SENSOR.get().defaultBlockState(), 2);
            level.setBlock(center.offset(3, 0, 0), Blocks.RED_BANNER.defaultBlockState(), 2);
            return true;
        }
    }

    private Estructuras() {}
}
