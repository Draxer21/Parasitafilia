package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Contagio: quien muera con este efecto se levanta como su versión infectada.
 * Etapas en jugadores (según el nivel):
 *  I   incubación (sin síntomas)
 *  II  hambre constante
 *  III mareos (náuseas), susurros de la colmena, el parásito daña desde dentro
 *  IV  temblores (fatiga y debilidad)
 *  V   "uno de ellos": los parásitos dejan de atacarte, pero el cuerpo se sigue consumiendo
 */
public final class ContagioEffect extends MobEffect {
    public ContagioEffect() { super(MobEffectCategory.HARMFUL, 0x7A1F3D); }

    @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 40 == 0;
    }

    @Override public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity instanceof Parasite) return true;
        var random = entity.getRandom();
        if (entity instanceof Player player) {
            if (amplifier >= 1) player.causeFoodExhaustion(1.5f * amplifier);
            if (Config.get(Config.PLAYER_STAGES, true)) {
                if (amplifier >= 2 && random.nextInt(8) == 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0, false, false));
                    if (player instanceof ServerPlayer sp) {
                        level.playSound(null, sp.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.AMBIENT, 0.25f, 0.5f);
                        sp.sendOverlayMessage(Component.translatable("parasitafilia.whisper." + random.nextInt(5)).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
                    }
                }
                if (amplifier >= 3) {
                    player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 60, 0, false, false));
                    player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false));
                }
                if (amplifier >= 4 && player instanceof ServerPlayer sp && random.nextInt(10) == 0)
                    sp.sendOverlayMessage(Component.translatable("parasitafilia.stage.one_of_them").withStyle(ChatFormatting.DARK_RED));
            }
        }
        if (amplifier >= 2 && random.nextInt(3) == 0) {
            entity.hurtServer(level, level.damageSources().magic(), amplifier - 1);
        }
        return true;
    }
}
