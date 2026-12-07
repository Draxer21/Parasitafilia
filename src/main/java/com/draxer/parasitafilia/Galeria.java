package com.draxer.parasitafilia;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * Galería para capturas en CI (solo con -Dparasitafilia.selftest=true y un jugador conectado):
 * una plataforma en el cielo con cada infectado y cada parásito en fila, quietos y con su nombre a la vista.
 * El servidor lleva al jugador de estación en estación; el cliente de prueba saca una captura en cada una.
 */
public final class Galeria {
    private static final Logger LOG = LogUtils.getLogger();
    public static final int Y = 200, SPACING = 3, PER_STATION = 6, BOSS_SPACING = 26;
    private static final List<double[]> STATIONS = new ArrayList<>();
    private static ServerPlayer viewer;
    private static int ticks = -1, station;

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!SelfTest.enabled() || !(event.getEntity() instanceof ServerPlayer p)) return;
        if (STATIONS.isEmpty()) build(p.level().getServer().overworld());
        viewer = p;
        ticks = 0;
        station = 0;
    }

    private static void build(ServerLevel level) {
        var server = level.getServer();
        for (String cmd : new String[]{"time set noon", "weather clear 1000000", "gamerule advance_time false", "gamerule doDaylightCycle false",
                "gamerule advance_weather false", "gamerule doWeatherCycle false", "gamerule spawn_mobs false", "gamerule doMobSpawning false"})
            try { server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), cmd); } catch (Throwable ignored) {}
        BlockPos spawn = level.getRespawnData().pos();
        int x0 = spawn.getX() + 40, z0 = spawn.getZ() + 40;
        List<EntityType<?>> normal = new ArrayList<>(), bosses = new ArrayList<>();
        for (var e : ParasiteEntities.INFECTED.entrySet())
            (InfectedRoster.has(e.getKey(), InfectedRoster.BOSS) ? bosses : normal).add(e.getValue().get());
        for (var h : List.of(ParasiteEntities.RASTRERO, ParasiteEntities.ESCUPIDOR, ParasiteEntities.BRUTO, ParasiteEntities.NODO,
                ParasiteEntities.ALADO, ParasiteEntities.EMBOSCADOR, ParasiteEntities.FUSIONADO, ParasiteEntities.EXCAVADOR,
                ParasiteEntities.RECOLECTOR, ParasiteEntities.CARRONERO, ParasiteEntities.ASIMILADO_HUMANO, ParasiteEntities.ASIMILADO_BESTIA))
            normal.add(h.get());
        for (var h : List.of(ParasiteEntities.REINA, ParasiteEntities.GUSANO, ParasiteEntities.LEVIATAN, ParasiteEntities.CORAZON)) bosses.add(h.get());
        int len = normal.size() * SPACING;
        row(level, normal, x0, z0, SPACING, len);
        row(level, bosses, x0, z0 + 60, BOSS_SPACING, bosses.size() * BOSS_SPACING);
        for (int s = 0; s * PER_STATION < normal.size(); s++)
            STATIONS.add(new double[]{x0 + s * PER_STATION * SPACING + (PER_STATION - 1) * SPACING / 2.0, Y + 2.5, z0 - 9, 0, 12, 0});
        for (int s = 0; s < bosses.size(); s++)
            STATIONS.add(new double[]{x0 + s * BOSS_SPACING, Y + 7, z0 + 60 - 20, 0, 12, 0});
        // Etapas evolutivas: las mismas especies en forma adaptada y pura
        int ze = z0 + 18;
        List<EntityType<?>> evoTypes = new ArrayList<>();
        for (String id : new String[]{"zombie", "villager", "skeleton", "cow", "spider", "chicken", "creeper", "wolf"}) {
            var h = ParasiteEntities.INFECTED.get(id);
            if (h != null) evoTypes.add(h.get());
        }
        row(level, evoTypes, x0, ze, SPACING + 1, evoTypes.size() * (SPACING + 1));
        row(level, evoTypes, x0, ze + 8, SPACING + 1, evoTypes.size() * (SPACING + 1));
        for (var e : level.getEntitiesOfClass(Parasite.class, new net.minecraft.world.phys.AABB(x0 - 2, Y - 1, ze - 2, x0 + 40, Y + 4, ze + 10)))
            for (int k = 0; k < (e.getZ() > ze + 4 ? 2 : 1); k++) e.evolve();
        STATIONS.add(new double[]{x0 + 6, Y + 3.5, ze - 8, 0, 18, 0});
        STATIONS.add(new double[]{x0 + 22, Y + 3.5, ze - 8, 0, 18, 0});
        // Muerte con restos: se matan tres infectados frente a la cámara
        STATIONS.add(new double[]{x0 + 7.5, Y + 2.5, z0 - 7, 0, 25, 4});
        STATIONS.add(new double[]{x0 + 7.5, Y + 2.5, z0 - 7, 0, 25, 0});
        // Set de quitina en soportes de armadura, y el visor de colmena
        int za = z0 - 40;
        for (BlockPos p : BlockPos.betweenClosed(x0 - 4, Y - 1, za - 6, x0 + 12, Y - 1, za + 4)) level.setBlock(p, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
        for (int cx = (x0 - 8) >> 4; cx <= (x0 + 16) >> 4; cx++) for (int cz = (za - 16) >> 4; cz <= (za + 8) >> 4; cz++) level.setChunkForced(cx, cz, true);
        stand(level, x0 + 2, za, true, false);
        stand(level, x0 + 4, za, true, true);
        stand(level, x0 + 6, za, false, true);
        STATIONS.add(0, new double[]{x0 + 4, Y + 0.6, za - 3.6, 0, 8, 3});
        STATIONS.add(0, new double[]{x0 + 4, Y + 0.6, za - 3.6, 0, 8, 2});
        STATIONS.add(0, new double[]{x0 + 4, Y + 0.6, za - 3.6, 0, 8, 2});
        // Con el visor puesto, de vuelta a la primera fila: contornos rojos
        STATIONS.add(new double[]{STATIONS.get(4)[0], Y + 2.5, z0 - 9, 0, 12, 1});
        LOG.info("[Parasitafilia galeria] {} formas y {} jefes en {} estaciones", normal.size(), bosses.size(), STATIONS.size());
    }

    private static void stand(ServerLevel level, int x, int z, boolean chitin, boolean visor) {
        var st = net.minecraft.world.entity.EntityTypes.ARMOR_STAND.spawn(level, new BlockPos(x, Y, z), EntitySpawnReason.COMMAND);
        if (st == null) return;
        st.setYRot(180);
        st.setShowArms(true);
        st.setNoBasePlate(true);
        st.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(visor ? Parasitafilia.VISOR.get() : Parasitafilia.CASCO_QUITINA.get()));
        if (chitin) {
            st.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(Parasitafilia.PETO_QUITINA.get()));
            st.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(Parasitafilia.GREBAS_QUITINA.get()));
            st.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(Parasitafilia.BOTAS_QUITINA.get()));
            st.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(Parasitafilia.ESPADA_QUITINA.get()));
            st.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, new net.minecraft.world.item.ItemStack(Parasitafilia.HACHA_QUITINA.get()));
        } else {
            st.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(Parasitafilia.ESCANER.get()));
        }
    }

    private static void row(ServerLevel level, List<EntityType<?>> types, int x0, int z, int spacing, int len) {
        for (int cx = (x0 - 16) >> 4; cx <= (x0 + len + 16) >> 4; cx++)
            for (int cz = (z - 24) >> 4; cz <= (z + 16) >> 4; cz++) level.setChunkForced(cx, cz, true);
        for (BlockPos p : BlockPos.betweenClosed(x0 - 8, Y - 1, z - 6, x0 + len + 8, Y - 1, z + 6))
            level.setBlock(p, (p.getX() + p.getZ()) % 2 == 0 ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
        for (int i = 0; i < types.size(); i++) {
            BlockPos at = new BlockPos(x0 + i * spacing, Y, z);
            try {
                var e = types.get(i).spawn(level, at, EntitySpawnReason.COMMAND);
                if (e == null) continue;
                e.setYRot(180); e.setYHeadRot(180);
                if (e instanceof Mob m) { m.setNoAi(true); m.setPersistenceRequired(); m.yBodyRot = 180; }
                e.setInvulnerable(true);
                e.setNoGravity(true);
                e.setCustomName(e.getType().getDescription());
                e.setCustomNameVisible(true);
            } catch (Throwable t) {
                LOG.error("[Parasitafilia galeria] no se pudo poner {}", types.get(i), t);
            }
        }
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (ticks < 0 || viewer == null || viewer.isRemoved()) return;
        ticks++;
        // La galería se queda quieta aunque los infectados evolucionen (evolucionar libera su IA)
        if (ticks % 10 == 0 && viewer.level() instanceof ServerLevel sl)
            for (var e : sl.getEntitiesOfClass(Mob.class, viewer.getBoundingBox().inflate(120), m -> m.isInvulnerable())) e.setNoAi(true);
        if (ticks >= 100 && (ticks - 100) % 80 == 0 && ticks > 0 && station < STATIONS.size()) {
            double[] s = STATIONS.get(station++);
            if (s[5] == 2) viewer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(Parasitafilia.ESPADA_QUITINA.get()));
            if (s[5] == 3) viewer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(Parasitafilia.HACHA_QUITINA.get()));
            if (s[5] == 4) {
                var victims = viewer.level().getEntitiesOfClass(Parasite.class, new net.minecraft.world.phys.AABB(s[0] - 6, Y - 1, s[2] + 5, s[0] + 6, Y + 5, s[2] + 12));
                for (int k = 0; k < Math.min(3, victims.size()); k++) {
                    var v = victims.get(k);
                    v.setInvulnerable(false);
                    v.hurtServer((ServerLevel) v.level(), v.damageSources().genericKill(), Float.MAX_VALUE);
                }
            }
            if (s[5] == 1) viewer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(Parasitafilia.VISOR.get()));
            viewer.getAbilities().flying = true;
            viewer.onUpdateAbilities();
            viewer.teleportTo(viewer.level(), s[0], s[1], s[2], java.util.Set.of(), (float) s[3], (float) s[4], true);
            LOG.info("[Parasitafilia galeria] estación {}", station);
        }
    }

    private Galeria() {}
}
