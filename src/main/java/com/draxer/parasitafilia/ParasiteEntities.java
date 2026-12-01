package com.draxer.parasitafilia;

import java.util.ArrayList;
import java.util.List;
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

    public static final DeferredHolder<EntityType<?>, EntityType<AcidoProyectil>> ACIDO = TYPES.register("acido", key ->
        EntityType.Builder.<AcidoProyectil>of(AcidoProyectil::new, MobCategory.MISC).sized(0.3f, 0.3f)
            .clientTrackingRange(6).updateInterval(10).build(ResourceKey.create(Registries.ENTITY_TYPE, key)));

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
        if (type == BRUTO.get()) return 3;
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
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        place(event, RASTRERO.get());
        place(event, ASIMILADO_HUMANO.get());
        place(event, ASIMILADO_BESTIA.get());
        place(event, ESCUPIDOR.get());
        place(event, BRUTO.get());
    }

    private static <T extends Monster> void place(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Parasite::checkSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ParasiteEntities() {}
}
