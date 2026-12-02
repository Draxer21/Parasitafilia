package com.draxer.parasitafilia;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Bonificaciones del equipo de quitina. */
public final class QuitinaArmor {
    /** Set completo: inmune a la ralentización de la biomasa y el contagio dura la mitad. */
    public static boolean fullSet(LivingEntity entity) {
        return is(entity.getItemBySlot(EquipmentSlot.HEAD), Parasitafilia.CASCO_QUITINA.get())
            && is(entity.getItemBySlot(EquipmentSlot.CHEST), Parasitafilia.PETO_QUITINA.get())
            && is(entity.getItemBySlot(EquipmentSlot.LEGS), Parasitafilia.GREBAS_QUITINA.get())
            && is(entity.getItemBySlot(EquipmentSlot.FEET), Parasitafilia.BOTAS_QUITINA.get());
    }

    /** Armas de quitina: +35 % de daño contra parásitos. */
    public static boolean antiParasiteWeapon(ItemStack stack) {
        return stack.is(Parasitafilia.ESPADA_QUITINA.get()) || stack.is(Parasitafilia.HACHA_QUITINA.get());
    }

    public static boolean isChitin(ItemStack stack) {
        return stack.is(Parasitafilia.CASCO_QUITINA.get()) || stack.is(Parasitafilia.PETO_QUITINA.get())
            || stack.is(Parasitafilia.GREBAS_QUITINA.get()) || stack.is(Parasitafilia.BOTAS_QUITINA.get());
    }

    private static boolean is(ItemStack stack, net.minecraft.world.item.Item item) { return stack.is(item); }

    private QuitinaArmor() {}
}
