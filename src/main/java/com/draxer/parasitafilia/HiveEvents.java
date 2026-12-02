package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;

/** Eventos de la colmena: lluvia de esporas y oleadas al subir de fase. */
public final class HiveEvents {
    public static void phaseEvent(ServerLevel level, java.util.List<? extends net.minecraft.server.level.ServerPlayer> players, int phase) {
        if (!Config.get(Config.SPORE_EVENTS, true) || phase < 1 || Config.dimensionBlocked(level)) return;
        for (var player : java.util.List.copyOf(players)) {
            player.sendSystemMessage(Component.translatable("parasitafilia.event.spores").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.ITALIC));
            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2, 0.5f);
            level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, player.getX(), player.getY() + 10, player.getZ(), 400, 24, 6, 24, 0);
            // Lluvia de esporas: contagia a los mobs al aire libre cercanos
            for (var living : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(48, 24, 48),
                    e -> !(e instanceof Parasite) && e.isAlive() && level.canSeeSky(e.blockPosition()))) {
                if (living instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
                if (living.getRandom().nextInt(3) == 0 || !(living instanceof Player))
                    Parasitafilia.infect(living, null, 400 + phase * 200, living instanceof Player ? 0 : Math.min(2, phase / 2));
            }
            // Oleada alrededor del jugador
            int count = 2 + phase;
            for (int i = 0; i < count; i++) {
                double a = level.getRandom().nextDouble() * Math.PI * 2;
                int dist = 18 + level.getRandom().nextInt(10);
                BlockPos column = player.blockPosition().offset((int) (Math.cos(a) * dist), 0, (int) (Math.sin(a) * dist));
                BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
                EntityType<? extends Parasite> type = waveType(level, phase);
                var mob = type.spawn(level, pos, EntitySpawnReason.EVENT);
                if (mob != null) mob.setTarget(player);
            }
        }
    }

    static EntityType<? extends Parasite> waveType(ServerLevel level, int phase) {
        int r = level.getRandom().nextInt(10);
        if (phase >= 3 && r == 0) return ParasiteEntities.BRUTO.get();
        if (phase >= 3 && r == 1) return ParasiteEntities.FUSIONADO.get();
        if (phase >= 3 && r == 2) return ParasiteEntities.EXCAVADOR.get();
        if (phase >= 2 && r <= 3) return ParasiteEntities.ESCUPIDOR.get();
        if (phase >= 2 && r == 4) return ParasiteEntities.ALADO.get();
        if (r <= 6) return ParasiteEntities.EMBOSCADOR.get();
        var infected = ParasiteEntities.INFECTED.get(level.getRandom().nextBoolean() ? "zombie" : "skeleton");
        return r == 7 && infected != null ? infected.get() : ParasiteEntities.RASTRERO.get();
    }

    private HiveEvents() {}
}
