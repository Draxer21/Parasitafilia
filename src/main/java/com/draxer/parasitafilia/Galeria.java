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
    private static final List<int[]> CUTS = new ArrayList<>();
    private static ServerPlayer viewer;
    private static int ticks = -1, station;

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!SelfTest.enabled() || !(event.getEntity() instanceof ServerPlayer p)) return;
        if (STATIONS.isEmpty()) build(p.level().getServer().overworld());
        viewer = p;
        p.getAbilities().invulnerable = true;   // el Dragón Infectado no debe matar a la cámara
        // Sin presentaciones de jefe en las capturas
        var seen = p.getPersistentData().getCompoundOrEmpty("pf_jefes_vistos");
        for (String id : new String[]{"reina", "gusano", "leviatan", "corazon_colmena", "infectado_wither", "infectado_ender_dragon", "bruto"}) seen.putBoolean(id, true);
        p.getPersistentData().put("pf_jefes_vistos", seen);
        ticks = 0;
        station = 0;
    }

    private static void build(ServerLevel level) {
        var server = level.getServer();
        for (String cmd : new String[]{"time set noon", "weather clear 1000000", "gamerule advance_time false", "gamerule doDaylightCycle false",
                "gamerule advance_weather false", "gamerule doWeatherCycle false", "gamerule spawn_mobs false", "gamerule doMobSpawning false"})
            try { server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), cmd); } catch (Throwable ignored) {}
        BlockPos spawn = level.getRespawnData().pos();
        EndInfeccion.force(server);   // para ver al Dragón Infectado y la isla del End
        EndInfeccion.setHydra(server);   // y ya mutado en la Hydra
        // Lejos de la zona de pruebas para que no se vean las barras de jefe de los infectados del suelo
        int x0 = spawn.getX() + 300, z0 = spawn.getZ() + 300;
        // Retratos: cada uno en su sitio, con la cámara cerca. {tipo, etapa evolutiva, distancia de cámara}
        Object[][] portraits = {
            {ParasiteEntities.RASTRERO.get(), 0, 2.6}, {ParasiteEntities.RECOLECTOR.get(), 0, 2.6},
            {ParasiteEntities.ESCUPIDOR.get(), 0, 3.6}, {ParasiteEntities.BRUTO.get(), 0, 6.0},
            {ParasiteEntities.ALADO.get(), 0, 3.4}, {ParasiteEntities.NODO.get(), 0, 4.6},
            {ParasiteEntities.REINA.get(), 0, 10.0}, {ParasiteEntities.ASIMILADO_HUMANO.get(), 2, 2.8},
            {inf("villager"), 2, 2.8}, {inf("skeleton"), 2, 2.8}, {inf("creeper"), 0, 12.0, 0.6}, {inf("creeper"), 2, 8.0, 0.85},
            {ParasiteEntities.REFORMA.get(), 0, 4.4}, {inf("creeper"), 0, 17.0, 0.6, 1}, {inf("creeper"), 0, 17.0, 0.6, 2},
            {inf("creeper"), 0, 13.0, 0.75, 2, 0b0000011111}, {inf("creeper"), 0, 13.0, 0.75, 2, 0b1111100000},
            {net.minecraft.world.entity.EntityTypes.ENDER_DRAGON, 0, 26.0}, {inf("cow"), 2, 3.2}, {inf("spider"), 2, 3.2}, {inf("chicken"), 2, 2.2},
            {inf("wolf"), 2, 2.8}, {inf("zombie"), 0, 2.8}, {inf("zombie"), 1, 2.8}, {inf("zombie"), 2, 2.8},
        };
        int zp = z0;
        for (int i = 0; i < portraits.length; i++) {
            var type = (EntityType<?>) portraits[i][0];
            if (type == null) continue;
            int x = x0 + i * 14;
            for (int cx = (x - 8) >> 4; cx <= (x + 8) >> 4; cx++) for (int cz = (zp - 16) >> 4; cz <= (zp + 8) >> 4; cz++) level.setChunkForced(cx, cz, true);
            for (BlockPos q : BlockPos.betweenClosed(x - 6, Y - 1, zp - 12, x + 6, Y - 1, zp + 6))
                level.setBlock(q, (q.getX() + q.getZ()) % 2 == 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState(), 2);
            var e = type.spawn(level, new BlockPos(x, Y, zp), EntitySpawnReason.COMMAND);
            if (e == null) continue;
            e.setYRot(180); e.setYHeadRot(180);
            if (e instanceof Mob m) { m.setNoAi(true); m.setPersistenceRequired(); m.yBodyRot = 180; }
            e.setInvulnerable(true);
            e.setNoGravity(true);
            if (e instanceof Parasite par) for (int k = 0; k < (int) portraits[i][1]; k++) par.evolve();
            if (e instanceof InfectedMob im && portraits[i].length > 4) {
                im.applyCreeperTier((int) portraits[i][4], 6 * (int) portraits[i][4]);
                if (portraits[i].length > 5) im.setCreeperTraits((int) portraits[i][5], 5);
                im.setGlowingTag(false);   // sin el contorno de la mutación Comandante, para ver los rasgos
                // De tres cuartos por detrás, para que se vean la boca trasera, las púas y las bocas del flanco
                im.setYRot(320); im.setYHeadRot(320); im.yBodyRot = 320;
            }
            if (e instanceof Reforma r) r.showcase(6);
            if (type == net.minecraft.world.entity.EntityTypes.ENDER_DRAGON && e instanceof Mob m) { m.setYRot(180); m.setYHeadRot(180); m.yBodyRot = 180; }
            if (e instanceof Mob m && (int) portraits[i][1] == 2 && type == inf("creeper")) m.setAggressive(true);
            if (e instanceof InfectedMob im && type == inf("creeper")) im.showSpearPose((int) portraits[i][1] == 0);
            double dist = (double) portraits[i][2] * 0.75;
            double h = e.getBbHeight();
            double aim = portraits[i].length > 3 ? Y + h * (double) portraits[i][3] : Y + h * 0.5;
            double eyeY = portraits[i].length > 3 ? aim + 1.0 - 1.62 : Y + Math.max(1.0, h * 0.75);
            double pitch = Math.toDegrees(Math.atan2(eyeY + 1.62 - aim, dist));
            if (type == net.minecraft.world.entity.EntityTypes.ENDER_DRAGON) { STATIONS.add(new double[]{x + 12.5, Y + 6, zp - 16.5, 38, 20, 0}); STATIONS.add(new double[]{x + 18.5, Y + 4, zp + 0.5, 90, 8, 0}); }   // desde arriba y de costado
            else STATIONS.add(new double[]{x + 0.5, eyeY, zp + 0.5 - dist, 0, pitch, 0});
        }
        // Muerte con restos: una fila de infectados y tres revientan frente a la cámara
        int zd = z0 + 40;
        List<EntityType<?>> victims = new ArrayList<>();
        for (String id : new String[]{"zombie", "cow", "pig", "sheep", "villager"}) if (inf(id) != null) victims.add(inf(id));
        row(level, victims, x0, zd, SPACING, victims.size() * SPACING);
        STATIONS.add(new double[]{x0 + 6, Y + 2.5, zd - 7, 0, 25, 4});
        STATIONS.add(new double[]{x0 + 6, Y + 2.5, zd - 7, 0, 25, 0});
        // Desmembrados: normales e infectados, y uno al que le vuelan los miembros frente a la cámara
        int zc = z0 + 80;
        Object[][] cut = {{net.minecraft.world.entity.EntityTypes.ZOMBIE, 2}, {inf("zombie"), 4}, {net.minecraft.world.entity.EntityTypes.SKELETON, 1},
            {inf("skeleton"), 2 | 8}, {net.minecraft.world.entity.EntityTypes.VILLAGER, 16}, {inf("villager"), 6}, {net.minecraft.world.entity.EntityTypes.ZOMBIE, 0}, {inf("zombie"), 0}};
        List<EntityType<?>> cutTypes = new ArrayList<>();
        for (Object[] c : cut) cutTypes.add((EntityType<?>) c[0]);
        row(level, cutTypes, x0, zc, 2, 16);
        // Techo para que el sol no los queme; las máscaras se ponen después, cuando el chunk ya los registró
        for (BlockPos q : BlockPos.betweenClosed(x0 - 3, Y + 5, zc - 1, x0 + 19, Y + 5, zc + 1)) level.setBlock(q, Blocks.SMOOTH_STONE.defaultBlockState(), 2);
        for (int i = 0; i < cut.length; i++) CUTS.add(new int[]{x0 + i * 2, zc, (int) cut[i][1]});
        STATIONS.add(new double[]{x0 + 3.5, Y + 0.4, zc - 4.2, 0, 8, 0});
        STATIONS.add(new double[]{x0 + 9.5, Y + 0.4, zc - 3.6, 0, 8, 0});
        STATIONS.add(new double[]{x0 + 13.5, Y + 0.6, zc - 3.6, 0, 14, 6});
        // Con el visor de colmena puesto, frente a los retratos de los asimilados
        STATIONS.add(new double[]{x0 + 7 * 14 + 0.5, Y + 2.5, zp - 9, 0, 12, 1});
        // El End infectado: la isla central cubriéndose de biomasa y el dragón
        STATIONS.add(new double[]{0.5, 100, 80.5, 180, 22, 5});
        STATIONS.add(new double[]{0.5, 100, 80.5, 180, 22, 0});
        STATIONS.add(new double[]{60.5, 92, 60.5, 135, 15, 0});
        if (!STATIONS.isEmpty()) STATIONS.add(0, STATIONS.get(0).clone());   // la primera captura suele salir cargando el terreno
        LOG.info("[Parasitafilia galeria] {} estaciones", STATIONS.size());
    }

    private static EntityType<?> inf(String id) {
        var h = ParasiteEntities.INFECTED.get(id);
        return h == null ? null : h.get();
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
        if (ticks == 60)
            for (int[] c : CUTS) {
                var found = ((ServerLevel) viewer.level()).getServer().overworld().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(c[0], Y, c[1])));
                for (var v : found) { v.clearFire(); if (c[2] != 0) Cortes.setMask(v, c[2]); }
                LOG.info("[Parasitafilia galeria] corte {} puesto a {} mobs", c[2], found.size());
            }
        // La estación de muerte: mueren con la cámara ya delante, 15 ticks antes de la captura
        if (station > 0 && (ticks - 100) % 80 == 45) {
            double[] s = STATIONS.get(station - 1);
            if (s[5] == 6) {
                int[] limbs = {Cortes.BRAZO_D, Cortes.CABEZA, Cortes.PIERNA_I};
                for (var v : viewer.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(s[0] - 2, Y - 1, s[2] + 2, s[0] + 2.4, Y + 3, s[2] + 6)))
                    for (int limb : limbs) Cortes.cut((ServerLevel) v.level(), v, limb, null);
            }
            if (s[5] == 4) {
                var victims = viewer.level().getEntitiesOfClass(Parasite.class, new net.minecraft.world.phys.AABB(s[0] - 6, Y - 1, s[2] + 5, s[0] + 6, Y + 5, s[2] + 12));
                for (int k = 0; k < Math.min(3, victims.size()); k++) {
                    var v = victims.get(k);
                    v.setInvulnerable(false);
                    v.hurtServer((ServerLevel) v.level(), v.damageSources().genericKill(), Float.MAX_VALUE);
                }
            }
        }
        if (ticks >= 100 && (ticks - 100) % 80 == 0 && ticks > 0 && station < STATIONS.size()) {
            double[] s = STATIONS.get(station++);
            if (s[5] == 2) viewer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(Parasitafilia.ESPADA_QUITINA.get()));
            if (s[5] == 3) viewer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(Parasitafilia.HACHA_QUITINA.get()));
            if (s[5] == 1) viewer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(Parasitafilia.VISOR.get()));
            viewer.getAbilities().flying = true;
            viewer.onUpdateAbilities();
            var dest = s[5] == 5 ? viewer.level().getServer().getLevel(net.minecraft.world.level.Level.END) : (ServerLevel) viewer.level();
            viewer.teleportTo(dest, s[0], s[1], s[2], java.util.Set.of(), (float) s[3], (float) s[4], true);
            LOG.info("[Parasitafilia galeria] estación {}", station);
        }
    }

    private Galeria() {}
}
