package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Árbol de habilidades del simbionte. Gana puntos devorando (matando no-parásitos) y descansando en la colmena.
 * 5: Salto (salto potenciado)  ·  15: Escupir ácido (Órgano simbionte)
 * 35: Camuflaje (agachado sobre la colmena = invisible)  ·  70: Llamada (Órgano + agacharse: invoca aliados)
 */
public final class SimbionteHabilidades {
    public static final int[] LEVELS = {5, 15, 35, 70};
    private static final String KEY = "parasitafilia_simbionte_pts";

    public static int points(Player p) { return p.getPersistentData().getIntOr(KEY, 0); }
    public static int level(Player p) {
        int pts = points(p), l = 0;
        while (l < LEVELS.length && pts >= LEVELS[l]) l++;
        return l;
    }

    static void addPoints(Player p, int n) {
        int before = level(p);
        p.getPersistentData().putInt(KEY, points(p) + n);
        int after = level(p);
        if (after > before) p.sendSystemMessage(Component.translatable("parasitafilia.symbiont.unlock",
            Component.translatable("parasitafilia.symbiont.skill." + after)).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
    }

    public static MutableComponent status(Player p) {
        if (!Simbiosis.is(p)) return Component.translatable("parasitafilia.symbiont.not");
        MutableComponent out = Component.translatable("parasitafilia.symbiont.status", level(p), points(p)).copy().withStyle(ChatFormatting.DARK_PURPLE);
        for (int i = 1; i <= LEVELS.length; i++)
            out.append(Component.literal("\n " + (level(p) >= i ? "✔ " : "✘ ") + LEVELS[i - 1] + ": "))
                .append(Component.translatable("parasitafilia.symbiont.skill." + i));
        return out;
    }

    @SubscribeEvent
    public static void devour(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof Player p && Simbiosis.is(p) && !(event.getEntity() instanceof Parasite))
            addPoints(p, 2);
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (!(p.level() instanceof ServerLevel level) || !Simbiosis.is(p)) return;
        boolean onHive = BiomasaBlock.isHiveBlock(level.getBlockState(p.blockPosition().below()));
        if (p.tickCount % 600 == 0 && onHive) addPoints(p, 1);
        int lvl = level(p);
        if (p.tickCount % 20 == 0 && lvl >= 1) p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 40, 1, false, false));
        if (lvl >= 3 && p.isShiftKeyDown() && onHive) p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
        if (p.tickCount % 100 == 0 && p instanceof ServerPlayer sp && !hasOrgan(p)) p.getInventory().add(new ItemStack(Parasitafilia.ORGANO.get()));
    }

    private static boolean hasOrgan(Player p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Parasitafilia.ORGANO.get())) return true;
        return false;
    }

    /** Órgano simbionte: escupe ácido (nivel 2) o, agachado, llama a parásitos aliados (nivel 4). */
    public static final class Organo extends Item {
        public Organo(Properties p) { super(p); }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            if (!Simbiosis.is(player)) return InteractionResult.FAIL;
            int lvl = level(player);
            if (player.isShiftKeyDown() && lvl >= 4) {
                var foe = player.getLastHurtMob();
                for (int i = 0; i < 3; i++) {
                    var ally = ParasiteEntities.RASTRERO.get().spawn(server, player.blockPosition(), EntitySpawnReason.MOB_SUMMONED);
                    if (ally != null && foe != null && !(foe instanceof Parasite)) ally.setTarget(foe);
                }
                player.getCooldowns().addCooldown(stack, 600);
            } else if (lvl >= 2) {
                var spit = new AcidoProyectil(player, server, new ItemStack(Parasitafilia.GLANDULA_ACIDA.get()));
                spit.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.6f, 1);
                server.addFreshEntity(spit);
                player.playSound(ParasiteSounds.ESCUPITAJO.get(), 1, 1);
                player.getCooldowns().addCooldown(stack, 30);
            } else {
                player.sendOverlayMessage(Component.translatable("parasitafilia.symbiont.locked"));
            }
            return InteractionResult.SUCCESS;
        }
    }

    private SimbionteHabilidades() {}
}
