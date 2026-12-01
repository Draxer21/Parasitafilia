package com.draxer.parasitafilia;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Rasgos individuales con los que puede nacer un parásito (se ven en su nombre). */
public enum Mutation {
    BLINDADO, VELOZ, REGENERADOR, EXPLOSIVO, VENENOSO, GIGANTE, COMANDANTE;

    public int bit() { return 1 << ordinal(); }
    public boolean in(int mask) { return (mask & bit()) != 0; }
    public String key() { return "parasitafilia.mutation." + name().toLowerCase(java.util.Locale.ROOT); }

    /** Tira las mutaciones de un parásito recién nacido según la fase. */
    public static int roll(RandomSource random, int phase, boolean boss) {
        if (boss) return 0;
        int mask = 0;
        double chance = 0.06 + phase * 0.06;
        int rolls = phase >= 4 ? 2 : 1;
        for (int i = 0; i < rolls; i++) {
            if (random.nextDouble() >= chance) continue;
            Mutation m = values()[random.nextInt(values().length - 1)];
            mask |= m.bit();
        }
        if (phase >= 3 && random.nextInt(30) == 0) mask |= COMANDANTE.bit();
        return mask;
    }

    /** Aplica los modificadores de atributos de las mutaciones. */
    public static void apply(Parasite p, int mask) {
        if (BLINDADO.in(mask)) {
            add(p, Attributes.ARMOR, "mut_armor", 6, AttributeModifier.Operation.ADD_VALUE);
            add(p, Attributes.KNOCKBACK_RESISTANCE, "mut_kb", 0.5, AttributeModifier.Operation.ADD_VALUE);
        }
        if (VELOZ.in(mask)) add(p, Attributes.MOVEMENT_SPEED, "mut_speed", 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (GIGANTE.in(mask)) {
            add(p, Attributes.SCALE, "mut_scale", 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            add(p, Attributes.MAX_HEALTH, "mut_health", 0.6, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            add(p, Attributes.ATTACK_DAMAGE, "mut_damage", 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        if (COMANDANTE.in(mask)) add(p, Attributes.MAX_HEALTH, "mut_cmd_health", 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        p.setHealth(p.getMaxHealth());
    }

    private static void add(Parasite p, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, String id, double value, AttributeModifier.Operation op) {
        var inst = p.getAttribute(attr);
        Identifier key = Parasitafilia.id(id);
        if (inst != null && !inst.hasModifier(key)) inst.addPermanentModifier(new AttributeModifier(key, value, op));
    }

    public static MutableComponent describe(int mask) {
        MutableComponent out = Component.empty();
        boolean first = true;
        for (Mutation m : values()) {
            if (!m.in(mask)) continue;
            if (!first) out.append(Component.literal(", "));
            out.append(Component.translatable(m.key()));
            first = false;
        }
        return out;
    }
}
