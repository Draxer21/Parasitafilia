package com.draxer.parasitafilia;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Vacuna: elimina el Contagio y da una breve inmunidad. */
public final class VacunaItem extends Item {
    public VacunaItem(Properties properties) { super(properties); }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            boolean had = player.removeEffect(Parasitafilia.CONTAGIO);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 0));
            player.getPersistentData().putLong("parasitafilia_inmune", level.getGameTime() + 2400);
            player.displayClientMessage(Component.translatable(had ? "item.parasitafilia.vacuna.cured" : "item.parasitafilia.vacuna.used"), true);
            level.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW, player.getSoundSource(), 1, 1.4f);
            stack.consume(1, player);
            player.getCooldowns().addCooldown(stack, 100);
        }
        return InteractionResult.SUCCESS;
    }
}
