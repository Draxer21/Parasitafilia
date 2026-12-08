package com.draxer.parasitafilia;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Hydra de la Colmena del End: el Dragón Infectado muta a media pelea (o ya llega mutado si nadie fue al End a tiempo).
 * Le salen dos cabezas más y dos pares de alas. La cabeza central dispara un rayo que se carga antes de salir
 * y revienta bloques; la izquierda lanza bolas de fuego; la derecha, esferas de infección que se pueden derribar.
 * Las cabezas atacan por turnos.
 */
public final class Hydra {
    private Hydra() {}

    public static final int COCOON_TICKS = 120, BEAM_CHARGE = 30;
    private static final Map<UUID, Integer> COCOON = new HashMap<>();
    private static final Map<UUID, int[]> STATE = new HashMap<>();   // {próximo ataque en, cabeza, carga del rayo}
    private static final Map<UUID, Vec3> AIM = new HashMap<>();

    public static boolean isHydra(LivingEntity dragon) {
        var hp = dragon.getAttribute(Attributes.MAX_HEALTH);
        return hp != null && hp.hasModifier(Parasitafilia.id("dragon_hydra"));
    }

    public static boolean cocooning(LivingEntity dragon) { return COCOON.containsKey(dragon.getUUID()); }

    public static void tick(ServerLevel end, LivingEntity dragon, long ticks) {
        if (dragon.isDeadOrDying()) return;
        var server = end.getServer();
        if (!isHydra(dragon)) {
            Integer left = COCOON.get(dragon.getUUID());
            if (left != null) { tickCocoon(end, dragon, left); return; }
            if (EndInfeccion.hydra(server) || EndInfeccion.overdue(server)) { mutate(end, dragon); return; }
            if (dragon.getHealth() < dragon.getMaxHealth() * 0.5f) startCocoon(end, dragon);
            return;
        }
        attack(end, dragon);
    }

