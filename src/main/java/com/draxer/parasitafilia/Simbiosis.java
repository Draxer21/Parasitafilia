package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Ruta de simbiosis: con el contagio en etapa IV o más, comer un núcleo evolutivo une al jugador con su parásito.
 * Ventajas: los parásitos lo ignoran, inmune al contagio, regenera sobre biomasa, ve a los parásitos cercanos
 * (brillan) y sus puños desnudos son garras (+6 de daño y contagian).
 * Costes: los aldeanos no comercian con él y los gólems de hierro lo atacan. Se cura con la Vacuna III.
 */
public final class Simbiosis {
    private static final String KEY = "parasitafilia_simbionte";

    public static boolean is(Player player) { return player.getPersistentData().getBooleanOr(KEY, false); }

    static void set(Player player, boolean value) { player.getPersistentData().putBoolean(KEY, value); }

    @SubscribeEvent
    public static void becomeSymbiont(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (!event.getItemStack().is(Parasitafilia.NUCLEO_EVOLUTIVO.get()) || is(player)) return;
        var effect = player.getEffect(Parasitafilia.CONTAGIO);
        if (effect == null || effect.getAmplifier() < 3) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(player.level() instanceof ServerLevel level)) return;
        event.getItemStack().consume(1, player);
        set(player, true);
        player.removeEffect(Parasitafilia.CONTAGIO);
        player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
        level.playSound(null, player.blockPosition(), ParasiteSounds.RUGIDO_REINA.get(), SoundSource.PLAYERS, 0.8f, 1.6f);
        player.sendSystemMessage(Component.translatable("parasitafilia.symbiosis.start").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        if (player instanceof ServerPlayer sp) Logros.award(sp, "simbionte");
    }

    /** Cura de la simbiosis (Vacuna III). */
    public static boolean cure(Player player) {
        if (!is(player)) return false;
        set(player, false);
        SimbionteArbol.reset(player);
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 6000, 1));
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 1200, 1));
        player.sendSystemMessage(Component.translatable("parasitafilia.symbiosis.cured").withStyle(ChatFormatting.AQUA));
        return true;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level) || !is(player) || player.tickCount % 20 != 0) return;
        if (player.hasEffect(Parasitafilia.CONTAGIO)) player.removeEffect(Parasitafilia.CONTAGIO);
        if (BiomasaBlock.isHiveBlock(level.getBlockState(player.blockPosition().below())))
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false));
        // Visión de la colmena
        for (var p : level.getEntitiesOfClass(Parasite.class, player.getBoundingBox().inflate(SimbionteArbol.has(player, SimbionteArbol.MENTE) ? 48 : 24)))
            p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
        // Los gólems de hierro lo reconocen como amenaza
        if (player.tickCount % 60 == 0 && !player.isCreative())
            for (var golem : level.getEntitiesOfClass(IronGolem.class, player.getBoundingBox().inflate(16), g -> g.getTarget() == null))
                golem.setTarget(player);
    }

    /** Garras: puños desnudos del simbionte. */
    @SubscribeEvent
    public static void claws(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || event.getSource().getDirectEntity() != player || !is(player)) return;
        if (!player.getMainHandItem().isEmpty()) return;
        boolean plus = SimbionteArbol.has(player, SimbionteArbol.GARRAS);
        event.setAmount(event.getAmount() + (plus ? 10 : 6));
        if (plus) player.heal(1.5f);
        LivingEntity target = event.getEntity();
        if (!(target instanceof Parasite)) Parasitafilia.infect(target, player, 300, 0);
    }

    /** Los aldeanos se niegan a comerciar con un simbionte. */
    @SubscribeEvent
    public static void villagers(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof AbstractVillager villager) || !is(event.getEntity())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        if (!villager.level().isClientSide()) {
            villager.playSound(net.minecraft.sounds.SoundEvents.VILLAGER_NO, 1, 1);
            event.getEntity().sendOverlayMessage(Component.translatable("parasitafilia.symbiosis.villager").withStyle(ChatFormatting.RED));
        }
    }

    private Simbiosis() {}
}
