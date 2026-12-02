package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Excavador: parásito con garras que abre paso rompiendo bloques (dureza menor a 5) cuando no puede llegar a su presa.
 * No rompe obsidiana, roca madre ni muros de contención. Respeta la regla mobGriefing. Fase 3+ y en asedios.
 */
public class Excavador extends Parasite {
    private int digCooldown;

    public Excavador(EntityType<? extends Monster> type, Level level) { super(type, level); xpReward = 12; }

    @Override public int requiredPhase() { return 3; }
    @Override public int killValue() { return 12; }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || getTarget() == null || isNoAi()) return;
        if (--digCooldown > 0) return;
        digCooldown = 12;
        var target = getTarget();
        boolean stuck = getNavigation().isDone() || getNavigation().getPath() == null || !getNavigation().getPath().canReach();
        if (!stuck || distanceToSqr(target) < 4 || !level.getGameRules().get(GameRules.MOB_GRIEFING)) return;
        var dir = target.position().subtract(position());
        var horiz = net.minecraft.core.Direction.getApproximateNearest(dir.x, 0, dir.z);
        BlockPos front = blockPosition().relative(horiz);
        if (dir.y > 1.5) front = blockPosition().above(2);
        else if (dir.y < -1.5) front = blockPosition().below();
        boolean dug = dig(level, front) | dig(level, front.above());
        if (dug) {
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            getNavigation().moveTo(target, 1.1);
        }
    }

    private boolean dig(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || hardness >= 5 || state.is(Blocks.OBSIDIAN) || state.is(BlockTags.WITHER_IMMUNE)
            || state.is(Parasitafilia.MURO.get()) || state.is(Parasitafilia.PORTAL.get())) return false;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.1);
        return level.destroyBlock(pos, true, this);
    }

    @Override protected SoundEvent getAmbientSound() { return ParasiteSounds.CHIRRIDO.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SILVERFISH_DEATH; }
    @Override public float getVoicePitch() { return 0.6f; }
}
