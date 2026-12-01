package com.draxer.parasitafilia;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Contagio: quien muera con este efecto se levanta como un Asimilado.
 * Nivel II+: hambre constante. Nivel III+: el parásito daña desde dentro.
 */
public final class ContagioEffect extends MobEffect {
    public ContagioEffect() { super(MobEffectCategory.HARMFUL, 0x7A1F3D); }

    @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 40 == 0;
    }

    @Override public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity instanceof Parasite) return true;
        if (amplifier >= 1 && entity instanceof Player player) player.causeFoodExhaustion(1.5f * amplifier);
        if (amplifier >= 2 && entity.getRandom().nextInt(3) == 0) {
            entity.hurtServer(level, level.damageSources().magic(), amplifier - 1);
        }
        return true;
    }
}
