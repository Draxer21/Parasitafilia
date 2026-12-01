package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;

/** Utilidades del fuego antiparasitario (lanzallamas y bombas). */
final class Fuego {
    static DamageSource source(ServerLevel level, Entity direct, Entity owner) {
        var type = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.IN_FIRE);
        return new DamageSource(type, direct, owner);
    }

    /** Quema la biomasa: vuelve a tierra. */
    static void burnBiomass(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).is(Parasitafilia.BIOMASA.get())) {
            level.setBlockAndUpdate(pos, Blocks.COARSE_DIRT.defaultBlockState());
            if (level.getBlockState(pos.above()).isAir()) level.setBlockAndUpdate(pos.above(), Blocks.FIRE.defaultBlockState());
        }
    }

    private Fuego() {}
}
