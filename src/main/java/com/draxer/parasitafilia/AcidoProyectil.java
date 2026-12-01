package com.draxer.parasitafilia;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Ácido del Escupidor: daña, envenena y contagia. */
public class AcidoProyectil extends ThrowableItemProjectile {
    public AcidoProyectil(EntityType<? extends AcidoProyectil> type, Level level) { super(type, level); }
    public AcidoProyectil(LivingEntity owner, ServerLevel level, ItemStack stack) {
        super(ParasiteEntities.ACIDO.get(), owner, level, stack);
    }

    @Override protected Item getDefaultItem() { return Parasitafilia.GLANDULA_ACIDA.get(); }

    @Override protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(level() instanceof ServerLevel server)) return;
        var target = hit.getEntity();
        if (target instanceof Parasite) return;
        target.hurtServer(server, damageSources().mobProjectile(this, getOwner() instanceof LivingEntity l ? l : null), 4);
        if (target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), this);
            Parasitafilia.infect(living, getOwner(), 500, Evolution.phase(server) >= 4 ? 1 : 0);
        }
    }

    @Override protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(), 10, 0.2, 0.2, 0.2, 0.08);
            server.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY(), getZ(), 6, 0.3, 0.2, 0.3, 0.05);
            discard();
        }
    }
}
