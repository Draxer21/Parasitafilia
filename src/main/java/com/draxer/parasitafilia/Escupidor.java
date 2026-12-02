package com.draxer.parasitafilia;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Escupidor: mantiene la distancia y lanza ácido contagioso. Aparece desde la fase 2. */
public class Escupidor extends Parasite implements RangedAttackMob {
    public Escupidor(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 12; }

    @Override public int requiredPhase() { return 2; }
    @Override public int killValue() { return 15; }

    @Override protected void addAttackGoals() {
        goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 30, 50, 14f));
    }

    @Override public void performRangedAttack(LivingEntity target, float power) { spit(this, target, 1.3f); }

    /** Forma pura: ráfaga de cuatro escupitajos. */
    @Override protected void pureAbility(ServerLevel level, LivingEntity target) {
        for (int i = 0; i < 4; i++) spit(this, target, 1.2f + i * 0.15f);
    }

    /** Dispara ácido parasitario desde {@code shooter} hacia {@code target}. */
    public static void spit(Parasite shooter, LivingEntity target, float speed) {
        if (!(shooter.level() instanceof ServerLevel server)) return;
        var spit = new AcidoProyectil(shooter, server, new ItemStack(Parasitafilia.GLANDULA_ACIDA.get()));
        double dx = target.getX() - shooter.getX();
        double dy = target.getY(0.4) - spit.getY();
        double dz = target.getZ() - shooter.getZ();
        double arc = Math.sqrt(dx * dx + dz * dz) * 0.18 / speed * 1.3;
        spit.shoot(dx, dy + arc, dz, speed, 6 - server.getDifficulty().getId() * 1.5f);
        server.addFreshEntity(spit);
        shooter.playSound(ParasiteSounds.ESCUPITAJO.get(), 1.0f, 0.6f + shooter.getRandom().nextFloat() * 0.2f);
    }
}