    // ---- Mutación ----
    private static void startCocoon(ServerLevel end, LivingEntity dragon) {
        COCOON.put(dragon.getUUID(), COCOON_TICKS);
        for (var p : end.players()) {
            p.sendSystemMessage(Component.translatable("parasitafilia.hydra.cocoon").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }
        end.playSound(null, dragon.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8f, 0.5f);
    }

    private static void tickCocoon(ServerLevel end, LivingEntity dragon, int left) {
        // Envuelto en carne: late, chorrea y recibe la mitad del daño mientras se rehace
        dragon.setDeltaMovement(dragon.getDeltaMovement().scale(0.2));
        if (left % 4 == 0) end.sendParticles(ParticleTypes.SQUID_INK, dragon.getX(), dragon.getY(0.5), dragon.getZ(), 60, 4, 2.5, 4, 0.05);
        if (left % 20 == 0) end.playSound(null, dragon.blockPosition(), ParasiteSounds.LATIDO.get(), SoundSource.HOSTILE, 6f, 0.4f + (COCOON_TICKS - left) / 200f);
        if (left <= 1) { COCOON.remove(dragon.getUUID()); mutate(end, dragon); }
        else COCOON.put(dragon.getUUID(), left - 1);
    }

    public static void mutate(ServerLevel end, LivingEntity dragon) {
        if (isHydra(dragon)) return;
        var key = Parasitafilia.id("dragon_hydra");
        var hp = dragon.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.addPermanentModifier(new AttributeModifier(key, 1.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        var armor = dragon.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.addPermanentModifier(new AttributeModifier(key, 6, AttributeModifier.Operation.ADD_VALUE));
        dragon.setHealth(dragon.getMaxHealth() * 0.7f);
        dragon.setCustomName(Component.translatable("parasitafilia.hydra.name").withStyle(ChatFormatting.DARK_PURPLE));
        EndInfeccion.setHydra(end.getServer());
        EndInfeccion.bossBar(end, "parasitafilia.hydra.name", net.minecraft.world.BossEvent.BossBarColor.PURPLE);
        end.sendParticles(ParticleTypes.EXPLOSION_EMITTER, dragon.getX(), dragon.getY(0.5), dragon.getZ(), 2, 2, 2, 2, 0);
        end.sendParticles(ParticleTypes.SQUID_INK, dragon.getX(), dragon.getY(0.5), dragon.getZ(), 400, 6, 4, 6, 0.3);
        end.playSound(null, dragon.blockPosition(), ParasiteSounds.RUGIDO_REINA.get(), SoundSource.HOSTILE, 10f, 0.35f);
        end.playSound(null, dragon.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 10f, 0.6f);
        for (ServerPlayer p : end.players())
            Avisos.title(p, Component.translatable("parasitafilia.hydra.name").withStyle(ChatFormatting.DARK_PURPLE),
                Component.translatable("parasitafilia.hydra.born").withStyle(ChatFormatting.GOLD), 10, 80, 20);
    }

    // ---- Las tres cabezas ----
    /** Posiciones aproximadas de las bocas: centro = cabeza vanilla; los lados, a 5 bloques a cada costado. */
    static Vec3[] mouths(LivingEntity dragon) {
        Vec3 center = dragon.position().add(0, 2, 0);
        var parts = dragon.getParts();
        if (parts != null && parts.length > 0 && parts[0] != null) center = parts[0].position().add(0, 0.5, 0);
        Vec3 dir = center.subtract(dragon.position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 0.01) dir = Vec3.directionFromRotation(0, dragon.getYRot());
        dir = dir.normalize();
        Vec3 lat = new Vec3(-dir.z, 0, dir.x);
        Vec3 back = center.subtract(dir.scale(3));
        return new Vec3[]{center, back.add(lat.scale(5)).add(0, 1, 0), back.subtract(lat.scale(5)).add(0, 1, 0)};
    }

    private static void attack(ServerLevel end, LivingEntity dragon) {
        int[] st = STATE.computeIfAbsent(dragon.getUUID(), k -> new int[]{60, 0, -1});
        ServerPlayer target = null;
        double best = 140 * 140;
        for (var p : end.players()) if (!p.isSpectator() && !p.isCreative() && p.distanceToSqr(dragon) < best) { best = p.distanceToSqr(dragon); target = p; }
        boolean fury = dragon.getHealth() < dragon.getMaxHealth() * 0.25f;
        if (st[2] >= 0) { tickBeam(end, dragon, st, target); return; }
        if (target == null) return;
        if (--st[0] > 0) return;
        Vec3[] m = mouths(dragon);
        int head = st[1];
        st[1] = (st[1] + 1) % 3;
        st[0] = fury ? 35 : 60;
        if (head == 0 || fury && head == 2) { st[2] = 0; AIM.put(dragon.getUUID(), target.position().add(0, 1, 0)); end.playSound(null, BlockPos.containing(m[0]), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 6f, 0.6f); }
        if (head == 1 || fury) fireballs(end, dragon, m[1], target);
        if (head == 2 || fury) orbs(end, dragon, m[2], target);
    }

    /** Rayo: se carga 1,5 s (la boca chisporrotea) y sale hacia donde estaba el jugador medio segundo antes. */
    private static void tickBeam(ServerLevel end, LivingEntity dragon, int[] st, ServerPlayer target) {
        Vec3 mouth = mouths(dragon)[0];
        int t = st[2]++;
        if (t < BEAM_CHARGE) {
            end.sendParticles(ParticleTypes.ELECTRIC_SPARK, mouth.x, mouth.y, mouth.z, 12, 0.8, 0.8, 0.8, 0.2);
            end.sendParticles(ParticleTypes.WITCH, mouth.x, mouth.y, mouth.z, 6, 0.6, 0.6, 0.6, 0.1);
            if (target != null && t < BEAM_CHARGE - 10) AIM.put(dragon.getUUID(), target.position().add(0, 1, 0));
            return;
        }
        st[2] = -1;
        Vec3 aim = AIM.getOrDefault(dragon.getUUID(), mouth.add(0, -10, 0));
        Vec3 dir = aim.subtract(mouth).normalize();
        Vec3 far = mouth.add(dir.scale(110));
        var hit = end.clip(new ClipContext(mouth, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
        Vec3 stop = hit.getType() == HitResult.Type.MISS ? far : hit.getLocation();
        double len = stop.distanceTo(mouth);
        for (double d = 2; d < len; d += 0.6) {
            Vec3 p = mouth.add(dir.scale(d));
            end.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.15, 0.15, 0.15, 0.02);
            if ((int) (d * 10) % 3 == 0) end.sendParticles(ParticleTypes.WITCH, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0);
        }
        end.playSound(null, BlockPos.containing(mouth), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 8f, 0.7f);
        // Daño a todo lo que cruce el rayo
        for (var e : end.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, stop).inflate(1.6), e -> e != dragon && !(e instanceof Parasite))) {
            Vec3 c = e.position().add(0, e.getBbHeight() / 2, 0);
            double along = c.subtract(mouth).dot(dir);
            if (along < 0 || along > len) continue;
            if (c.distanceTo(mouth.add(dir.scale(along))) > 1.6 + e.getBbWidth() / 2) continue;
            e.hurtServer(end, dragon.damageSources().mobAttack(dragon), 16);
        }
        // Impacto: revienta bloques y deja carne quemada alrededor
        if (hit.getType() != HitResult.Type.MISS) {
            end.explode(dragon, stop.x, stop.y, stop.z, 3.5f, Level.ExplosionInteraction.MOB);
            for (int i = 0; i < 14; i++) {
                int x = (int) Math.floor(stop.x) + end.getRandom().nextInt(7) - 3, z = (int) Math.floor(stop.z) + end.getRandom().nextInt(7) - 3;
                BlockPos top = end.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, new BlockPos(x, 0, z)).below();
                var bs = end.getBlockState(top);
                if (!bs.isAir() && !bs.is(BlockTags.DRAGON_IMMUNE) && Math.abs(top.getY() - stop.y) < 6 && bs.isSolidRender())
                    end.setBlock(top, Parasitafilia.BIOMASA.get().defaultBlockState(), 3);
            }
        }
    }

    private static void fireballs(ServerLevel end, LivingEntity dragon, Vec3 mouth, ServerPlayer target) {
        for (int i = 0; i < 3; i++) {
            Vec3 aim = target.position().add(end.getRandom().nextGaussian() * 3, 1, end.getRandom().nextGaussian() * 3);
            Vec3 dir = aim.subtract(mouth).normalize();
            var ball = new net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball(end, dragon, dir, 2);
            ball.setPos(mouth.x + dir.x * 2, mouth.y + dir.y * 2, mouth.z + dir.z * 2);
            end.addFreshEntity(ball);
        }
        end.playSound(null, BlockPos.containing(mouth), SoundEvents.GHAST_SHOOT, SoundSource.HOSTILE, 6f, 0.5f);
    }

    private static void orbs(ServerLevel end, LivingEntity dragon, Vec3 mouth, ServerPlayer target) {
        for (int i = 0; i < 2; i++) {
            var orb = new EsferaInfeccion(dragon, end, target);
            orb.setPos(mouth.x, mouth.y, mouth.z);
            Vec3 dir = target.position().add(0, 1, 0).subtract(mouth).normalize();
            orb.shoot(dir.x + (i - 0.5) * 0.3, dir.y + 0.1, dir.z, 0.55f, 0);
            end.addFreshEntity(orb);
        }
        end.playSound(null, BlockPos.containing(mouth), ParasiteSounds.ESCUPITAJO.get(), SoundSource.HOSTILE, 6f, 0.4f);
    }
}
