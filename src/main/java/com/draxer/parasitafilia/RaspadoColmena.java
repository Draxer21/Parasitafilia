package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * La azada es la herramienta contra la colmena:
 * - rompe biomasa, tendones, ojos y sacos casi al instante (además de ser su herramienta correcta);
 * - clic derecho raspa la biomasa en un área de 3×3 y la deja como tierra, gastando durabilidad por cada bloque extra.
 */
@EventBusSubscriber(modid = Parasitafilia.MODID)
public final class RaspadoColmena {
    @SubscribeEvent
    public static void speed(PlayerEvent.BreakSpeed event) {
        if (BiomasaBlock.isHiveBlock(event.getState()) && event.getEntity().getMainHandItem().is(ItemTags.HOES))
            event.setNewSpeed(event.getNewSpeed() * 3);
    }

    @SubscribeEvent
    public static void scrape(BlockEvent.BlockToolModificationEvent event) {
        if (event.getItemAbility() != ItemAbilities.HOE_TILL || !BiomasaBlock.isHiveBlock(event.getState())) return;
        event.setFinalState(Blocks.DIRT.defaultBlockState());
        if (event.isSimulated() || !(event.getLevel() instanceof ServerLevel level)) return;
        var player = event.getPlayer();
        var stack = event.getHeldItemStack();
        BlockPos center = event.getPos();
        int extra = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos p = center.offset(dx, 0, dz);
            if (p.equals(center) || !BiomasaBlock.isHiveBlock(level.getBlockState(p))) continue;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(p)), p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.05);
            level.setBlock(p, Blocks.DIRT.defaultBlockState(), 3);
            extra++;
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, event.getState()), center.getX() + 0.5, center.getY() + 1, center.getZ() + 0.5, 10, 0.3, 0.1, 0.3, 0.05);
        level.playSound(null, center, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, 1, 0.7f);
        if (player != null && extra > 0 && !stack.isEmpty()) stack.hurtAndBreak(extra, player, event.getContext().getHand());
    }

    private RaspadoColmena() {}
}
