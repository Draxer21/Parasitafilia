package com.draxer.parasitafilia;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredBlock;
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
    public static final DeferredHolder<MobEffect, MobEffect> SIN_OLOR = EFFECTS.register("sin_olor", Capturas.SinOlor::new);

    public static final DeferredItem<Item> CARNE_PARASITARIA = ITEMS.registerSimpleItem("carne_parasitaria",
        p -> p.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.2f).build()));
    public static final DeferredItem<Item> GLANDULA_ACIDA = ITEMS.registerSimpleItem("glandula_acida");
    public static final DeferredItem<Item> ESFERA_INFECCION = ITEMS.registerSimpleItem("esfera_infeccion");
    public static final DeferredItem<Item> QUITINA = ITEMS.registerSimpleItem("quitina");
    public static final DeferredItem<Item> NUCLEO_EVOLUTIVO = ITEMS.registerSimpleItem("nucleo_evolutivo");
    public static final DeferredItem<Item> VACUNA = ITEMS.registerItem("vacuna", VacunaItem::new, p -> p.stacksTo(16));
    public static final DeferredItem<Item> VACUNA_II = ITEMS.registerItem("vacuna_ii", p -> new VacunaItem(p, 2), p -> p.stacksTo(16));
    public static final DeferredItem<Item> VACUNA_III = ITEMS.registerItem("vacuna_iii", p -> new VacunaItem(p, 3), p -> p.stacksTo(16));
    public static final DeferredItem<Item> MUESTRA = ITEMS.registerSimpleItem("muestra_parasitaria");
    public static final DeferredItem<Item> CORAZON_REINA = ITEMS.registerItem("corazon_reina", Colmena.CorazonReinaItem::new, p -> p.stacksTo(1).fireResistant());
    public static final DeferredItem<Item> BESTIARIO = ITEMS.registerItem("bestiario", HerramientasItems.Bestiario::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> MAPA_INFECCION = ITEMS.registerItem("mapa_infeccion", HerramientasItems.Mapa::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> ORGANO = ITEMS.registerItem("organo_simbionte", SimbionteHabilidades.Organo::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> LANZALLAMAS = ITEMS.registerItem("lanzallamas", LanzallamasItem::new,
        p -> p.durability(320).repairable(Items.BLAZE_POWDER));
    public static final DeferredItem<Item> BOMBA_INCENDIARIA = ITEMS.registerItem("bomba_incendiaria", BombaItem::new, p -> p.stacksTo(16));
    public static final DeferredItem<Item> FRASCO = ITEMS.registerItem("frasco_captura", Capturas.Frasco::new, p -> p.stacksTo(16));
    public static final DeferredItem<Item> FRASCO_LLENO = ITEMS.registerItem("frasco_rastrero", Capturas.FrascoLleno::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> NEUTRALIZADOR = ITEMS.registerItem("neutralizador_olor", Capturas.Neutralizador::new, p -> p.stacksTo(16));
    public static final DeferredItem<Item> ESCANER = ITEMS.registerItem("escaner_campo", Capturas.Escaner::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> DIARIO = ITEMS.registerItem("diario_brote", Diario.Libro::new, p -> p.stacksTo(1));

    // ---- Equipo de quitina ----
    private static final TagKey<Item> REPARA_QUITINA = TagKey.create(Registries.ITEM, id("repara_quitina"));
    private static final ToolMaterial QUITINA_TOOL = new ToolMaterial(ToolMaterial.IRON.incorrectBlocksForDrops(), 420, 6.5f, 2.5f, 14, REPARA_QUITINA);
    private static final ArmorMaterial QUITINA_ARMOR = new ArmorMaterial(22, Map.of(ArmorType.BOOTS, 2, ArmorType.LEGGINGS, 5,
        ArmorType.CHESTPLATE, 6, ArmorType.HELMET, 2), 14, SoundEvents.ARMOR_EQUIP_TURTLE, 1, 0.05f, REPARA_QUITINA,
        ResourceKey.create(EquipmentAssets.ROOT_ID, id("quitina")));
    private static final ArmorMaterial VISOR_ARMOR = new ArmorMaterial(12, Map.of(ArmorType.BOOTS, 1, ArmorType.LEGGINGS, 1,
        ArmorType.CHESTPLATE, 1, ArmorType.HELMET, 1), 10, SoundEvents.ARMOR_EQUIP_TURTLE, 0, 0, REPARA_QUITINA,
        ResourceKey.create(EquipmentAssets.ROOT_ID, id("visor")));
    /** Visor de colmena: muestra los parásitos cercanos con contorno rojo a través de las paredes. */
    public static final DeferredItem<Item> VISOR = ITEMS.registerSimpleItem("visor_colmena", p -> p.humanoidArmor(VISOR_ARMOR, ArmorType.HELMET));
    public static final DeferredItem<Item> ESPADA_QUITINA = ITEMS.registerSimpleItem("espada_quitina", p -> p.sword(QUITINA_TOOL, 3, -2.4f));
    public static final DeferredItem<Item> HACHA_QUITINA = ITEMS.registerItem("hacha_quitina", p -> new AxeItem(QUITINA_TOOL, 5.5f, -3.0f, p));
    public static final DeferredItem<Item> CASCO_QUITINA = ITEMS.registerSimpleItem("casco_quitina", p -> p.humanoidArmor(QUITINA_ARMOR, ArmorType.HELMET));
    public static final DeferredItem<Item> PETO_QUITINA = ITEMS.registerSimpleItem("peto_quitina", p -> p.humanoidArmor(QUITINA_ARMOR, ArmorType.CHESTPLATE));
    public static final DeferredItem<Item> GREBAS_QUITINA = ITEMS.registerSimpleItem("grebas_quitina", p -> p.humanoidArmor(QUITINA_ARMOR, ArmorType.LEGGINGS));
    public static final DeferredItem<Item> BOTAS_QUITINA = ITEMS.registerSimpleItem("botas_quitina", p -> p.humanoidArmor(QUITINA_ARMOR, ArmorType.BOOTS));

    public static final DeferredHolder<Block, BiomasaBlock> BIOMASA = BLOCKS.registerBlock("biomasa",
        BiomasaBlock::new, p -> p.mapColor(MapColor.COLOR_RED).strength(0.8f).sound(SoundType.SLIME_BLOCK).randomTicks());
    public static final DeferredItem<?> BIOMASA_ITEM = ITEMS.registerSimpleBlockItem(BIOMASA);
    public static final DeferredBlock<Block> TENDONES = BLOCKS.registerSimpleBlock("tendones",
        p -> p.mapColor(MapColor.COLOR_RED).strength(1.2f).sound(SoundType.HONEY_BLOCK));
    public static final DeferredBlock<ColmenaBlocks.Ojo> OJO = BLOCKS.registerBlock("ojo_colmena", ColmenaBlocks.Ojo::new,
        p -> p.mapColor(MapColor.COLOR_YELLOW).strength(1.0f).sound(SoundType.SLIME_BLOCK).lightLevel(s -> 6));
    public static final DeferredBlock<ColmenaBlocks.Saco> SACO = BLOCKS.registerBlock("saco_esporas", ColmenaBlocks.Saco::new,
        p -> p.mapColor(MapColor.COLOR_LIGHT_GREEN).strength(0.4f).sound(SoundType.SLIME_BLOCK));
    public static final DeferredItem<?> TENDONES_ITEM = ITEMS.registerSimpleBlockItem(TENDONES);
    public static final DeferredItem<?> OJO_ITEM = ITEMS.registerSimpleBlockItem(OJO);
    public static final DeferredItem<?> SACO_ITEM = ITEMS.registerSimpleBlockItem(SACO);
    public static final DeferredBlock<Restos.Bloque> RESTOS = BLOCKS.registerBlock("restos", Restos.Bloque::new,
        p -> p.mapColor(MapColor.COLOR_RED).strength(0.1f).sound(SoundType.SLIME_BLOCK).noOcclusion().randomTicks().replaceable().noLootTable());
    public static final DeferredBlock<Focos.Bloque> FOCO = BLOCKS.registerBlock("foco_colmena", Focos.Bloque::new,
        p -> p.mapColor(MapColor.COLOR_RED).strength(20f, 1200f).sound(SoundType.SCULK_CATALYST).lightLevel(s -> 9).requiresCorrectToolForDrops());
    public static final DeferredItem<?> FOCO_ITEM = ITEMS.registerSimpleBlockItem(FOCO);
    public static final DeferredBlock<Colmena.Portal> PORTAL = BLOCKS.registerBlock("portal_carne", Colmena.Portal::new,
        p -> p.mapColor(MapColor.COLOR_RED).strength(-1f, 3600000f).sound(SoundType.SLIME_BLOCK).lightLevel(s -> 11).noLootTable());
    public static final DeferredBlock<SensorBlock> SENSOR = BLOCKS.registerBlock("sensor_infeccion", SensorBlock::new,
        p -> p.mapColor(MapColor.COLOR_GRAY).strength(2f).sound(SoundType.COPPER));
    public static final DeferredBlock<PurificadorBlock> PURIFICADOR = BLOCKS.registerBlock("purificador", PurificadorBlock::new,
        p -> p.mapColor(MapColor.QUARTZ).strength(3f).sound(SoundType.METAL).lightLevel(s -> 10));
    public static final DeferredBlock<LaboratorioBlock> LABORATORIO = BLOCKS.registerBlock("laboratorio", LaboratorioBlock::new,
        p -> p.mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD));
    public static final DeferredBlock<Defensas.Torreta> TORRETA = BLOCKS.registerBlock("torreta", Defensas.Torreta::new,
        p -> p.mapColor(MapColor.METAL).strength(4f).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Defensas.Muro> MURO = BLOCKS.registerBlock("muro_contencion", Defensas.Muro::new,
        p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY).strength(25f, 1200f).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredBlock<Defensas.Trampa> TRAMPA = BLOCKS.registerBlock("trampa_acido", Defensas.Trampa::new,
        p -> p.mapColor(MapColor.COLOR_LIGHT_GREEN).strength(1f).sound(SoundType.METAL).noOcclusion());
    public static final DeferredItem<?> TORRETA_ITEM = ITEMS.registerSimpleBlockItem(TORRETA);
    public static final DeferredItem<?> MURO_ITEM = ITEMS.registerSimpleBlockItem(MURO);
    public static final DeferredItem<?> TRAMPA_ITEM = ITEMS.registerSimpleBlockItem(TRAMPA);
    public static final DeferredItem<?> SENSOR_ITEM = ITEMS.registerSimpleBlockItem(SENSOR);
    public static final DeferredItem<?> PURIFICADOR_ITEM = ITEMS.registerSimpleBlockItem(PURIFICADOR);
    public static final DeferredBlock<GranPurificador> GRAN_PURIFICADOR = BLOCKS.registerBlock("gran_purificador", GranPurificador::new,
        p -> p.mapColor(MapColor.QUARTZ).strength(5f, 1200f).sound(SoundType.METAL).lightLevel(s -> 15).requiresCorrectToolForDrops());
    public static final DeferredItem<?> GRAN_PURIFICADOR_ITEM = ITEMS.registerSimpleBlockItem(GRAN_PURIFICADOR);
    public static final DeferredItem<Regulador.ReguladorItem> REGULADOR = ITEMS.registerItem("regulador", Regulador.ReguladorItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<?> LABORATORIO_ITEM = ITEMS.registerSimpleBlockItem(LABORATORIO);
    public static final DeferredBlock<Dispersor> DISPERSOR = BLOCKS.registerBlock("dispersor", Dispersor::new,
        p -> p.mapColor(MapColor.COLOR_CYAN).strength(5f, 1200f).sound(SoundType.METAL).requiresCorrectToolForDrops().lightLevel(s -> s.getValue(Dispersor.ACTIVE) ? 15 : 4));
    public static final DeferredItem<?> DISPERSOR_ITEM = ITEMS.registerSimpleBlockItem(DISPERSOR);

    public Parasitafilia(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        ParasiteEntities.register(bus);
        Estructuras.register(bus);
        ParasiteSounds.register(bus);
        Cazador.register(bus);
        Red.register(bus);
        Cortes.register(bus);
        EFFECTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(Parasitafilia::creative);
        NeoForge.EVENT_BUS.register(InfectionEvents.class);
        NeoForge.EVENT_BUS.register(SelfTest.class);
        NeoForge.EVENT_BUS.register(Galeria.class);
        NeoForge.EVENT_BUS.register(Simbiosis.class);
        NeoForge.EVENT_BUS.register(Logros.class);
        NeoForge.EVENT_BUS.register(Comandos.class);
        NeoForge.EVENT_BUS.register(Mundo.class);
        NeoForge.EVENT_BUS.register(Rendimiento.class);
        NeoForge.EVENT_BUS.register(Cortes.class);
        NeoForge.EVENT_BUS.register(Banco.class);
        NeoForge.EVENT_BUS.register(Asedios.class);
        NeoForge.EVENT_BUS.register(SimbionteHabilidades.class);
        NeoForge.EVENT_BUS.register(Regulador.class);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    /** Aplica o refuerza el Contagio en una víctima. */
    public static void infect(net.minecraft.world.entity.LivingEntity victim, net.minecraft.world.entity.Entity source, int ticks, int amplifier) {
        if (victim instanceof Parasite) return;
        if (Config.dimensionBlocked(victim.level()) || Regulador.dormant(victim.level())) return;
        double scale = Regulador.contagion(victim.level());
        if (scale <= 0) return;
        ticks = (int) Math.round(ticks * scale);
        if (victim instanceof net.minecraft.world.entity.player.Player player) {
            if (Simbiosis.is(player)) return;
            if (player.getPersistentData().getLongOr("parasitafilia_inmune", 0L) > victim.level().getGameTime()) return;
            int[] adj = Research.adjustInfection(player, ticks, amplifier);
            ticks = adj[0];
            amplifier = adj[1];
        }
        ticks = Encantos.asepsia(victim, ticks);
        if (ticks < 0) return;
        var current = victim.getEffect(CONTAGIO);
        int cap = victim instanceof net.minecraft.world.entity.player.Player pl && Research.tier(pl) >= 4 ? 2 : 4;
        int amp = current == null ? amplifier : Math.min(cap, Math.max(amplifier, current.getAmplifier() + (victim.getRandom().nextInt(4) == 0 ? 1 : 0)));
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
            event.accept(MUESTRA.get());
            event.accept(CORAZON_REINA.get());
        } else if (key.equals(Identifier.withDefaultNamespace("food_and_drinks"))) {
            event.accept(VACUNA.get());
            event.accept(VACUNA_II.get());
            event.accept(VACUNA_III.get());
            event.accept(BESTIARIO.get());
            event.accept(MAPA_INFECCION.get());
            event.accept(FRASCO.get());
            event.accept(FRASCO_LLENO.get());
            event.accept(NEUTRALIZADOR.get());
            event.accept(ESCANER.get());
            event.accept(VISOR.get());
            event.accept(DIARIO.get());
        } else if (key.equals(Identifier.withDefaultNamespace("natural_blocks"))) {
            event.accept(BIOMASA_ITEM.get());
            event.accept(TENDONES_ITEM.get());
            event.accept(OJO_ITEM.get());
            event.accept(SACO_ITEM.get());
        } else if (key.equals(Identifier.withDefaultNamespace("combat"))) {
            for (var item : new DeferredItem<?>[]{ESPADA_QUITINA, HACHA_QUITINA, CASCO_QUITINA, PETO_QUITINA, GREBAS_QUITINA, BOTAS_QUITINA, LANZALLAMAS, BOMBA_INCENDIARIA})
                event.accept(item.get());
        } else if (key.equals(Identifier.withDefaultNamespace("functional_blocks"))) {
            event.accept(LABORATORIO_ITEM.get());
            event.accept(PURIFICADOR_ITEM.get());
            event.accept(GRAN_PURIFICADOR_ITEM.get());
            event.accept(REGULADOR.get());
            event.accept(TORRETA_ITEM.get());
            event.accept(MURO_ITEM.get());
            event.accept(TRAMPA_ITEM.get());
            event.accept(DISPERSOR_ITEM.get());
            event.accept(FOCO_ITEM.get());
        } else if (key.equals(Identifier.withDefaultNamespace("redstone_blocks"))) {
            event.accept(SENSOR_ITEM.get());
        }
    }
}
