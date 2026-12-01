package com.draxer.parasitafilia;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class BombaItem extends Item {
    public BombaItem(Properties properties) { super(properties); }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        level.playSound(null, player.blockPosition(), SoundEvents.SPLASH_POTION_THROW, player.getSoundSource(), 0.6f, 0.5f);
        if (level instanceof ServerLevel server) {
            var bomb = new BombaProyectil(player, server, stack.copyWithCount(1));
            bomb.shootFromRotation(player, player.getXRot(), player.getYRot(), -10, 1.0f, 1.0f);
            server.addFreshEntity(bomb);
            stack.consume(1, player);
            player.getCooldowns().addCooldown(stack, 20);
        }
        return InteractionResult.SUCCESS;
    }
}
