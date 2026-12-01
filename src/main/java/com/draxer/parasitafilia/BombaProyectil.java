package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;

/** Bomba incendiaria: estalla en llamas (radio 3), quema parásitos y biomasa sin romper bloques. */
public class BombaProyectil extends ThrowableItemProjectile {
    public BombaProyectil(EntityType<? extends BombaProyectil> type, Level level) { super(type, level); }
    public BombaProyectil(LivingEntity owner, ServerLevel level, ItemStack stack) { super(ParasiteEntities.BOMBA.get(), owner, level, stack); }

    @Override protected Item getDefaultItem() { return Parasitafilia.BOMBA_INCENDIARIA.get(); }

    @Override protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) return;
        BlockPos center = BlockPos.containing(hit.getLocation());
        level.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 80, 1.5, 0.6, 1.5, 0.08);
        level.sendParticles(ParticleTypes.LAVA, getX(), getY(), getZ(), 12, 1, 0.3, 1, 0);
        level.playSound(null, center, SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, 1.5f, 0.7f);
        level.playSound(null, center, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.6f, 1.4f);
        for (var target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(3))) {
            target.igniteForSeconds(8);
            target.hurtServer(level, Fuego.source(level, this, getOwner()), target instanceof Parasite ? 8 : 4);
        }
        for (int dx = -3; dx <= 3; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -3; dz <= 3; dz++) {
            BlockPos p = center.offset(dx, dy, dz);
            if (dx * dx + dy * dy + dz * dz > 10) continue;
            Fuego.burnBiomass(level, p);
            if (random.nextInt(4) == 0 && level.getBlockState(p).isAir() && level.getBlockState(p.below()).isSolidRender())
                level.setBlockAndUpdate(p, Blocks.FIRE.defaultBlockState());
        }
        discard();
    }
}
