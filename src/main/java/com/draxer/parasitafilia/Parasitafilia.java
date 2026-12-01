package com.draxer.parasitafilia;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Parasitafilia: parásitos que infectan, asimilan y evolucionan por fases. */
@Mod(Parasitafilia.MODID)
public final class Parasitafilia {
    public static final String MODID = "parasitafilia";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MODID);

    public static final DeferredHolder<MobEffect, MobEffect> CONTAGIO = EFFECTS.register("contagio", ContagioEffect::new);

    public static final DeferredItem<Item> CARNE_PARASITARIA = ITEMS.registerSimpleItem("carne_parasitaria",
        p -> p.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.2f).build()));
    public static final DeferredItem<Item> GLANDULA_ACIDA = ITEMS.registerSimpleItem("glandula_acida");
    public static final DeferredItem<Item> QUITINA = ITEMS.registerSimpleItem("quitina");
    public static final DeferredItem<Item> NUCLEO_EVOLUTIVO = ITEMS.registerSimpleItem("nucleo_evolutivo");
    public static final DeferredItem<Item> VACUNA = ITEMS.registerItem("vacuna", VacunaItem::new, p -> p.stacksTo(16));

    public static final DeferredHolder<net.minecraft.world.level.block.Block, BiomasaBlock> BIOMASA = BLOCKS.registerBlock("biomasa",
        BiomasaBlock::new, p -> p.mapColor(MapColor.COLOR_RED).strength(0.8f).sound(SoundType.SLIME_BLOCK).randomTicks());
    public static final DeferredItem<?> BIOMASA_ITEM = ITEMS.registerSimpleBlockItem(BIOMASA);

    public Parasitafilia(IEventBus bus) {
        ParasiteEntities.register(bus);
        EFFECTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(Parasitafilia::creative);
        NeoForge.EVENT_BUS.register(InfectionEvents.class);
        NeoForge.EVENT_BUS.register(SelfTest.class);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    /** Aplica o refuerza el Contagio en una víctima. */
    public static void infect(net.minecraft.world.entity.LivingEntity victim, net.minecraft.world.entity.Entity source, int ticks, int amplifier) {
        if (victim instanceof Parasite) return;
        if (victim instanceof net.minecraft.world.entity.player.Player player
            && player.getPersistentData().getLongOr("parasitafilia_inmune", 0L) > victim.level().getGameTime()) return;
        var current = victim.getEffect(CONTAGIO);
        int amp = current == null ? amplifier : Math.min(4, Math.max(amplifier, current.getAmplifier() + (victim.getRandom().nextInt(4) == 0 ? 1 : 0)));
        int dur = current == null ? ticks : Math.max(ticks, current.getDuration());
        victim.addEffect(new MobEffectInstance(CONTAGIO, dur, amp), source);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        var key = event.getTabKey().identifier();
        if (key.equals(Identifier.withDefaultNamespace("spawn_eggs"))) {
            ParasiteEntities.EGGS.forEach(egg -> event.accept(egg.get()));
            ParasiteEntities.INFECTED_EGGS.forEach(egg -> event.accept(egg.get()));
        } else if (key.equals(Identifier.withDefaultNamespace("ingredients"))) {
            event.accept(CARNE_PARASITARIA.get());
            event.accept(GLANDULA_ACIDA.get());
            event.accept(QUITINA.get());
            event.accept(NUCLEO_EVOLUTIVO.get());
        } else if (key.equals(Identifier.withDefaultNamespace("food_and_drinks"))) {
            event.accept(VACUNA.get());
        } else if (key.equals(Identifier.withDefaultNamespace("natural_blocks"))) {
            event.accept(BIOMASA_ITEM.get());
        }
    }
}
