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
    private static final int[] IMMUNITY = {2400, 6000, 12000};
    private final int tier;

    public VacunaItem(Properties properties) { this(properties, 1); }
    public VacunaItem(Properties properties, int tier) { super(properties); this.tier = tier; }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            boolean had = player.removeEffect(Parasitafilia.CONTAGIO);
            if (tier >= 3 && Simbiosis.cure(player)) had = true;
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100 * tier, tier >= 3 ? 2 : 1));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600 * tier, tier >= 3 ? 1 : 0));
            player.getPersistentData().putLong("parasitafilia_inmune", level.getGameTime() + IMMUNITY[tier - 1]);
            player.sendOverlayMessage(Component.translatable(had ? "item.parasitafilia.vacuna.cured" : "item.parasitafilia.vacuna.used"));
            level.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW, player.getSoundSource(), 1, 1.4f);
            stack.consume(1, player);
            player.getCooldowns().addCooldown(stack, 100);
        }
        return InteractionResult.SUCCESS;
    }
}
