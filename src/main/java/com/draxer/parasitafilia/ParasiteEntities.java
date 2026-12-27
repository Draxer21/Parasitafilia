package com.draxer.parasitafilia;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ParasiteEntities {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Parasitafilia.MODID);
    static final List<DeferredItem<?>> EGGS = new ArrayList<>();

    public static final DeferredHolder<EntityType<?>, EntityType<Rastrero>> RASTRERO =
        mob("rastrero", Rastrero::new, 0.6f, 0.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Asimilado>> ASIMILADO_HUMANO =
        mob("asimilado_humano", Asimilado::new, 0.6f, 1.95f);
    public static final DeferredHolder<EntityType<?>, EntityType<Asimilado>> ASIMILADO_BESTIA =
        mob("asimilado_bestia", Asimilado::new, 0.9f, 1.1f);
    public static final DeferredHolder<EntityType<?>, EntityType<Escupidor>> ESCUPIDOR =
        mob("escupidor", Escupidor::new, 0.8f, 1.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Bruto>> BRUTO =
        mob("bruto", Bruto::new, 1.4f, 2.6f);

    public static final DeferredHolder<EntityType<?>, EntityType<Nodo>> NODO = mob("nodo", Nodo::new, 1.6f, 1.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Alado>> ALADO = mob("alado", Alado::new, 1.2f, 0.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Emboscador>> EMBOSCADOR = mob("emboscador", Emboscador::new, 1.0f, 0.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<Fusionado>> FUSIONADO = mob("fusionado", Fusionado::new, 1.8f, 2.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Reina>> REINA = mob("reina", Reina::new, 2.6f, 4.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Excavador>> EXCAVADOR = mob("excavador", Excavador::new, 1.0f, 1.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Carronero>> CARRONERO = mob("carronero", Carronero::new, 1.1f, 1.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Recolector>> RECOLECTOR = mob("recolector", Recolector::new, 0.7f, 0.5f);

    public static final DeferredHolder<EntityType<?>, EntityType<CapulloFusion>> CAPULLO = TYPES.register("capullo_fusion", key ->
        EntityType.Builder.<CapulloFusion>of(CapulloFusion::new, MobCategory.MONSTER).sized(1.2f, 1.4f).clientTrackingRange(10)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, key)));
    public static final DeferredHolder<EntityType<?>, EntityType<Reforma>> REFORMA = TYPES.register("reforma", key ->
        EntityType.Builder.<Reforma>of(Reforma::new, MobCategory.MONSTER).sized(1.4f, 1.2f).clientTrackingRange(10)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, key)));
    public static final DeferredHolder<EntityType<?>, EntityType<Gusano>> GUSANO = mob("gusano", Gusano::new, 2.2f, 2.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Leviatan>> LEVIATAN = mob("leviatan", Leviatan::new, 3.2f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<CorazonColmena>> CORAZON = mob("corazon_colmena", CorazonColmena::new, 4.0f, 5.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<InfectadoExterno>> INFECTADO_EXTERNO = TYPES.register("infectado_externo", key ->
        EntityType.Builder.<InfectadoExterno>of(InfectadoExterno::new, MobCategory.MONSTER).sized(0.8f, 1.8f).clientTrackingRange(10)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, key)));

    public static final DeferredHolder<EntityType<?>, EntityType<BombaProyectil>> BOMBA = TYPES.register("bomba", key ->
        EntityType.Builder.<BombaProyectil>of(BombaProyectil::new, MobCategory.MISC).sized(0.3f, 0.3f)
            .clientTrackingRange(6).updateInterval(10).build(ResourceKey.create(Registries.ENTITY_TYPE, key)));

    /** Miembro cortado: solo existe en los clientes. */
    public static final DeferredHolder<EntityType<?>, EntityType<Miembro>> MIEMBRO = TYPES.register("miembro", key ->
        EntityType.Builder.<Miembro>of(Miembro::new, MobCategory.MISC).sized(0.3f, 0.2f).noSave().noSummon()
            .build(ResourceKey.create(Registries.ENTITY_TYPE, key)));
    public static final DeferredHolder<EntityType<?>, EntityType<EsferaInfeccion>> ESFERA = TYPES.register("esfera_infeccion", key ->
        EntityType.Builder.<EsferaInfeccion>of(EsferaInfeccion::new, MobCategory.MISC).sized(1.0f, 1.0f)
            .clientTrackingRange(10).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, key)));
    public static final DeferredHolder<EntityType<?>, EntityType<AcidoProyectil>> ACIDO = TYPES.register("acido", key ->
        EntityType.Builder.<AcidoProyectil>of(AcidoProyectil::new, MobCategory.MISC).sized(0.3f, 0.3f)
            .clientTrackingRange(6).updateInterval(10).build(ResourceKey.create(Registries.ENTITY_TYPE, key)));

    /** Versiones infectadas de los mobs vanilla: id vanilla → tipo "infectado_<id>". */
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<InfectedMob>>> INFECTED = new LinkedHashMap<>();
    static final List<DeferredItem<?>> INFECTED_EGGS = new ArrayList<>();
    private static Map<EntityType<?>, String> sourceIds;

    static {
        for (String id : InfectedRoster.MOBS.keySet()) {
            EntityType<?> vanilla = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(id));
            // El creeper infectado es un zancudo de más de cinco bloques
            var dims = id.equals("creeper") ? net.minecraft.world.entity.EntityDimensions.scalable(2.0f, 5.4f).withEyeHeight(4.6f) : vanilla.getDimensions();
            boolean boss = InfectedRoster.has(id, InfectedRoster.BOSS);
            EntityType.EntityFactory<InfectedMob> factory = boss ? InfectedBoss::new : InfectedMob::new;
            var holder = TYPES.register("infectado_" + id, key -> {
                var builder = EntityType.Builder.of(factory, MobCategory.MONSTER)
                    .sized(dims.width(), dims.height()).eyeHeight(dims.eyeHeight())
                    .clientTrackingRange(boss ? 16 : 10);
                if (vanilla.fireImmune()) builder = builder.fireImmune();
                return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, key));
            });
            INFECTED.put(id, holder);
            INFECTED_EGGS.add(Parasitafilia.ITEMS.registerItem("infectado_" + id + "_spawn_egg", SpawnEggItem::new, p -> p.spawnEgg(holder.get())));
        }
    }

    /** id vanilla del que proviene un tipo infectado ("" si no es infectado). */
    public static String sourceId(EntityType<?> type) {
        if (sourceIds == null) {
            var map = new HashMap<EntityType<?>, String>();
            INFECTED.forEach((id, holder) -> map.put(holder.get(), id));
            sourceIds = map;
        }
        return sourceIds.getOrDefault(type, "");
    }

    public static EntityType<?> sourceType(EntityType<?> infected) {
        return BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(sourceId(infected)));
    }

    /** Tipo infectado para una víctima vanilla, o null si no tiene. */
    public static EntityType<InfectedMob> infectedFor(EntityType<?> victim) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(victim);
        if (!key.getNamespace().equals("minecraft")) return null;
        var holder = INFECTED.get(key.getPath());
        return holder == null ? null : holder.get();
    }

    private static <T extends Parasite> DeferredHolder<EntityType<?>, EntityType<T>> mob(String id, EntityType.EntityFactory<T> factory, float w, float h) {
        var holder = TYPES.register(id, key -> EntityType.Builder.of(factory, MobCategory.MONSTER)
            .sized(w, h).clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, key)));
        EGGS.add(Parasitafilia.ITEMS.registerItem(id + "_spawn_egg", SpawnEggItem::new, p -> p.spawnEgg(holder.get())));
        return holder;
    }

    /** Fase mínima de aparición natural por tipo. */
    public static int requiredPhase(EntityType<?> type) {
        if (type == RASTRERO.get()) return 0;
        if (type == ASIMILADO_HUMANO.get() || type == ASIMILADO_BESTIA.get()) return 1;
        if (type == ESCUPIDOR.get()) return 2;
        if (type == BRUTO.get() || type == FUSIONADO.get()) return 3;
        if (type == EMBOSCADOR.get()) return 1;
        if (type == RECOLECTOR.get() || type == CARRONERO.get()) return 2;
        if (type == EXCAVADOR.get()) return 3;
        if (type == ALADO.get()) return 2;
        if (type == NODO.get() || type == REINA.get() || type == GUSANO.get() || type == LEVIATAN.get()
            || type == CORAZON.get() || type == INFECTADO_EXTERNO.get() || type == CAPULLO.get() || type == REFORMA.get()) return 99;
        String src = sourceId(type);
        if (!src.isEmpty()) return InfectedRoster.requiredPhase(src);
        return 0;
    }

    static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener(ParasiteEntities::attributes);
        bus.addListener(ParasiteEntities::placements);
    }

    private static AttributeSupplier stats(double health, double speed, double damage, double armor, double follow, double knockbackRes) {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed)
            .add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.ARMOR, armor)
            .add(Attributes.FOLLOW_RANGE, follow).add(Attributes.KNOCKBACK_RESISTANCE, knockbackRes).build();
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(RASTRERO.get(), stats(10, 0.34, 3, 2, 24, 0));
        event.put(ASIMILADO_HUMANO.get(), stats(26, 0.25, 5, 4, 32, 0.2));
        event.put(ASIMILADO_BESTIA.get(), stats(20, 0.32, 4, 3, 32, 0.1));
        event.put(ESCUPIDOR.get(), stats(18, 0.26, 2, 2, 40, 0));
        event.put(BRUTO.get(), stats(80, 0.27, 12, 8, 40, 0.8));
        event.put(NODO.get(), stats(150, 0, 0, 8, 24, 1.0));
        event.put(ALADO.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.3)
            .add(Attributes.FLYING_SPEED, 0.7).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 40).build());
        event.put(EMBOSCADOR.get(), stats(22, 0.3, 7, 4, 24, 0.3));
        event.put(FUSIONADO.get(), stats(120, 0.22, 14, 10, 40, 0.9));
        event.put(EXCAVADOR.get(), stats(40, 0.28, 8, 6, 40, 0.5));
        event.put(CARRONERO.get(), stats(36, 0.2, 0, 3, 24, 0.4));
        event.put(RECOLECTOR.get(), stats(14, 0.38, 2, 1, 24, 0));
        event.put(REINA.get(), stats(1000, 0.24, 20, 14, 64, 1.0));
        event.put(GUSANO.get(), stats(400, 0.3, 14, 10, 48, 1.0));
        event.put(CAPULLO.get(), stats(40, 0, 0, 4, 16, 1.0));
        event.put(REFORMA.get(), stats(55, 0.16, 0, 4, 16, 1.0));
        event.put(LEVIATAN.get(), stats(500, 1.2, 16, 10, 48, 1.0));
        event.put(CORAZON.get(), stats(2000, 0, 18, 16, 48, 1.0));
        event.put(INFECTADO_EXTERNO.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.26)
            .add(Attributes.FLYING_SPEED, 0.5).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.ARMOR, 3)
            .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.2).build());
        INFECTED.forEach((id, holder) -> event.put(holder.get(), infectedStats(id)));
    }

    /** Atributos del infectado: los del mob original, reforzados por el parásito. */
    @SuppressWarnings("unchecked")
    private static AttributeSupplier infectedStats(String id) {
        var vanillaType = (EntityType<? extends LivingEntity>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(id));
        AttributeSupplier base = DefaultAttributes.hasSupplier(vanillaType) ? DefaultAttributes.getSupplier(vanillaType) : null;
        double health = base != null && base.hasAttribute(Attributes.MAX_HEALTH) ? base.getBaseValue(Attributes.MAX_HEALTH) : 20;
        health = Math.max(8, health * 1.5);
        if (id.equals("ender_dragon")) health = 600;
        if (id.equals("wither")) health = 450;
        double speed = base != null && base.hasAttribute(Attributes.MOVEMENT_SPEED) ? base.getBaseValue(Attributes.MOVEMENT_SPEED) : 0.25;
        speed = Math.max(0.2, Math.min(0.4, speed * 1.1));
        double damage = base != null && base.hasAttribute(Attributes.ATTACK_DAMAGE) ? base.getBaseValue(Attributes.ATTACK_DAMAGE) * 1.25 : 2 + health / 12;
        damage = Math.max(2, Math.min(InfectedRoster.has(id, InfectedRoster.BOSS) ? 18 : 15, damage));
        double armor = (base != null && base.hasAttribute(Attributes.ARMOR) ? base.getBaseValue(Attributes.ARMOR) : 0) + 2;
        boolean tank = InfectedRoster.has(id, InfectedRoster.TANK) || InfectedRoster.has(id, InfectedRoster.BOSS);
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed)
            .add(Attributes.FLYING_SPEED, InfectedRoster.has(id, InfectedRoster.BOSS) ? 0.8 : 0.6)
            .add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.ARMOR, armor)
            .add(Attributes.FOLLOW_RANGE, InfectedRoster.has(id, InfectedRoster.BOSS) ? 64 : 32)
            .add(Attributes.KNOCKBACK_RESISTANCE, tank ? 0.8 : 0).build();
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        place(event, RASTRERO.get());
        place(event, ASIMILADO_HUMANO.get());
        place(event, ASIMILADO_BESTIA.get());
        place(event, ESCUPIDOR.get());
        place(event, BRUTO.get());
        place(event, EMBOSCADOR.get());
        place(event, FUSIONADO.get());
        place(event, EXCAVADOR.get());
        place(event, RECOLECTOR.get());
        place(event, CARRONERO.get());
        place(event, ALADO.get(), SpawnPlacementTypes.NO_RESTRICTIONS);
        INFECTED.forEach((id, holder) -> {
            SpawnPlacementType where = InfectedRoster.has(id, InfectedRoster.SWIM) ? SpawnPlacementTypes.IN_WATER
                : InfectedRoster.has(id, InfectedRoster.FLY) ? SpawnPlacementTypes.NO_RESTRICTIONS : SpawnPlacementTypes.ON_GROUND;
            place(event, holder.get(), where);
        });
    }

    private static <T extends Monster> void place(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        place(event, type, SpawnPlacementTypes.ON_GROUND);
    }

    private static <T extends Monster> void place(RegisterSpawnPlacementsEvent event, EntityType<T> type, SpawnPlacementType where) {
        event.register(type, where, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Parasite::checkSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ParasiteEntities() {}
}
