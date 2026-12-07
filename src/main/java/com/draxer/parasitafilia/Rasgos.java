package com.draxer.parasitafilia;

import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Rasgos que el creeper reformado toma de los infectados y asimilados que devora.
 * Cada rasgo se ve en el modelo (brazos, costillas, ojos de araña, alas...) y cambia cómo pelea.
 * Se heredan al reformarse y al comerse a otro creeper reformado.
 */
public final class Rasgos {
    private Rasgos() {}

    public static final int HUMANO = 0, HUESO = 1, ARANA = 2, ENDER = 3, BESTIA = 4, FUEGO = 5, ACUATICO = 6, GELATINA = 7, VOLADOR = 8, GOLEM = 9;
    public static final int COUNT = 10;

    private static final Set<String> HUESOS = Set.of("skeleton", "stray", "bogged", "parched", "wither_skeleton", "skeleton_horse");
    private static final Set<String> ARANAS = Set.of("spider", "cave_spider", "silverfish", "endermite_never");
    private static final Set<String> ENDERS = Set.of("enderman", "endermite", "shulker");
    private static final Set<String> FUEGOS = Set.of("blaze", "magma_cube", "strider", "ghast", "happy_ghast", "zombified_piglin_never");
    private static final Set<String> AGUA = Set.of("guardian", "elder_guardian", "squid", "glow_squid", "dolphin", "axolotl", "cod", "salmon",
        "pufferfish", "tropical_fish", "turtle", "tadpole", "frog", "nautilus", "zombie_nautilus", "drowned");
    private static final Set<String> GELATINAS = Set.of("slime", "sulfur_cube");
    private static final Set<String> VOLADORES = Set.of("bat", "phantom", "parrot", "bee", "allay", "vex", "chicken", "breeze");
    private static final Set<String> GOLEMS = Set.of("iron_golem", "copper_golem", "snow_golem", "ravager", "warden", "sniffer", "creaking", "giant");

    /** Qué rasgo da devorar a esta presa (-1 si ninguno). */
    public static int of(Entity prey) {
        if (prey instanceof Asimilado) return HUMANO;
        if (!(prey instanceof InfectedMob im)) return -1;
        String id = im.sourceId();
        if (HUESOS.contains(id)) return HUESO;
        if (ARANAS.contains(id)) return ARANA;
        if (ENDERS.contains(id)) return ENDER;
        if (FUEGOS.contains(id)) return FUEGO;
        if (AGUA.contains(id)) return ACUATICO;
        if (GELATINAS.contains(id)) return GELATINA;
        if (VOLADORES.contains(id)) return VOLADOR;
        if (GOLEMS.contains(id)) return GOLEM;
        if (im.has(InfectedRoster.HUMANOID)) return HUMANO;
        if (id.equals("creeper")) return -1;   // otro creeper: se hereda lo que él traía
        return BESTIA;
    }

    public static boolean has(int mask, int trait) { return (mask & (1 << trait)) != 0; }
    public static int count(int mask) { return Integer.bitCount(mask & ((1 << COUNT) - 1)); }

    public static MutableComponent name(int trait) { return Component.translatable("parasitafilia.trait." + trait); }

    /** Lista legible de rasgos ("brazos humanos, costillas expuestas..."). */
    public static MutableComponent list(int mask) {
        MutableComponent out = Component.empty();
        boolean first = true;
        for (int t = 0; t < COUNT; t++) if (has(mask, t)) {
            if (!first) out.append(", ");
            out.append(name(t));
            first = false;
        }
        return out;
    }

    // ---- Efectos al golpear con una pata-lanza o al morder ----
    public static float damageMultiplier(int mask) { return has(mask, HUMANO) ? 1.3f : 1f; }

    public static void onHit(int mask, LivingEntity victim, int tier) {
        if (has(mask, ARANA)) victim.addEffect(new MobEffectInstance(MobEffects.POISON, 120, Math.min(3, 1 + tier / 2)));
        if (has(mask, FUEGO)) victim.igniteForSeconds(5 + tier);
        if (has(mask, ENDER) && victim.getRandom().nextInt(3) == 0)
            victim.randomTeleport(victim.getX() + (victim.getRandom().nextDouble() - 0.5) * 12, victim.getY(), victim.getZ() + (victim.getRandom().nextDouble() - 0.5) * 12, true);
        if (has(mask, GELATINA)) victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
    }

