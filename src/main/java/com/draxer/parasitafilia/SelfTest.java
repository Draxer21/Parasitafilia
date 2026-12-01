package com.draxer.parasitafilia;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * Prueba automática (solo con -Dparasitafilia.selftest=true, usada en CI): hace aparecer cada infectado,
 * los simula unos segundos, prueba la conversión de una vaca contagiada y reporta el resultado en el log.
 */
public final class SelfTest {
    private static final Logger LOG = LogUtils.getLogger();
    private static int ticks = -1;
    private static int spawned;

    static boolean enabled() { return Boolean.getBoolean("parasitafilia.selftest"); }

    @SubscribeEvent
    public static void started(ServerStartedEvent event) {
        if (!enabled()) return;
        ServerLevel level = event.getServer().overworld();
        BlockPos origin = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, level.getRespawnData().pos());
        int i = 0;
        for (var entry : ParasiteEntities.INFECTED.entrySet()) {
            BlockPos pos = origin.offset((i % 10) * 6 - 30, 2, (i / 10) * 6 - 30);
            level.getChunkAt(pos);
            try {
                var mob = entry.getValue().get().spawn(level, pos, EntitySpawnReason.COMMAND);
                if (mob != null) spawned++;
                else LOG.error("[Parasitafilia selftest] no se pudo crear infectado_{}", entry.getKey());
            } catch (Throwable t) {
                LOG.error("[Parasitafilia selftest] error creando infectado_" + entry.getKey(), t);
            }
            i++;
        }
        // Conversión: una vaca contagiada que muere debe levantarse como vaca infectada.
        var cow = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("cow")).spawn(level, origin.offset(40, 2, 40), EntitySpawnReason.COMMAND);
        if (cow instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(Parasitafilia.CONTAGIO, 200, 0));
            living.hurtServer(level, level.damageSources().magic(), 1000);
        }
        LOG.info("[Parasitafilia selftest] infectados creados: {}/{}", spawned, ParasiteEntities.INFECTED.size());
        ticks = 0;
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (ticks < 0) return;
        if (++ticks == 200) {
            ServerLevel level = event.getServer().overworld();
            long alive = 0, infectedCows = 0;
            for (var e : level.getAllEntities()) {
                if (e instanceof InfectedMob m) {
                    alive++;
                    if (m.sourceId().equals("cow")) infectedCows++;
                }
            }
            LOG.info("[Parasitafilia selftest] tras 10 s: {} infectados vivos, vacas infectadas: {}", alive, infectedCows);
            LOG.info(infectedCows > 0 ? "[Parasitafilia selftest] CONVERSION_OK" : "[Parasitafilia selftest] CONVERSION_FALLO");
            LOG.info("[Parasitafilia selftest] FIN");
        }
    }

    private SelfTest() {}
}
