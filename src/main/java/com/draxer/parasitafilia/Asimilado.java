package com.draxer.parasitafilia;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Asimilado: cuerpo de un jugador (humanoide) o de un mob genérico (bestia) controlado por el parásito.
 * Si viene de un jugador, se dibuja con el modelo y la skin de ese jugador (vía un Maniquí "doble" en el cliente),
 * con su equipo puesto y la infección encima.
 */
public class Asimilado extends Parasite {
    private static final EntityDataAccessor<Boolean> HAS_OWNER = SynchedEntityData.defineId(Asimilado.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ResolvableProfile> OWNER = SynchedEntityData.defineId(Asimilado.class, EntityDataSerializers.RESOLVABLE_PROFILE);

    public Asimilado(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 10; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HAS_OWNER, false);
        builder.define(OWNER, Mannequin.DEFAULT_PROFILE);
    }

    public boolean isBeast() { return getType() == ParasiteEntities.ASIMILADO_BESTIA.get(); }
    public boolean hasOwner() { return entityData.get(HAS_OWNER); }
    public ResolvableProfile owner() { return entityData.get(OWNER); }

    /** Guarda el perfil del jugador asimilado (para dibujar su skin). */
    public void setOwner(ServerPlayer player) {
        var server = player.level().getServer();
        ResolvableProfile profile = server != null && server.usesAuthentication()
            ? ResolvableProfile.createResolved(player.getGameProfile())
            : ResolvableProfile.createUnresolved(player.getName().getString());
        entityData.set(OWNER, profile);
        entityData.set(HAS_OWNER, true);
    }

    @Override public int requiredPhase() { return 1; }
    @Override public int killValue() { return 12; }
    @Override protected boolean canMutate() { return !isBeast(); }
    @Override protected boolean canRoot() { return true; }

    /** Forma pura: salta sobre su presa y se regenera. */
    @Override protected void pureAbility(net.minecraft.server.level.ServerLevel level, LivingEntity target) {
        var dir = target.position().subtract(position()).normalize();
        setDeltaMovement(dir.x * 0.9, 0.55, dir.z * 0.9);
        heal(6);
    }

    // ---- Doble de jugador (solo cliente) ----
    public @Nullable Mannequin renderDummy;
    private boolean dummyTickFails;

    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide() && hasOwner()) tickDummy();
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (OWNER.equals(key) && renderDummy != null) renderDummy.setComponent(DataComponents.PROFILE, owner());
    }

    private void tickDummy() {
        if (renderDummy == null) {
            Entity created = EntityTypes.MANNEQUIN.create(level(), EntitySpawnReason.LOAD);
            if (!(created instanceof Mannequin m)) return;
            m.setId(getId());
            m.setComponent(DataComponents.PROFILE, owner());
            m.setPos(getX(), getY(), getZ());
            m.setOldPosAndRot();
            renderDummy = m;
        }
        Mannequin d = renderDummy;
        d.setOldPosAndRot();
        sync(d);
        float walkBefore = d.walkAnimation.position();
        if (!dummyTickFails) {
            try { d.tick(); } catch (Throwable t) { dummyTickFails = true; }
        }
        sync(d);
        if (d.walkAnimation.position() == walkBefore) d.calculateEntityAnimation(false);
    }

    private void sync(Mannequin d) {
        d.setPos(getX(), getY(), getZ());
        d.setYRot(getYRot());
        d.setXRot(getXRot());
        d.yRotO = yRotO;
        d.xRotO = xRotO;
        d.tickCount = tickCount;
        d.setOnGround(onGround());
        d.yBodyRotO = yBodyRotO;
        d.yBodyRot = yBodyRot;
        d.yHeadRotO = yHeadRotO;
        d.yHeadRot = yHeadRot;
        d.hurtTime = hurtTime;
        d.hurtDuration = hurtDuration;
        d.deathTime = deathTime;
        d.oAttackAnim = oAttackAnim;
        d.attackAnim = attackAnim;
        d.swinging = swinging;
        d.swingTime = swingTime;
        d.setShiftKeyDown(false);
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            var mine = getItemBySlot(slot);
            if (!net.minecraft.world.item.ItemStack.matches(mine, d.getItemBySlot(slot))) d.setItemSlot(slot, mine.copy());
        }
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (hasOwner()) out.store("Owner", ResolvableProfile.CODEC, owner());
    }

    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        in.read("Owner", ResolvableProfile.CODEC).ifPresent(p -> {
            entityData.set(OWNER, p);
            entityData.set(HAS_OWNER, true);
        });
    }

    @Override protected SoundEvent getAmbientSound() { return isBeast() ? SoundEvents.HOGLIN_ANGRY : SoundEvents.ZOMBIE_VILLAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return isBeast() ? SoundEvents.HOGLIN_HURT : SoundEvents.ZOMBIE_VILLAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return isBeast() ? SoundEvents.HOGLIN_DEATH : SoundEvents.ZOMBIE_VILLAGER_DEATH; }
}
