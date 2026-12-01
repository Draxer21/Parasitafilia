package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Defensas fijas contra la colmena. */
public final class Defensas {
    /** Torreta lanzallamas: dispara fuego al parásito más cercano (10 bloques). Se carga con polvo de blaze. */
    public static final class Torreta extends Block {
        public static final IntegerProperty FUEL = IntegerProperty.create("combustible", 0, 15);

        public Torreta(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FUEL, 0));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FUEL); }

        @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(Items.BLAZE_POWDER) && !stack.is(Items.BLAZE_ROD)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            int add = stack.is(Items.BLAZE_ROD) ? 8 : 3;
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, state.setValue(FUEL, Math.min(15, state.getValue(FUEL) + add)));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.6f, 1.4f);
                level.scheduleTick(pos, this, 10);
            }
            return InteractionResult.SUCCESS;
        }

        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            if (!level.isClientSide()) level.scheduleTick(pos, this, 10);
        }

        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            int fuel = state.getValue(FUEL);
            if (fuel > 0) {
                Vec3 muzzle = Vec3.atCenterOf(pos).add(0, 0.7, 0);
                Parasite target = null;
                double best = 100;
                for (var p : level.getEntitiesOfClass(Parasite.class, new AABB(pos).inflate(10))) {
                    double d = p.distanceToSqr(muzzle);
                    if (d < best && p.isAlive()) { best = d; target = p; }
                }
                if (target != null) {
                    Vec3 to = target.getBoundingBox().getCenter().subtract(muzzle);
                    for (int i = 1; i <= 12; i++) {
                        Vec3 at = muzzle.add(to.scale(i / 12.0));
                        level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 2, 0.08, 0.08, 0.08, 0.01);
                    }
                    target.igniteForSeconds(4);
                    target.hurtServer(level, Fuego.source(level, null, null), 4);
                    level.playSound(null, pos, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.5f, 0.8f);
                    if (random.nextInt(5) == 0) level.setBlockAndUpdate(pos, state.setValue(FUEL, fuel - 1));
                }
            }
            level.scheduleTick(pos, this, 10);
        }
    }

    /** Muro de contención: casi indestructible para la colmena; daña y repele a los parásitos que lo tocan. */
    public static final class Muro extends Block {
        public Muro(Properties p) { super(p); }

        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            if (!level.isClientSide()) level.scheduleTick(pos, this, 20);
        }

        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            for (var p : level.getEntitiesOfClass(Parasite.class, new AABB(pos).inflate(0.6))) {
                p.hurtServer(level, level.damageSources().magic(), 3);
                Vec3 away = p.position().subtract(Vec3.atCenterOf(pos)).multiply(1, 0, 1).normalize();
                p.push(away.x * 0.6, 0.2, away.z * 0.6);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY(0.5), p.getZ(), 6, 0.2, 0.3, 0.2, 0.05);
            }
            level.scheduleTick(pos, this, 20);
        }
    }

    /** Trampa de ácido: placa fina; los parásitos que la pisan se disuelven (daño y lentitud). */
    public static final class Trampa extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

        public Trampa(Properties p) { super(p); }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

        @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (level instanceof ServerLevel server && entity instanceof Parasite p && level.getGameTime() % 10 == 0) {
                p.hurtServer(server, server.damageSources().magic(), 3);
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2));
                server.sendParticles(ParticleTypes.ITEM_SLIME, p.getX(), p.getY(), p.getZ(), 6, 0.3, 0.1, 0.3, 0.02);
                server.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.6f);
            }
            super.stepOn(level, pos, state, entity);
        }
    }

    private Defensas() {}
}
