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
    private static Parasite FEED_TEST;
    private static BlockPos FEED_BLOCK;
    private static int spawned;
    private static boolean fusionTest;

    static boolean enabled() { return Boolean.getBoolean("parasitafilia.selftest"); }

    @SubscribeEvent
    public static void started(ServerStartedEvent event) {
        if (!enabled()) return;
        // Las pruebas necesitan la infección activa desde el día 0 y sin zona segura
        var reg = Regulador.get(event.getServer());
        reg.set(Regulador.GRACIA, 0);
        reg.set(Regulador.ZONA_SEGURA, 0);
        reg.set(Regulador.ALDEAS, 0);
        ServerLevel level = event.getServer().overworld();
        BlockPos origin = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, level.getRespawnData().pos());
        // Sin jugadores no hay chunks cargados: forzar el área de prueba.
        for (int cx = -3; cx <= 4; cx++)
            for (int cz = -3; cz <= 4; cz++)
                level.setChunkForced((origin.getX() >> 4) + cx, (origin.getZ() >> 4) + cz, true);
        int i = 0;
        for (var entry : ParasiteEntities.INFECTED.entrySet()) {
            BlockPos column = origin.offset((i % 10) * 6 - 30, 0, (i / 10) * 6 - 30);
            level.getChunkAt(column);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).above();
            try {
                var mob = entry.getValue().get().spawn(level, pos, EntitySpawnReason.COMMAND);
                if (mob != null) spawned++;
                else LOG.error("[Parasitafilia selftest] no se pudo crear infectado_{}", entry.getKey());
            } catch (Throwable t) {
                LOG.error("[Parasitafilia selftest] error creando infectado_" + entry.getKey(), t);
            }
            i++;
        }
        // Formas propias del mod
        var own = java.util.List.of(ParasiteEntities.RASTRERO, ParasiteEntities.ESCUPIDOR, ParasiteEntities.BRUTO, ParasiteEntities.NODO,
            ParasiteEntities.ALADO, ParasiteEntities.EMBOSCADOR, ParasiteEntities.FUSIONADO, ParasiteEntities.REINA,
            ParasiteEntities.GUSANO, ParasiteEntities.LEVIATAN, ParasiteEntities.CORAZON, ParasiteEntities.EXCAVADOR, ParasiteEntities.RECOLECTOR, ParasiteEntities.CARRONERO);
        int j = 0;
        for (var holder : own) {
            BlockPos column = origin.offset(j * 6 - 24, 0, 36);
            level.getChunkAt(column);
            try {
                if (holder.get().spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).above(), EntitySpawnReason.COMMAND) == null)
                    LOG.error("[Parasitafilia selftest] no se pudo crear {}", holder.getId());
            } catch (Throwable t) {
                LOG.error("[Parasitafilia selftest] error creando " + holder.getId(), t);
            }
            j++;
        }
        // Fusión animada: tres zombis infectados juntos → capullo → Fusionado
        var zh = ParasiteEntities.INFECTED.get("zombie");
        var fuseParts = new java.util.ArrayList<Parasite>();
        for (int k = 0; k < 3; k++) {
            BlockPos col = origin.offset(-40 + k, 0, -40);
            level.getChunkAt(col);
            var z = zh.get().spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, col).above(), EntitySpawnReason.COMMAND);
            if (z != null) fuseParts.add(z);
        }
        fusionTest = CapulloFusion.begin(level, fuseParts, CapulloFusion.RESULT_FUSIONADO) != null;
        // Infectado de "otro mod" (simulado con una vaca)
        var ext = ParasiteEntities.INFECTADO_EXTERNO.get().create(level, EntitySpawnReason.COMMAND);
        if (ext != null) {
            ext.setSource(net.minecraft.world.entity.EntityTypes.COW);
            ext.snapTo(origin.getX() + 30, origin.getY() + 2, origin.getZ() + 30, 0, 0);
            level.addFreshEntity(ext);
        }
        // Zonas: una zona en fase 5 con una vecina infectada en fase 1 debe absorberla tras varios ciclos
        var zones = Zones.get(level);
        zones.setPhase(level, origin, 5);
        BlockPos neighbour = origin.offset(Zones.regionBlocks(), 0, 0);
        zones.add(level, neighbour, Evolution.THRESHOLDS[1]);
        for (int k = 0; k < 40; k++) zones.spread(level);
        LOG.info("[Parasitafilia selftest] zona vecina tras presión: fase {}, misma colmena: {}", zones.phaseAt(neighbour),
            zones.root(Zones.key(origin)) == zones.root(Zones.key(neighbour)));
        // Dimensión de la colmena
        var hive = event.getServer().getLevel(Colmena.DIMENSION);
        LOG.info("[Parasitafilia selftest] dimensión colmena cargada: {}", hive != null);
        if (hive != null) {
            Colmena.ensureArena(hive);
            LOG.info("[Parasitafilia selftest] corazón en la arena: {}", !hive.getEntitiesOfClass(CorazonColmena.class,
                new net.minecraft.world.phys.AABB(Colmena.ARENA).inflate(96)).isEmpty());
        }
        // Conversión: una vaca contagiada que muere debe levantarse como vaca infectada.
        var cow = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("cow")).spawn(level, origin.offset(40, 2, 40), EntitySpawnReason.COMMAND);
        if (cow instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(Parasitafilia.CONTAGIO, 200, 0));
            living.hurtServer(level, level.damageSources().magic(), 1000);
        }
        // Alimentarse de biomasa: un rastrero herido junto a un bloque de biomasa
        var feedPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.offset(12, 0, -20));
        var biomassAt = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, feedPos.offset(4, 0, 0)).below();
        level.setBlock(biomassAt, Parasitafilia.BIOMASA.get().defaultBlockState(), 3);
        var hungry = ParasiteEntities.RASTRERO.get().spawn(level, feedPos, EntitySpawnReason.COMMAND);
        if (hungry != null) hungry.setHealth(2);
        FEED_TEST = hungry;
        FEED_BLOCK = biomassAt;
        LOG.info("[Parasitafilia selftest] infectados creados: {}/{}", spawned, ParasiteEntities.INFECTED.size());
        ticks = 0;
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (ticks < 0) return;
        if (++ticks == 200) {
            ServerLevel level = event.getServer().overworld();
            long alive = 0, infectedCows = 0;
            var counts = new java.util.TreeMap<String, Integer>();
            for (var e : level.getAllEntities()) {
                if (e instanceof InfectedMob m && m.isAlive()) {
                    alive++;
                    counts.merge(m.sourceId(), 1, Integer::sum);
                    if (m.sourceId().equals("cow")) infectedCows++;
                }
            }
            var missing = new java.util.ArrayList<String>();
            for (String id : ParasiteEntities.INFECTED.keySet()) if (!counts.containsKey(id)) missing.add(id);
            LOG.info("[Parasitafilia selftest] desaparecidos o muertos: {}", missing);
            long own = level.getEntitiesOfClass(Parasite.class, new net.minecraft.world.phys.AABB(level.getRespawnData().pos()).inflate(200),
                p -> !(p instanceof InfectedMob)).size();
            LOG.info("[Parasitafilia selftest] formas propias vivas: {}", own);
            long mutated = level.getEntitiesOfClass(Parasite.class, new net.minecraft.world.phys.AABB(level.getRespawnData().pos()).inflate(200),
                p -> p.mutations() != 0).size();
            LOG.info("[Parasitafilia selftest] con mutaciones: {}", mutated);
            LOG.info("[Parasitafilia selftest] profesión cazador registrada: {}", Cazador.CAZADOR.isBound());
            var area = new net.minecraft.world.phys.AABB(level.getRespawnData().pos()).inflate(200);
            LOG.info("[Parasitafilia selftest] fusión animada: iniciada {}, capullos restantes {}, fusionados {}", fusionTest,
                level.getEntitiesOfClass(CapulloFusion.class, area).size(), level.getEntitiesOfClass(Fusionado.class, area).size());
            LOG.info("[Parasitafilia selftest] logros cargados: {}", event.getServer().getAdvancements().get(Parasitafilia.id("regicida")) != null);
            LOG.info("[Parasitafilia selftest] tras 10 s: {} infectados vivos, vacas infectadas: {}", alive, infectedCows);
            LOG.info(infectedCows > 0 ? "[Parasitafilia selftest] CONVERSION_OK" : "[Parasitafilia selftest] CONVERSION_FALLO");
            try {
                var evo = ParasiteEntities.RASTRERO.get().spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, level.getRespawnData().pos().offset(0, 0, -20)).above(), EntitySpawnReason.COMMAND);
                if (evo != null) { evo.evolve(); evo.evolve(); evo.startRising(); }
                LOG.info("[Parasitafilia selftest] evolución por especie: etapa {} nombre '{}'", evo == null ? -1 : evo.evoStage(), evo == null ? "" : evo.getName().getString());
                var biome = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).get(Clima.BIOMA_INFECTADO);
                LOG.info("[Parasitafilia selftest] bioma infectado cargado: {}", biome.isPresent());
                LOG.info("[Parasitafilia selftest] luna de sangre ahora: {}, hordas: {}", Clima.bloodMoon(level), Hordas.get(level).positions().size());
                LOG.info("[Parasitafilia selftest] alimentarse de biomasa: vida {} (empezó en 2), bloque comido {}",
                    FEED_TEST == null ? -1 : FEED_TEST.getHealth(), FEED_BLOCK != null && !BiomasaBlock.isHiveBlock(level.getBlockState(FEED_BLOCK)));
                // Foco subterráneo: nace bajo tierra, crece por la roca y abre un canal a la superficie
                BlockPos fo = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, level.getRespawnData().pos());
                int fx = fo.getX() + 24, fz = fo.getZ() + 24;
                int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, fx, fz);
                BlockPos fspot = new BlockPos(fx, floor - 28, fz);
                Focos.create(level, fspot);
                LOG.info("[Parasitafilia selftest] foco creado en {} (superficie {}): {}", fspot.toShortString(), floor, level.getBlockState(fspot).is(Parasitafilia.FOCO.get()));
                LOG.info("[Parasitafilia selftest] foco tras crecer: {}", Focos.simulate(level, fspot, 0, 200));
                LOG.info("[Parasitafilia selftest] foco abriendo canal: {}", Focos.simulate(level, fspot, Focos.CHANNEL_DELAY, 600));
                LOG.info("[Parasitafilia selftest] foco ensanchando: {}", Focos.simulate(level, fspot, Focos.RADIUS_INTERVAL * 3L, 2500));
                int hive = 0, ores = 0;
                for (BlockPos b : BlockPos.betweenClosed(fspot.offset(-20, -6, -20), fspot.offset(20, 34, 20))) {
                    var st = level.getBlockState(b);
                    if (BiomasaBlock.isHiveBlock(st)) hive++;
                    if (st.is(net.neoforged.neoforge.common.Tags.Blocks.ORES)) ores++;
                }
                LOG.info("[Parasitafilia selftest] foco: {} bloques de colmena, {} menas intactas, aire sobre el foco hasta la superficie: {}",
                    hive, ores, level.getBlockState(new BlockPos(fx, floor - 3, fz)).isAir());
                LOG.info("[Parasitafilia selftest] infección presente junto al foco: {}, a 2000 bloques: {}",
                    Focos.infectedHere(level, fspot.offset(30, 20, 0)), Focos.infectedHere(level, fspot.offset(2000, 20, 2000)));
                // Reforma del creeper: estalla en la infección, la carne come biomasa y vuelve más grande
                try {
                    BlockPos rp = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fspot.offset(30, 0, 0));
                    var cr = ParasiteEntities.INFECTED.get("creeper").get().spawn(level, rp, EntitySpawnReason.COMMAND);
                    double hp0 = cr == null ? -1 : cr.getMaxHealth();
                    if (cr != null) cr.burstForTest();
                    var masses = level.getEntitiesOfClass(Reforma.class, new net.minecraft.world.phys.AABB(rp).inflate(6));
                    LOG.info("[Parasitafilia selftest] creeper estalló en la infección: carne reformante {}", masses.size());
                    if (!masses.isEmpty()) {
                        var r = masses.get(0);
                        for (int k = 0; k < 4; k++) {
                            BlockPos b = r.blockPosition().below().offset(k, 0, 2);
                            level.setBlock(b, Parasitafilia.BIOMASA.get().defaultBlockState(), 3);
                            r.eatForTest(b);
                        }
                        int m = r.mass();
                        r.reformForTest();
                        var born = level.getEntitiesOfClass(InfectedMob.class, new net.minecraft.world.phys.AABB(rp).inflate(8), im -> im.creeperTier() > 0);
                        LOG.info("[Parasitafilia selftest] reforma: masa {}, creeper etapa {} vida {} (base {}) nombre '{}'", m,
                            born.isEmpty() ? -1 : born.get(0).creeperTier(), born.isEmpty() ? -1 : born.get(0).getMaxHealth(), hp0,
                            born.isEmpty() ? "" : born.get(0).getName().getString());
                        // Sin límite: lo hacemos estallar y reformarse varias veces seguidas, comiendo 3 bloques cada vez
                        InfectedMob cur = born.isEmpty() ? null : born.get(0);
                        for (int round = 0; round < 5 && cur != null; round++) {
                            BlockPos at = cur.blockPosition();
                            cur.burstForTest();
                            var ms = level.getEntitiesOfClass(Reforma.class, new net.minecraft.world.phys.AABB(at).inflate(6));
                            if (ms.isEmpty()) { cur = null; break; }
                            var r2 = ms.get(0);
                            for (int k = 0; k < 3; k++) {
                                BlockPos b = r2.blockPosition().below().offset(k - 1, 0, -2);
                                level.setBlock(b, Parasitafilia.BIOMASA.get().defaultBlockState(), 3);
                                r2.eatForTest(b);
                            }
                            r2.reformForTest();
                            int want = round + 2;
                            var next = level.getEntitiesOfClass(InfectedMob.class, new net.minecraft.world.phys.AABB(at).inflate(10), im -> im.creeperTier() == want);
                            cur = next.isEmpty() ? null : next.get(0);
                            if (cur != null) LOG.info("[Parasitafilia selftest] reforma etapa {}: vida {} x resistencia {} = {} efectiva, daño {}, escala {}, nombre '{}'",
                                cur.creeperTier(), cur.getMaxHealth(), String.format("%.2f", cur.toughness()), (int) (cur.getMaxHealth() * cur.toughness()),
                                String.format("%.1f", cur.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)),
                                String.format("%.2f", cur.getScale()), cur.getName().getString());
                        }
                        LOG.info("[Parasitafilia selftest] cicatrices pendientes tras las reformas: {}", Cicatrices.get(level).size());
                    }
                    // Cicatrices: una fila de tierra devorada junto a un bloque de biomasa que sobrevivió
                    BlockPos sc = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rp.offset(0, 0, 20)).below();
                    level.setBlock(sc, Parasitafilia.BIOMASA.get().defaultBlockState(), 3);
                    for (int k = 1; k <= 8; k++) {
                        level.setBlock(sc.offset(k, 0, 0), net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 3);
                        Cicatrices.mark(level, sc.offset(k, 0, 0));
                    }
                    int ticksUsed = 0;
                    for (; ticksUsed < 20; ticksUsed++) {
                        Cicatrices.tick(level);
                        int back = 0;
                        for (int k = 1; k <= 8; k++) if (BiomasaBlock.isHiveBlock(level.getBlockState(sc.offset(k, 0, 0)))) back++;
                        if (back == 8) break;
                    }
                    int back = 0;
                    for (int k = 1; k <= 8; k++) if (BiomasaBlock.isHiveBlock(level.getBlockState(sc.offset(k, 0, 0)))) back++;
                    LOG.info("[Parasitafilia selftest] cicatrices: {}/8 bloques reinfectados en {} pasos ({} ticks)", back, ticksUsed + 1, (ticksUsed + 1) * 5);
                    // Devorar: una Abominación se come a un zombi, un esqueleto, una araña y un enderman infectados
                    BlockPos dp = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rp.offset(-25, 0, 0));
                    var ab = ParasiteEntities.INFECTED.get("creeper").get().spawn(level, dp, EntitySpawnReason.COMMAND);
                    if (ab != null) {
                        ab.applyCreeperTier(1, 0);
                        double hpBefore = ab.getMaxHealth();
                        for (String id : new String[]{"zombie", "skeleton", "spider", "enderman", "cow"}) {
                            var prey = ParasiteEntities.INFECTED.get(id).get().spawn(level, dp.offset(3, 0, 0), EntitySpawnReason.COMMAND);
                            if (prey == null) continue;
                            for (int k = 0; k < 10 && prey.isAlive() && !prey.isRemoved(); k++) { prey.invulnerableTime = 0; ab.devourForTest(prey); }
                        }
                        LOG.info("[Parasitafilia selftest] devorar: {} presas, rasgos {} ({}), masa {}, vida {} -> {}, escudo de daño de fuego {}",
                            ab.devoured(), Integer.toBinaryString(ab.creeperTraits()), Rasgos.list(ab.creeperTraits()).getString(), ab.reformMass(),
                            hpBefore, ab.getMaxHealth(), ab.fireImmune());
                        // Lo que devoró se hereda al reformarse
                        BlockPos ap = ab.blockPosition();
                        ab.burstForTest();
                        var rm = level.getEntitiesOfClass(Reforma.class, new net.minecraft.world.phys.AABB(ap).inflate(6));
                        if (!rm.isEmpty()) {
                            rm.get(0).reformForTest();
                            var nb = level.getEntitiesOfClass(InfectedMob.class, new net.minecraft.world.phys.AABB(ap).inflate(10), im -> im.creeperTier() == 2);
                            LOG.info("[Parasitafilia selftest] rasgos heredados tras reformarse: {}", nb.isEmpty() ? "ninguno" : Integer.toBinaryString(nb.get(0).creeperTraits()));
                        }
                    }
                } catch (Throwable t) { LOG.error("[Parasitafilia selftest] error en reforma", t); }
                // El End: un enderman infectado cruza, la isla se cubre y el dragón se infecta
                try {
                    var srv = level.getServer();
                    boolean before = EndInfeccion.infected(srv);
                    var en = ParasiteEntities.INFECTED.get("enderman").get().spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fspot.offset(12, 0, 12)), EntitySpawnReason.COMMAND);
                    if (en != null) EndInfeccion.cross(level, en);
                    var end = srv.getLevel(net.minecraft.world.level.Level.END);
                    for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) end.getChunk(cx, cz);
                    int conv = EndInfeccion.spreadIsland(end, 4000);
                    var dragon = net.minecraft.world.entity.EntityTypes.ENDER_DRAGON.create(end, EntitySpawnReason.COMMAND);
                    float hp0 = -1;
                    if (dragon != null) {
                        dragon.snapTo(0, 100, 0, 0, 0);
                        end.addFreshEntity(dragon);
                        hp0 = dragon.getMaxHealth();
                        EndInfeccion.infectDragon(end, dragon);
                    }
                    LOG.info("[Parasitafilia selftest] end: infectado antes {} despues {} (cruzaron {}), bloques de la isla convertidos {}, dragon vida {} -> {} infectado {} nombre '{}'",
                        before, EndInfeccion.infected(srv), EndInfeccion.get(srv).arrived(), conv, hp0,
                        dragon == null ? -1 : dragon.getMaxHealth(), dragon != null && EndInfeccion.isInfectedDragon(dragon),
                        dragon == null ? "" : dragon.getName().getString());
                    if (dragon != null) {
                        Hydra.mutate(end, dragon);
                        var m = Hydra.mouths(dragon);
                        LOG.info("[Parasitafilia selftest] hydra: {} vida {} nombre '{}' bocas {} / {} / {}", Hydra.isHydra(dragon), dragon.getMaxHealth(),
                            dragon.getName().getString(), m[0], m[1], m[2]);
                        var orb = new EsferaInfeccion(dragon, end, dragon);
                        orb.setPos(m[2].x, m[2].y, m[2].z);
                        var ball = new net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball(end, dragon, new net.minecraft.world.phys.Vec3(0, -1, 0), 2);
                        LOG.info("[Parasitafilia selftest] hydra proyectiles: esfera {} bola {}", end.addFreshEntity(orb), ball != null);
                        orb.discard();
                    }
                } catch (Throwable t) { LOG.error("[Parasitafilia selftest] error en el End", t); }
                // Dimensiones: solo el mundo normal, la colmena y el End una vez infectado
                try {
                    var srv = level.getServer();
                    LOG.info("[Parasitafilia selftest] dimensiones: mundo {} nether {} end {} (end infectado {}) colmena {}",
                        !Config.dimensionBlocked(level), !Config.dimensionBlocked(srv.getLevel(net.minecraft.world.level.Level.NETHER)),
                        !Config.dimensionBlocked(srv.getLevel(net.minecraft.world.level.Level.END)), EndInfeccion.infected(srv),
                        srv.getLevel(Colmena.DIMENSION) == null ? "sin cargar" : !Config.dimensionBlocked(srv.getLevel(Colmena.DIMENSION)));
                    var nether = srv.getLevel(net.minecraft.world.level.Level.NETHER);
                    var rast = ParasiteEntities.RASTRERO.get().create(nether, EntitySpawnReason.COMMAND);
                    boolean added = false;
                    if (rast != null) { rast.snapTo(0, 80, 0, 0, 0); added = nether.addFreshEntity(rast); if (added) rast.discard(); }
                    LOG.info("[Parasitafilia selftest] dimensiones: un rastrero en el nether {}", added ? "ENTRO (mal)" : "rechazado");
                } catch (Throwable t) { LOG.error("[Parasitafilia selftest] error en dimensiones", t); }
                // Desmembramiento: 200 golpes mortales y 200 golpes a infectados vivos, por arma
                try {
                    BlockPos cp = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fspot.offset(20, 0, -20));
                    var hitter = net.minecraft.world.entity.EntityTypes.VINDICATOR.spawn(level, cp, EntitySpawnReason.COMMAND);
                    for (var item : new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.DIAMOND_AXE, net.minecraft.world.item.Items.DIAMOND_SWORD, net.minecraft.world.item.Items.DIAMOND_PICKAXE}) {
                        hitter.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(item));
                        int cutDead = 0, cutAlive = 0;
                        for (int k = 0; k < 200; k++) {
                            var z = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
                            z.setBaby(false); z.snapTo(cp.getX(), cp.getY(), cp.getZ(), 0, 0);
                            z.hurtServer(level, level.damageSources().mobAttack(hitter), 500);
                            if (Cortes.mask(z) != 0) cutDead++;
                            z.discard();
                            var i = ParasiteEntities.INFECTED.get("zombie").get().create(level, EntitySpawnReason.COMMAND);
                            i.snapTo(cp.getX(), cp.getY(), cp.getZ(), 0, 0);
                            i.setHealth(i.getMaxHealth());
                            i.hurtServer(level, level.damageSources().mobAttack(hitter), 8);
                            if (Cortes.mask(i) != 0) cutAlive++;
                            i.discard();
                        }
                        LOG.info("[Parasitafilia selftest] cortes con {}: {} de 200 zombis muertos, {} de 200 infectados vivos",
                            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath(), cutDead, cutAlive);
                    }
                    hitter.discard();
                    var maimed = net.minecraft.world.entity.EntityTypes.ZOMBIE.spawn(level, cp, EntitySpawnReason.COMMAND);
                    maimed.setBaby(false);
                    double sp0 = maimed.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
                    Cortes.cut(level, maimed, Cortes.PIERNA_D, null);
                    double sp1 = maimed.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
                    maimed.addEffect(new MobEffectInstance(Parasitafilia.CONTAGIO, 600, 0));
                    maimed.hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
                    var risen = level.getEntitiesOfClass(InfectedMob.class, new net.minecraft.world.phys.AABB(cp).inflate(4));
                    LOG.info("[Parasitafilia selftest] cortes: velocidad sin pierna {} -> {}, al infectarse conserva el corte {}", String.format("%.3f", sp0), String.format("%.3f", sp1),
                        risen.isEmpty() ? "no se levanto" : Cortes.mask(risen.get(0)) == Cortes.PIERNA_D);
                    risen.forEach(net.minecraft.world.entity.Entity::discard);
                } catch (Throwable t) { LOG.error("[Parasitafilia selftest] error en cortes", t); }
                // Regulador: en pausa nada se contagia; con contagio x2 dura el doble; la zona segura rodea el spawn
                try {
                    var reg = Regulador.get(level.getServer());
                    var cow = net.minecraft.world.entity.EntityTypes.COW.spawn(level, fspot.offset(-30, 40, 0), EntitySpawnReason.COMMAND);
                    if (cow != null) {
                        cow.setNoAi(true);
                        reg.set(Regulador.PAUSA, 1);
                        Parasitafilia.infect(cow, null, 400, 0);
                        boolean paused = cow.hasEffect(Parasitafilia.CONTAGIO);
                        reg.set(Regulador.PAUSA, 0);
                        reg.set(Regulador.CONTAGIO, 2);
                        Parasitafilia.infect(cow, null, 400, 0);
                        var eff = cow.getEffect(Parasitafilia.CONTAGIO);
                        reg.set(Regulador.CONTAGIO, 1);
                        reg.set(Regulador.ZONA_SEGURA, 128);
                        boolean safe = Regulador.safeSpot(level, level.getRespawnData().pos().offset(50, 0, 0)), far = Regulador.safeSpot(level, level.getRespawnData().pos().offset(300, 0, 0));
                        reg.set(Regulador.ZONA_SEGURA, 0);
                        LOG.info("[Parasitafilia selftest] regulador: contagio en pausa {}, duracion con x2 {}, zona segura a 50 {} a 300 {}",
                            paused, eff == null ? -1 : eff.getDuration(), safe, far);
                        cow.discard();
                    }
                } catch (Throwable t) { LOG.error("[Parasitafilia selftest] error en regulador", t); }
                // Gran purificador: se coloca junto al foco y limpia los chunks de alrededor
                try {
                    BlockPos gp = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fspot.offset(5, 0, 5));
                    int before = 0, after = 0;
                    for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) before += hiveIn(level, (fspot.getX() >> 4) + cx, (fspot.getZ() >> 4) + cz);
                    level.setBlock(gp, Parasitafilia.GRAN_PURIFICADOR.get().defaultBlockState(), 3);
                    var gstate = level.getBlockState(gp);
                    for (int k = 0; k < 400; k++) ((GranPurificador) gstate.getBlock()).tick(gstate, level, gp, level.getRandom());
                    for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) after += hiveIn(level, (fspot.getX() >> 4) + cx, (fspot.getZ() >> 4) + cz);
                    LOG.info("[Parasitafilia selftest] gran purificador: bloques de colmena en 5x5 chunks {} -> {}, protege a 120 bloques {}, a 140 {}",
                        before, after, PurificadorBlock.isProtected(level, gp.offset(120, 0, -120)), PurificadorBlock.isProtected(level, gp.offset(140, 0, 0)));
                    level.removeBlock(gp, false);
                } catch (Throwable t) { LOG.error("[Parasitafilia selftest] error en gran purificador", t); }
                // Encantamientos: un zombi con espada de diamante golpea a un Bruto, con y sin Purga V
                try {
                    var reg = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
                    var purga = reg.get(Encantos.PURGA);
                    LOG.info("[Parasitafilia selftest] encantos registrados: purga {} cauterio {} asepsia {}", purga.isPresent(),
                        reg.get(Encantos.CAUTERIO).isPresent(), reg.get(Encantos.ASEPSIA).isPresent());
                    BlockPos ep = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fspot.offset(-40, 0, 20));
                    float[] dealt = new float[2];
                    for (int k = 0; k < 2; k++) {
                        var z = net.minecraft.world.entity.EntityTypes.ZOMBIE.spawn(level, ep.offset(k * 6, 0, 0), EntitySpawnReason.COMMAND);
                        var victim = ParasiteEntities.BRUTO.get().spawn(level, ep.offset(k * 6, 0, 3), EntitySpawnReason.COMMAND);
                        if (z == null || victim == null) continue;
                        var sword = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
                        if (k == 1 && purga.isPresent()) sword.enchant(purga.get(), 5);
                        z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, sword);
                        float before = victim.getHealth();
                        victim.hurtServer(level, level.damageSources().mobAttack(z), 7);
                        dealt[k] = before - victim.getHealth();
                        z.discard(); victim.discard();
                    }
                    LOG.info("[Parasitafilia selftest] purga: sin encantar {} de daño, con Purga V {} de daño", dealt[0], dealt[1]);
                } catch (Throwable t) { LOG.error("[Parasitafilia selftest] error en encantos", t); }
                var marea = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).get(Focos.waterTier(4));
                LOG.info("[Parasitafilia selftest] biomas de marea cargados: {}; tono a 0/60/150 bloques al día 8: {}/{}/{}", marea.isPresent(),
                    Focos.tierAt(0, 8 * 24000), Focos.tierAt(60, 8 * 24000), Focos.tierAt(150, 8 * 24000));
                LOG.info("[Parasitafilia selftest] logro cura: {}", event.getServer().getAdvancements().get(Parasitafilia.id("cura")) != null);
            } catch (Throwable t) {
                LOG.error("[Parasitafilia selftest] error en pruebas 0.6.0", t);
            }
            LOG.info("[Parasitafilia selftest] FIN");
        }
    }

    @SubscribeEvent
    public static void death(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (ticks >= 0 && ticks < 200 && event.getEntity() instanceof InfectedMob m)
            LOG.info("[Parasitafilia selftest] murió infectado_{}: {} (atacante {})", m.sourceId(), event.getSource().getMsgId(),
                event.getSource().getEntity() == null ? "-" : event.getSource().getEntity().getType().toString());
    }

    @SubscribeEvent
    public static void leave(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent event) {
        if (ticks >= 0 && ticks < 200 && event.getEntity() instanceof InfectedMob m && m.isAlive())
            LOG.info("[Parasitafilia selftest] salió del mundo infectado_{}: {} en {}", m.sourceId(), m.getRemovalReason(), m.blockPosition());
    }

    private SelfTest() {}

    private static int hiveIn(ServerLevel level, int cx, int cz) {
        if (!level.hasChunk(cx, cz)) return 0;
        int n = 0;
        for (var sec : level.getChunk(cx, cz).getSections()) {
            if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(BiomasaBlock::isHiveBlock)) continue;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) if (BiomasaBlock.isHiveBlock(sec.getBlockState(x, y, z))) n++;
        }
        return n;
    }
}
