package com.draxer.parasitafilia;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * Banco de rendimiento (solo con -Dparasitafilia.bench=true, en CI): repite varios escenarios intercalados en la misma
 * máquina y publica la mediana y el percentil 95 de ms por tick de cada uno.
 */
public final class Banco {
    private Banco() {}

    private static final Logger LOG = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("parasitafilia.bench");
    private static final int WARMUP = 80, MEASURE = 200, ROUNDS = 3, N = 100, R = 24;
    private record Scenario(String name, Runnable setup) {}
    private static final List<Scenario> SCENARIOS = new ArrayList<>();
    private static final Map<String, List<Double>> TICK = new LinkedHashMap<>(), OWN = new LinkedHashMap<>();
    private static ServerLevel level;
    private static BlockPos center;
    private static int index = -1, ticks;

    @SubscribeEvent
    public static void started(ServerStartedEvent event) {
        if (!ENABLED) return;
        level = event.getServer().overworld();
        var reg = Regulador.get(event.getServer());
        reg.set(Regulador.GRACIA, 0); reg.set(Regulador.ZONA_SEGURA, 0); reg.set(Regulador.ALDEAS, 0); reg.set(Regulador.FOCOS, 0);
        var spawn = level.getRespawnData().pos();
        center = new BlockPos(spawn.getX(), 200, spawn.getZ());
        for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++)
            level.setChunkForced((center.getX() >> 4) + cx, (center.getZ() >> 4) + cz, true);
        // Caja cerrada de piedra: sin sol, sin caídas y siempre el mismo terreno
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-R, -1, -R), center.offset(R, 5, R))) {
            boolean shell = p.getY() == center.getY() - 1 || p.getY() == center.getY() + 5
                || Math.abs(p.getX() - center.getX()) == R || Math.abs(p.getZ() - center.getZ()) == R;
            if (shell) level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
        }
        var zombie = ParasiteEntities.INFECTED.get("zombie");
        SCENARIOS.add(new Scenario("vacio", () -> {}));
        SCENARIOS.add(new Scenario("100 zombis vanilla", () -> mobs(EntityTypes.ZOMBIE)));
        SCENARIOS.add(new Scenario("100 zombis infectados cerca", () -> { Parasite.benchNear = true; mobs(zombie.get()); }));
        SCENARIOS.add(new Scenario("100 rastreros cerca", () -> { Parasite.benchNear = true; mobs(ParasiteEntities.RASTRERO.get()); }));
        SCENARIOS.add(new Scenario("100 infectados lejos, reposo ANTES", () -> { Parasite.restEnabled = false; mobs(zombie.get()); }));
        SCENARIOS.add(new Scenario("100 infectados lejos, reposo AHORA", () -> mobs(zombie.get())));
        SCENARIOS.add(new Scenario("trozos de 100 muertes ANTES (objetos)", Banco::chunks));
        SCENARIOS.add(new Scenario("2300 bloques de biomasa fase 3", () -> {
            Zones.get(level).setPhase(level, center, 3);
            floor(Parasitafilia.BIOMASA.get().defaultBlockState());
        }));
        event.getServer().getCommands().performPrefixedCommand(event.getServer().createCommandSourceStack(), "tick sprint 200000");
        LOG.info("[Parasitafilia banco] inicio: {} escenarios x {} rondas", SCENARIOS.size(), ROUNDS);
        index = 0;
        ticks = 0;
    }

    private static void floor(BlockState state) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-R + 1, -1, -R + 1), center.offset(R - 1, -1, R - 1))) level.setBlock(p, state, 2);
    }

    private static void mobs(EntityType<? extends Mob> type) {
        // Cuatro aldeanos inmóviles e invulnerables: ambos bandos los persiguen igual
        for (int i = 0; i < 4; i++) {
            var v = EntityTypes.VILLAGER.spawn(level, center.offset(i % 2 * 24 - 12, 0, i / 2 * 24 - 12), EntitySpawnReason.COMMAND);
            if (v != null) { v.setNoAi(true); v.setInvulnerable(true); }
        }
        for (int i = 0; i < N; i++) {
            var m = type.spawn(level, center.offset(i % 10 * 4 - 18, 0, i / 10 * 4 - 18), EntitySpawnReason.COMMAND);
            if (m != null) m.setPersistenceRequired();
        }
    }

    private static void chunks() {
        for (int i = 0; i < N * 6; i++) {
            var it = new ItemEntity(level, center.getX() + i % 25 * 1.5 - 18, center.getY() + 1, center.getZ() + i / 25 * 1.5 - 18,
                new ItemStack(Parasitafilia.CARNE_PARASITARIA.get()));
            it.setNeverPickUp();
            it.lifespan = 1000;
            level.addFreshEntity(it);
        }
    }

    private static void clear() {
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(center).inflate(80), e -> true)) e.discard();
        Parasite.benchNear = false;
        Parasite.restEnabled = true;
        if (level.getBlockState(center.below()).is(Parasitafilia.BIOMASA.get()) || !level.getBlockState(center.below()).is(Blocks.STONE)) floor(Blocks.STONE.defaultBlockState());
        Zones.get(level).setPhase(level, center, 1);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tick(ServerTickEvent.Post event) {
        if (!ENABLED || index < 0) return;
        var s = SCENARIOS.get(index % SCENARIOS.size());
        if (ticks == 0) {
            try { clear(); s.setup.run(); } catch (Throwable t) { LOG.error("[Parasitafilia banco] error en {}", s.name, t); }
        } else if (ticks > WARMUP) {
            TICK.computeIfAbsent(s.name, k -> new ArrayList<>()).add(Rendimiento.last(Rendimiento.TICK));
            OWN.computeIfAbsent(s.name, k -> new ArrayList<>()).add(Rendimiento.last(Rendimiento.PARASITOS) + Rendimiento.last(Rendimiento.BLOQUES)
                + Rendimiento.last(Rendimiento.SISTEMAS));
        }
        if (++ticks <= WARMUP + MEASURE) return;
        int alive = level.getEntitiesOfClass(Entity.class, new AABB(center).inflate(80), Entity::isAlive).size();
        LOG.info("[Parasitafilia banco] ronda {} '{}' entidades al final {}", index / SCENARIOS.size() + 1, s.name, alive);
        ticks = 0;
        if (++index < SCENARIOS.size() * ROUNDS) return;
        index = -1;
        for (var e : TICK.entrySet())
            LOG.info("[Parasitafilia banco] RESULTADO | {} | tick mediana {} ms | p95 {} ms | medido del mod {} ms", e.getKey(),
                pct(e.getValue(), 0.5), pct(e.getValue(), 0.95), pct(OWN.get(e.getKey()), 0.5));
        var kinds = new java.util.TreeMap<String, Integer>();
        for (ServerLevel l : event.getServer().getAllLevels())
            for (Entity e : l.getAllEntities()) if (e instanceof Parasite p)
                kinds.merge(l.dimension().identifier().getPath() + ":" + net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath() + " y" + (e.blockPosition().getY() / 40 * 40) + (e.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(center)) < 110 * 110 ? " cerca" : " lejos"), 1, Integer::sum);
        LOG.info("[Parasitafilia banco] parasitos sobrantes: {}", kinds);
        for (Entity e : level.getAllEntities()) if (e instanceof Nodo n) {
            int born = 0;
            for (int i = 0; i < 40; i++) if (n.breed(level, 3, 1)) born++;
            LOG.info("[Parasitafilia banco] nodo en y={}: de 40 intentos nacen {} (tope 7), alturas {}", n.getBlockY(), born,
                level.getEntitiesOfClass(Parasite.class, n.getBoundingBox().inflate(32), p -> p != n).stream().map(p -> p.getBlockY()).toList());
            break;
        }
        LOG.info("[Parasitafilia banco] comando: {}", Rendimiento.report(event.getServer()).getString().replace("\n", " / "));
        LOG.info("[Parasitafilia banco] FIN");
    }

    private static String pct(List<Double> values, double q) {
        double[] a = values.stream().mapToDouble(Double::doubleValue).toArray();
        Arrays.sort(a);
        return String.format(java.util.Locale.ROOT, "%.3f", a[(int) Math.min(a.length - 1, a.length * q)]);
    }
}
