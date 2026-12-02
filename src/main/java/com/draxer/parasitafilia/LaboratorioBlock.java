package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Mesa de investigación: estudia muestras y núcleos para mejorar contra los parásitos. Sin ítem muestra el progreso y el bestiario. */
public final class LaboratorioBlock extends Block {
    public LaboratorioBlock(Properties properties) { super(properties); }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int value = stack.is(Parasitafilia.MUESTRA.get()) ? 1 : stack.is(Parasitafilia.NUCLEO_EVOLUTIVO.get()) ? 8
            : stack.is(Parasitafilia.FRASCO_LLENO.get()) ? 20 : 0;
        if (value == 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level instanceof ServerLevel server) {
            int count = stack.getCount();
            Research.addPoints(player, count * value);
            boolean jar = stack.is(Parasitafilia.FRASCO_LLENO.get());
            stack.consume(count, player);
            if (jar) player.getInventory().add(new ItemStack(Parasitafilia.FRASCO.get(), count));
            player.sendSystemMessage(Research.status(player));
            server.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.5);
            level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1, 0.8f);
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.sendSystemMessage(Research.status(player));
            player.sendSystemMessage(Research.bestiary(player));
        }
        return InteractionResult.SUCCESS;
    }
}
