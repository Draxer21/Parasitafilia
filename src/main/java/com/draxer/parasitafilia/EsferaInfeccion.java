package com.draxer.parasitafilia;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Esfera de infección de la cabeza derecha de la Hydra: lenta, persigue un poco al jugador y al reventar
 * deja una nube de Contagio y suelta Rastreros. Se puede derribar a golpes o flechazos antes de que llegue
 * (entonces revienta en pequeño, sin crías).
 */
public class EsferaInfeccion extends ThrowableItemProjectile {
    private LivingEntity target;
    private int life;

    public EsferaInfeccion(EntityType<? extends EsferaInfeccion> type, Level level) { super(type, level); setNoGravity(true); }
    public EsferaInfeccion(LivingEntity owner, ServerLevel level, LivingEntity target) {
        super(ParasiteEntities.ESFERA.get(), owner, level, new ItemStack(Parasitafilia.ESFERA_INFECCION.get()));
        this.target = target;
        setNoGravity(true);
    }

    @Override protected Item getDefaultItem() { return Parasitafilia.ESFERA_INFECCION.get(); }
    @Override public boolean isPickable() { return true; }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (++life > 260) { burst(server, false); return; }
        if (target != null && target.isAlive() && life > 10) {
            Vec3 want = target.position().add(0, 1, 0).subtract(position()).normalize().scale(0.55);
            setDeltaMovement(getDeltaMovement().scale(0.92).add(want.scale(0.08)));
        }
        if (life % 2 == 0) server.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(), getZ(), 2, 0.25, 0.25, 0.25, 0.01);
        if (life % 3 == 0) server.sendParticles(ParticleTypes.WITCH, getX(), getY(), getZ(), 1, 0.2, 0.2, 0.2, 0);
    }

    /** Derribarla a golpes o flechazos la revienta antes de tiempo. */
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved()) return false;
        burst(level, false);
        return true;
    }

    @Override protected void onHitEntity(EntityHitResult hit) {
        if (hit.getEntity() instanceof Parasite || hit.getEntity() == getOwner()) return;
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel server && hit.getEntity() instanceof LivingEntity living) {
            living.hurtServer(server, damageSources().mobProjectile(this, getOwner() instanceof LivingEntity l ? l : null), 8);
            Parasitafilia.infect(living, getOwner(), 900, 1);
        }
    }

    @Override protected void onHit(HitResult hit) {
        if (hit instanceof EntityHitResult e && (e.getEntity() instanceof Parasite || e.getEntity() == getOwner())) return;
        super.onHit(hit);
        if (level() instanceof ServerLevel server) burst(server, true);
    }

    private void burst(ServerLevel server, boolean full) {
        server.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(), getZ(), full ? 80 : 25, 1.2, 1.2, 1.2, 0.15);
        server.playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH, getSoundSource(), 2f, 0.4f);
        var cloud = new AreaEffectCloud(server, getX(), getY(), getZ());
        cloud.setRadius(full ? 4f : 1.5f);
        cloud.setDuration(full ? 200 : 60);
        cloud.setRadiusPerTick(-0.01f);
        cloud.setCustomParticle(ParticleTypes.SQUID_INK);
        cloud.addEffect(new MobEffectInstance(Parasitafilia.CONTAGIO, 500, 1));
        server.addFreshEntity(cloud);
        if (full) for (int i = 0; i < 2; i++) ParasiteEntities.RASTRERO.get().spawn(server, blockPosition(), EntitySpawnReason.MOB_SUMMONED);
        discard();
    }
}
