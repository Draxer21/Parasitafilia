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
 * Puntos y efectos del simbionte. Los puntos se ganan devorando (matando no-parásitos, +2) y descansando sobre la
 * colmena (+1 cada 30 s); se gastan en el árbol ({@link SimbionteArbol}), que se abre con el Órgano simbionte.
 */
public final class SimbionteHabilidades {
    private static final String KEY = "parasitafilia_simbionte_pts";

    public static int points(Player p) { return p.getPersistentData().getIntOr(KEY, 0); }

    static void addPoints(Player p, int n) {
        int before = SimbionteArbol.available(p);
        p.getPersistentData().putInt(KEY, points(p) + n);
        // Aviso cuando alcanza para algo nuevo
        int mask = SimbionteArbol.mask(p), now = SimbionteArbol.available(p);
        for (int i = 0; i < SimbionteArbol.COUNT; i++)
            if (!SimbionteArbol.canUnlock(mask, before, i) && SimbionteArbol.canUnlock(mask, now, i)) {
                p.sendOverlayMessage(Component.translatable("parasitafilia.symbiont.can_unlock",
                    Component.translatable("parasitafilia.symbiont.node." + SimbionteArbol.KEYS[i])).withStyle(ChatFormatting.LIGHT_PURPLE));
                break;
            }
        if (p instanceof ServerPlayer sp) SimbionteArbol.sync(sp, false);
    }

    public static MutableComponent status(Player p) {
        if (!Simbiosis.is(p)) return Component.translatable("parasitafilia.symbiont.not");
        MutableComponent out = Component.translatable("parasitafilia.symbiont.status", SimbionteArbol.available(p), points(p)).copy().withStyle(ChatFormatting.DARK_PURPLE);
        for (int i = 0; i < SimbionteArbol.COUNT; i++)
            out.append(Component.literal("\n " + (SimbionteArbol.has(p, i) ? "\u25CF " : "\u00B7 ") + SimbionteArbol.COST[i] + ": "))
                .append(Component.translatable("parasitafilia.symbiont.node." + SimbionteArbol.KEYS[i]));
        return out;
    }

    @SubscribeEvent
    public static void devour(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof Player p && Simbiosis.is(p) && !(event.getEntity() instanceof Parasite)) {
            addPoints(p, 2);
            if (SimbionteArbol.has(p, SimbionteArbol.FRENESI)) {
                p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 1));
                p.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1));
            }
        }
    }

    /** Mente colmena: lo que el simbionte golpea, los parásitos cercanos lo atacan. */
    @SubscribeEvent
    public static void hiveMind(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player p) || !SimbionteArbol.has(p, SimbionteArbol.MENTE)) return;
        var victim = event.getEntity();
        if (victim instanceof Parasite || victim == p || !(p.level() instanceof ServerLevel level)) return;
        for (var par : level.getEntitiesOfClass(Parasite.class, p.getBoundingBox().inflate(16), x -> x.getTarget() == null || x.getTarget() == p))
            par.setTarget(victim);
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (!(p.level() instanceof ServerLevel level)) return;
        var armorKey = Parasitafilia.id("simbionte_piel");
        if (!Simbiosis.is(p)) {
            if (p.tickCount % 100 == 0) {
                var a = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
                if (a != null) a.removeModifier(armorKey);
                var t = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS);
                if (t != null) t.removeModifier(armorKey);
            }
            return;
        }
        boolean onHive = BiomasaBlock.isHiveBlock(level.getBlockState(p.blockPosition().below()));
        if (p.tickCount % 600 == 0 && onHive) addPoints(p, 1);
        if (p.tickCount % 20 == 0) {
            if (SimbionteArbol.has(p, SimbionteArbol.SALTO)) p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 40, 1, false, false));
            if (SimbionteArbol.has(p, SimbionteArbol.REGENERACION) && p.getHealth() < p.getMaxHealth())
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, onHive ? 1 : 0, false, false));
            boolean skin = SimbionteArbol.has(p, SimbionteArbol.PIEL);
            for (var attr : java.util.List.of(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS)) {
                var inst = p.getAttribute(attr);
                if (inst == null) continue;
                if (skin && !inst.hasModifier(armorKey))
                    inst.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(armorKey,
                        attr == net.minecraft.world.entity.ai.attributes.Attributes.ARMOR ? 4 : 2, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
                if (!skin) inst.removeModifier(armorKey);
            }
        }
        if (SimbionteArbol.has(p, SimbionteArbol.CAMUFLAJE) && p.isShiftKeyDown() && onHive) p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
        if (p.tickCount % 100 == 0 && p instanceof ServerPlayer sp && !hasOrgan(p)) p.getInventory().add(new ItemStack(Parasitafilia.ORGANO.get()));
    }

    private static boolean hasOrgan(Player p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Parasitafilia.ORGANO.get())) return true;
        return false;
    }

    /** Órgano simbionte: clic derecho abre el árbol; agachado, usa la habilidad activa elegida (Ácido o Llamada). */
    public static final class Organo extends Item {
        public Organo(Properties p) { super(p); }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
            if (!Simbiosis.is(player)) return InteractionResult.FAIL;
            if (!player.isShiftKeyDown()) { SimbionteArbol.sync(sp, true); return InteractionResult.SUCCESS; }
            int active = SimbionteArbol.active(player);
            if (active == SimbionteArbol.LLAMADA && SimbionteArbol.has(player, SimbionteArbol.LLAMADA)) {
                var foe = player.getLastHurtMob();
                for (int i = 0; i < 3; i++) {
                    var ally = ParasiteEntities.RASTRERO.get().spawn(server, player.blockPosition(), EntitySpawnReason.MOB_SUMMONED);
                    if (ally != null && foe != null && !(foe instanceof Parasite)) ally.setTarget(foe);
                }
                player.getCooldowns().addCooldown(stack, 600);
            } else if (active == SimbionteArbol.ACIDO && SimbionteArbol.has(player, SimbionteArbol.ACIDO)) {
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
