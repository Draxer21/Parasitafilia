package com.draxer.parasitafilia;

import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Profesión "Cazador de parásitos": su puesto de trabajo es el Laboratorio. Comercios en data/parasitafilia/villager_trade. */
public final class Cazador {
    private static final DeferredRegister<PoiType> POI = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Parasitafilia.MODID);
    private static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, Parasitafilia.MODID);

    public static final DeferredHolder<PoiType, PoiType> LABORATORIO_POI = POI.register("laboratorio",
        () -> new PoiType(ImmutableSet.copyOf(Parasitafilia.LABORATORIO.get().getStateDefinition().getPossibleStates()), 1, 1));

    public static final DeferredHolder<VillagerProfession, VillagerProfession> CAZADOR = PROFESSIONS.register("cazador", () -> {
        var trades = new Int2ObjectOpenHashMap<ResourceKey<net.minecraft.world.item.trading.TradeSet>>();
        for (int lvl = 1; lvl <= 5; lvl++)
            trades.put(lvl, ResourceKey.create(Registries.TRADE_SET, Parasitafilia.id("cazador/level_" + lvl)));
        return new VillagerProfession(Component.translatable("entity.parasitafilia.villager.cazador"),
            holder -> holder.is(LABORATORIO_POI.getKey()), holder -> holder.is(LABORATORIO_POI.getKey()),
            ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_CLERIC, trades);
    });

    static void register(IEventBus bus) {
        POI.register(bus);
        PROFESSIONS.register(bus);
    }

    private Cazador() {}
}
