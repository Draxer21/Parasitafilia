package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Muerte con restos: al morir, los parásitos revientan en trozos de carne que saltan y se pudren en unos segundos,
 * y dejan una mancha de restos en el suelo que se descompone sola.
 */
@EventBusSubscriber(modid = Parasitafilia.MODID)
public final class Restos {
    /** Mancha de restos: una capa fina de carne y hueso que se pudre con el tiempo. */
    public static final class Bloque extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);
        public Bloque(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return net.minecraft.world.phys.shapes.Shapes.empty(); }
        @Override protected boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        }
        @Override protected void randomTick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            if (r.nextInt(3) == 0) level.removeBlock(pos, false);
        }
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Parasite p) || p instanceof CapulloFusion || !(p.level() instanceof ServerLevel level)) return;
        var r = level.getRandom();
        int chunks = Math.max(3, Math.min(12, (int) (p.getBbWidth() * p.getBbHeight() * 3)));
        for (int i = 0; i < chunks; i++) {
            var it = new ItemEntity(level, p.getX(), p.getY(0.6), p.getZ(), new ItemStack(Parasitafilia.CARNE_PARASITARIA.get()));
            it.setDeltaMovement((r.nextDouble() - 0.5) * 0.5, 0.25 + r.nextDouble() * 0.35, (r.nextDouble() - 0.5) * 0.5);
            it.setNeverPickUp();
            it.lifespan = 100 + r.nextInt(80);
            level.addFreshEntity(it);
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Parasitafilia.BIOMASA.get().defaultBlockState()),
            p.getX(), p.getY(0.5), p.getZ(), 30 + chunks * 4, p.getBbWidth() / 2, p.getBbHeight() / 3, p.getBbWidth() / 2, 0.2);
        level.playSound(null, p.blockPosition(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 1.2f, 0.6f);
        // Manchas de restos alrededor del cadáver
        int stains = 1 + (int) Math.min(4, p.getBbWidth() * 2);
        for (int i = 0; i < stains; i++) {
            BlockPos at = p.blockPosition().offset(r.nextInt(3) - 1, 0, r.nextInt(3) - 1);
            for (int dy = 1; dy >= -1; dy--) {
                BlockPos q = at.above(dy);
                if (level.getBlockState(q).canBeReplaced() && level.getFluidState(q).isEmpty()
                        && Parasitafilia.RESTOS.get().defaultBlockState().canSurvive(level, q)) {
                    level.setBlock(q, Parasitafilia.RESTOS.get().defaultBlockState(), 3);
                    break;
                }
            }
        }
    }

    private Restos() {}
}
