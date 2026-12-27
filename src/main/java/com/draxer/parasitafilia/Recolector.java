package com.draxer.parasitafilia;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Recolector: evita a los jugadores, saquea cofres (hasta 3 montones) y lleva el botín al nodo más cercano
 * para alimentarlo (deja los objetos junto al nodo). Si lo matas, suelta lo robado. Fase 2+.
 */
public class Recolector extends Parasite {
    private final List<ItemStack> stolen = new ArrayList<>();
    private BlockPos chest;
    private int searchCooldown;

    @Override protected boolean canRest() { return false; }
    public Recolector(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 8; }

    @Override public int requiredPhase() { return 2; }
    @Override public int killValue() { return 6; }

    @Override protected void addAttackGoals() {
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 10, 1.1, 1.5, t -> !isOneOfThem(t)));
    }

    @Override protected void registerGoals() {
        super.registerGoals();
        targetSelector.removeAllGoals(g -> true);
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || isNoAi()) return;
        if (!stolen.isEmpty()) { deliver(level); return; }
        if (chest == null) {
            if (--searchCooldown > 0) return;
            searchCooldown = 60;
            chest = findChest(level);
            return;
        }
        if (!(level.getBlockEntity(chest) instanceof Container c)) { chest = null; return; }
        if (distanceToSqr(chest.getX() + 0.5, chest.getY(), chest.getZ() + 0.5) > 4) {
            if (tickCount % 20 == 0) getNavigation().moveTo(chest.getX() + 0.5, chest.getY(), chest.getZ() + 0.5, 1.0);
            return;
        }
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) { chest = null; return; }
        for (int i = 0; i < c.getContainerSize() && stolen.size() < 3; i++) {
            var stack = c.getItem(i);
            if (!stack.isEmpty() && random.nextInt(2) == 0) { stolen.add(stack.copy()); c.setItem(i, ItemStack.EMPTY); }
        }
        c.setChanged();
        playSound(SoundEvents.CHEST_OPEN, 0.8f, 0.6f);
        chest = null;
    }

    private BlockPos findChest(ServerLevel level) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        int ox = getBlockX() >> 4, oz = getBlockZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (!level.hasChunk(ox + dx, oz + dz)) continue;
            for (BlockPos p : level.getChunk(ox + dx, oz + dz).getBlockEntitiesPos()) {
                if (!(level.getBlockEntity(p) instanceof Container c) || c.isEmpty()) continue;
                double d = distanceToSqr(p.getX(), p.getY(), p.getZ());
                if (d < 24 * 24 && d < bestD) { bestD = d; best = p.immutable(); }
            }
        }
        return best;
    }

    private void deliver(ServerLevel level) {
        var nodes = level.getEntitiesOfClass(Nodo.class, getBoundingBox().inflate(64));
        if (nodes.isEmpty()) {
            // Sin nodo cerca: esconde el botín y se aleja
            if (tickCount % 40 == 0) getNavigation().moveTo(getX() + random.nextInt(21) - 10, getY(), getZ() + random.nextInt(21) - 10, 1.0);
            return;
        }
        var node = nodes.getFirst();
        if (distanceToSqr(node) > 9) {
            if (tickCount % 20 == 0) getNavigation().moveTo(node, 1.1);
            return;
        }
        for (var stack : stolen) spawnAtLocation(level, stack);
        stolen.clear();
        node.feed();
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, node.getX(), node.getY(1), node.getZ(), 8, 0.5, 0.5, 0.5, 0);
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) for (var stack : stolen) spawnAtLocation(level, stack);
        stolen.clear();
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.store("Stolen", ItemStack.CODEC.listOf(), new ArrayList<>(stolen));
    }

    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        stolen.clear();
        in.read("Stolen", ItemStack.CODEC.listOf()).ifPresent(stolen::addAll);
    }
}
