package com.draxer.parasitafilia;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Encantamientos contra la colmena (los datos están en data/parasitafilia/enchantment; el efecto, aquí):
 * - Purga (espadas y hachas, I-V): daño extra contra parásitos, infectados y el dragón infectado.
 * - Cauterio (armas, I-II): quema a los parásitos que golpea; un creeper que estalla ardiendo no se reforma.
 * - Asepsia (armaduras, I-IV): cada nivel sumado entre las piezas da un 7 % de resistir el contagio
 *   y acorta el que entra.
 */
public final class Encantos {
    private Encantos() {}

    public static final ResourceKey<Enchantment> PURGA = ResourceKey.create(Registries.ENCHANTMENT, Parasitafilia.id("purga"));
    public static final ResourceKey<Enchantment> CAUTERIO = ResourceKey.create(Registries.ENCHANTMENT, Parasitafilia.id("cauterio"));
    public static final ResourceKey<Enchantment> ASEPSIA = ResourceKey.create(Registries.ENCHANTMENT, Parasitafilia.id("asepsia"));

    public static int level(LivingEntity holder, ItemStack stack, ResourceKey<Enchantment> key) {
        if (stack.isEmpty()) return 0;
        var ref = holder.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key);
        return ref.map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, stack)).orElse(0);
    }

    public static int armorLevel(LivingEntity e, ResourceKey<Enchantment> key) {
        int total = 0;
        for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            total += level(e, e.getItemBySlot(slot), key);
        return total;
    }

    /** Daño extra de Purga por nivel: 3 en el I y +2,5 por cada nivel más (V = +13). */
    public static float purgaBonus(int lvl) { return lvl <= 0 ? 0 : 3 + 2.5f * (lvl - 1); }

    public static void onHurt(LivingIncomingDamageEvent event) {
        var victim = event.getEntity();
        boolean hive = victim instanceof Parasite || EndInfeccion.isInfectedDragon(victim);
        if (Hydra.cocooning(victim)) event.setAmount(event.getAmount() * 0.5f);
        if (!hive) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || event.getSource().getDirectEntity() != attacker) return;
        ItemStack weapon = attacker.getMainHandItem();
        int purga = level(attacker, weapon, PURGA);
        if (purga > 0) event.setAmount(event.getAmount() + purgaBonus(purga));
        int caut = level(attacker, weapon, CAUTERIO);
        if (caut > 0 && victim instanceof Parasite) victim.igniteForSeconds(3 * caut);
    }

    /** Asepsia: probabilidad de resistir el contagio (0 = entra). Devuelve la duración ajustada o -1 si se resiste. */
    public static int asepsia(LivingEntity victim, int ticks) {
        int lvl = armorLevel(victim, ASEPSIA);
        if (lvl <= 0) return ticks;
        if (victim.getRandom().nextFloat() < Math.min(0.75f, 0.07f * lvl)) return -1;
        return (int) (ticks * Math.max(0.3f, 1 - 0.05f * lvl));
    }
}
