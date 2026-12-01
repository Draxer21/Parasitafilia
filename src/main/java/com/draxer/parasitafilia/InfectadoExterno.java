package com.draxer.parasitafilia;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Versión infectada de un mob de OTRO mod: usa el cuerpo real de ese mob (guardado por id) con la infección encima. */
public class InfectadoExterno extends InfectedMob {
    private static final EntityDataAccessor<String> SOURCE = SynchedEntityData.defineId(InfectadoExterno.class, EntityDataSerializers.STRING);

    public InfectadoExterno(EntityType<? extends Monster> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SOURCE, "minecraft:zombie");
    }

    public void setSource(EntityType<?> type) {
        entityData.set(SOURCE, BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        refreshDimensions();
    }

    @Override public EntityType<?> sourceType() {
        var id = Identifier.tryParse(entityData.get(SOURCE));
        return id == null ? net.minecraft.world.entity.EntityTypes.ZOMBIE : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(net.minecraft.world.entity.EntityTypes.ZOMBIE);
    }

    @Override public EntityDimensions getDefaultDimensions(Pose pose) {
        var dims = sourceType().getDimensions();
        return EntityDimensions.scalable(Math.min(4, dims.width()), Math.min(6, dims.height()));
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SOURCE.equals(key)) { refreshDimensions(); renderDummy = null; }
    }

    @Override public Component getName() {
        if (hasCustomName()) return super.getName();
        return Component.translatable("parasitafilia.infected_external", sourceType().getDescription());
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) { super.addAdditionalSaveData(out); out.putString("Source", entityData.get(SOURCE)); }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(SOURCE, in.getStringOr("Source", "minecraft:zombie"));
    }
}