    /** Lo que hace por su cuenta cada segundo. */
    public static void tickSecond(InfectedMob mob, ServerLevel level, int mask, int age, LivingEntity target) {
        if (has(mask, BESTIA) && mob.getHealth() < mob.getMaxHealth()) mob.heal(mob.getMaxHealth() * 0.01f);
        if (has(mask, ACUATICO) && mob.isInWater()) mob.setAirSupply(mob.getMaxAirSupply());
        if (target == null || !target.isAlive()) return;
        double d = mob.distanceTo(target);
        // Hueso: ráfaga de esquirlas de hueso desde el lomo
        if (has(mask, HUESO) && age % 4 == 0 && d > 6 && d < 28 && mob.hasLineOfSight(target)) {
            for (int i = 0; i < 3; i++) {
                var shard = new AcidoProyectil(mob, level, new ItemStack(Items.BONE));
                double dx = target.getX() - mob.getX(), dz = target.getZ() - mob.getZ();
                double dy = target.getY(0.4) - shard.getY();
                shard.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.15, dz, 1.5f, 8);
                level.addFreshEntity(shard);
            }
            mob.playSound(net.minecraft.sounds.SoundEvents.SKELETON_SHOOT, 2f, 0.5f);
        }
        // Volador: salto enorme sobre la presa
        if (has(mask, VOLADOR) && age % 5 == 0 && d > 8 && d < 30 && mob.onGround()) {
            var v = target.position().subtract(mob.position()).normalize();
            mob.setDeltaMovement(v.x * 1.4, 1.1, v.z * 1.4);
            mob.hurtMarked = true;
            mob.playSound(net.minecraft.sounds.SoundEvents.PHANTOM_FLAP, 3f, 0.4f);
        }
        // Ender: se acerca de un salto de vacío
        if (has(mask, ENDER) && age % 7 == 0 && d > 14) {
            var v = target.position().subtract(mob.position()).normalize().scale(Math.min(12, d - 6));
            level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY(0.5), mob.getZ(), 60, 1.5, 2, 1.5, 0.5);
            if (mob.randomTeleport(mob.getX() + v.x, mob.getY() + 2, mob.getZ() + v.z, true))
                mob.playSound(net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, 2f, 0.5f);
        }
    }

    /** Defensas al recibir daño: devuelve el daño final (0 = inmune). */
    public static float onHurt(InfectedMob mob, ServerLevel level, int mask, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (has(mask, FUEGO) && source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) return 0;
        if ((has(mask, GELATINA) || has(mask, VOLADOR)) && source.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) return 0;
        if (has(mask, ACUATICO) && source.is(net.minecraft.tags.DamageTypeTags.IS_DROWNING)) return 0;
        if (has(mask, ACUATICO) && source.getDirectEntity() instanceof LivingEntity attacker && attacker.distanceTo(mob) < mob.getBbWidth() + 3)
            attacker.hurtServer(level, mob.damageSources().thorns(mob), 2 + mob.creeperTier());
        if (has(mask, ENDER) && mob.getRandom().nextInt(4) == 0 && source.getEntity() != null) {
            level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY(0.5), mob.getZ(), 60, 1.5, 2, 1.5, 0.5);
            mob.randomTeleport(mob.getX() + (mob.getRandom().nextDouble() - 0.5) * 20, mob.getY() + 2, mob.getZ() + (mob.getRandom().nextDouble() - 0.5) * 20, true);
        }
        if (has(mask, GOLEM)) amount *= 0.75f;
        return amount;
    }

    public static void announce(ServerLevel level, InfectedMob mob, Entity prey, int newTrait) {
        for (var p : level.players()) if (p.distanceToSqr(mob) < 64 * 64) {
            MutableComponent msg = newTrait >= 0
                ? Component.translatable("parasitafilia.creeper.devour_trait", mob.getName(), prey.getName(), name(newTrait))
                : Component.translatable("parasitafilia.creeper.devour", mob.getName(), prey.getName());
            p.sendSystemMessage(msg.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        }
    }
}
