package com.draxer.parasitafilia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Focos subterráneos: el origen de la infección.
 * <p>
 * Un foco nace en una cueva (o en roca maciza, cavando su cámara). Desde ahí la biomasa avanza por las paredes
 * de las cuevas convirtiendo piedra, tierra, grava, etc. (nunca menas), con preferencia hacia arriba.
 * Pasado un tiempo, el foco abre un canal vertical hacia la superficie: primero convierte la roca en biomasa
 * y luego se la come, empezando en 1×1 y ensanchándose con el tiempo hasta partir la montaña.
 * Si el foco está bajo el océano, el agua alrededor se tiñe de rosa, rojo, rojo oscuro y por último negro,
 * más intensa cuanto más cerca del foco y cuanto más tiempo lleva vivo.
 * Romper el bloque del foco lo mata.
 */
public final class Focos extends SavedData {
    public static final int CHANNEL_DELAY = 12000;      // 10 min antes de empezar a cavar hacia arriba
    public static final int RADIUS_INTERVAL = 18000;    // +1 de radio cada 15 min
    public static final String[] WATER_TIERS = {"marea_1", "marea_2", "marea_3", "marea_4"};

    static final class Foco {
        BlockPos origin;
        long born, surfacedAt = Long.MIN_VALUE;
        int digY, radius, top = Integer.MIN_VALUE, waterCursor;
        boolean ocean;
        final List<Long> frontier = new ArrayList<>();

        static final Codec<Foco> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("o").forGetter(f -> f.origin),
            Codec.LONG.fieldOf("b").forGetter(f -> f.born),
            Codec.LONG.fieldOf("s").forGetter(f -> f.surfacedAt),
            Codec.INT.fieldOf("y").forGetter(f -> f.digY),
            Codec.INT.fieldOf("r").forGetter(f -> f.radius),
            Codec.BOOL.fieldOf("oc").forGetter(f -> f.ocean),
            Codec.LONG.listOf().fieldOf("f").forGetter(f -> f.frontier)
        ).apply(i, (o, b, s, y, r, oc, fr) -> {
            Foco f = new Foco(); f.origin = o; f.born = b; f.surfacedAt = s; f.digY = y; f.radius = r; f.ocean = oc; f.frontier.addAll(fr); return f;
        }));

        long age(ServerLevel level) { return level.getGameTime() - born; }
        boolean surfaced() { return surfacedAt != Long.MIN_VALUE; }
    }

    public static final Codec<Focos> CODEC = Foco.CODEC.listOf().xmap(l -> { Focos f = new Focos(); f.list.addAll(l); return f; }, f -> f.list);
    public static final SavedDataType<Focos> TYPE = new SavedDataType<>(Parasitafilia.id("focos"), Focos::new, CODEC, null);
    final List<Foco> list = new ArrayList<>();

    public static Focos get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }

    public List<BlockPos> origins() { return list.stream().map(f -> f.origin).toList(); }

    // ================= Ciclo =================

    /** Llamado cada 20 ticks para el mundo normal. */
    static void tick(ServerLevel level, long ticks) {
        if (!Config.get(Config.FOCOS, true) || Config.dimensionBlocked(level) || !level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) return;
        if (Regulador.dormant(level)) return;
        var data = get(level);
        if (ticks % 1200 == 0) trySpawn(level, data);
        for (var it = data.list.iterator(); it.hasNext(); ) {
            Foco f = it.next();
            if (!level.isLoaded(f.origin)) continue;
            if (!level.getBlockState(f.origin).is(Parasitafilia.FOCO.get())) {
                it.remove();
                data.setDirty();
                died(level, f);
                continue;
            }
            spread(level, f);
            channel(level, f);
            if (ticks % 600 == 0) {
                long bonus = 15 + Math.min(45, f.age(level) / 6000);
                Evolution.addAt(level, f.origin, bonus);
                if (f.surfaced()) Evolution.addAt(level, mouth(level, f), bonus);
                if (f.ocean) tintWater(level, f);
                breed(level, f);
                heartbeat(level, f);
            }
            data.setDirty();
        }
    }

    private static void trySpawn(ServerLevel level, Focos data) {
        long day = level.getOverworldClockTime() / 24000L;
        if (day < Config.get(Config.FOCO_FIRST_DAY, 2) || data.list.size() >= Math.min(Config.get(Config.FOCO_MAX, 3), Regulador.maxFocos(level))) return;
        var players = level.players().stream().filter(p -> !p.isSpectator()).toList();
        if (players.isEmpty()) return;
        ServerPlayer p = players.get(level.getRandom().nextInt(players.size()));
        for (Foco f : data.list) if (f.origin.distSqr(p.blockPosition()) < 512 * 512) return;
        // El primero llega pronto; los siguientes, de vez en cuando
        if (level.getRandom().nextInt(data.list.isEmpty() ? 3 : 10) != 0) return;
        BlockPos spot = findSpot(level, p.blockPosition(), level.getRandom());
        if (spot != null && !Regulador.safeSpot(level, spot)) create(level, spot);
    }

    /** Busca una cueva bajo tierra a 48-128 bloques; si no hay, elige roca maciza. */
    public static BlockPos findSpot(ServerLevel level, BlockPos near, RandomSource r) {
        int minY = level.getMinY() + 8;
        BlockPos fallback = null;
        for (int attempt = 0; attempt < 16; attempt++) {
            double a = r.nextDouble() * Math.PI * 2;
            int dist = 48 + r.nextInt(80);
            int x = near.getX() + (int) (Math.cos(a) * dist), z = near.getZ() + (int) (Math.sin(a) * dist);
            if (!level.hasChunkAt(new BlockPos(x, 0, z))) continue;
            int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
            int start = Math.min(floor - 14, 40);
            for (int y = start; y > Math.max(minY, -48); y--) {
                BlockPos p = new BlockPos(x, y, z);
                if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).isSolidRender()
                    && level.getFluidState(p).isEmpty() && !level.canSeeSky(p)) return p.below();
            }
            if (fallback == null && floor - 30 > minY) fallback = new BlockPos(x, Math.max(minY + 4, Math.min(floor - 30, 10)), z);
        }
        return fallback;
    }

    /** Crea un foco: cava una pequeña cámara forrada de biomasa con el núcleo en el suelo. */
    public static void create(ServerLevel level, BlockPos origin) {
        var data = get(level);
        Foco f = new Foco();
        f.origin = origin.immutable();
        f.born = level.getGameTime();
        f.digY = origin.getY() + 1;
        int x = origin.getX(), z = origin.getZ();
        f.ocean = !level.getFluidState(new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z)).isEmpty();
        var r = level.getRandom();
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-3, 0, -3), origin.offset(3, 4, 3))) {
            double dx = p.getX() - x, dy = (p.getY() - origin.getY() - 1.5) * 1.4, dz = p.getZ() - z;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            BlockState s = level.getBlockState(p);
            if (d < 2.4 && p.getY() > origin.getY()) {
                if (convertible(s) || BiomasaBlock.isHiveBlock(s)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            } else if (d < 3.4 && convertible(s)) {
                level.setBlock(p, BiomasaBlock.decoration(r, 2), 2);
                f.frontier.add(p.asLong());
            }
        }
        level.setBlock(origin, Parasitafilia.FOCO.get().defaultBlockState(), 3);
        data.list.add(f);
        data.setDirty();
        Diario.log(level.getServer(), "parasitafilia.diary.foco");
        com.mojang.logging.LogUtils.getLogger().info("[Parasitafilia] nuevo foco subterráneo en {} (océano: {})", origin.toShortString(), f.ocean);
    }

    // ================= Crecimiento por las cuevas =================

    /** Piedra, tierra, arena, grava, arcilla, terracota... pero nunca menas, cofres ni bloques duros. */
    public static boolean convertible(BlockState s) {
        if (s.isAir() || BiomasaBlock.isHiveBlock(s) || s.hasBlockEntity() || s.is(net.neoforged.neoforge.common.Tags.Blocks.ORES)
            || s.is(BlockTags.FEATURES_CANNOT_REPLACE) || s.is(Parasitafilia.FOCO.get())) return false;
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL)
            || s.is(Blocks.CLAY) || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.CALCITE) || s.is(Blocks.DRIPSTONE_BLOCK)
            || s.is(Blocks.COBBLESTONE) || s.is(Blocks.MOSSY_COBBLESTONE) || s.is(Blocks.COBBLED_DEEPSLATE)
            || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.FARMLAND)
            || s.is(Blocks.SMOOTH_BASALT) || s.is(Blocks.MAGMA_BLOCK);
    }

    private static boolean exposed(ServerLevel level, BlockPos p) {
        for (Direction d : Direction.values()) {
            var n = level.getBlockState(p.relative(d));
            if (n.isAir() || !n.getFluidState().isEmpty()) return true;
        }
        return false;
    }

    private static final Direction[] WEIGHTED = {Direction.UP, Direction.UP, Direction.UP, Direction.NORTH, Direction.SOUTH,
        Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN};

    private static void spread(ServerLevel level, Foco f) {
        if (PurificadorBlock.isProtected(level, f.origin)) return;
        var r = level.getRandom();
        int budget = (int) Math.round((Config.get(Config.FOCO_SPEED, 1.0) * Regulador.expansion(level)) * (4 + Math.min(16, f.age(level) / 3000)));
        for (int i = 0; i < budget * 3 && budget > 0; i++) {
            if (f.frontier.isEmpty()) f.frontier.add(f.origin.above().asLong());
            BlockPos from = BlockPos.of(f.frontier.get(r.nextInt(f.frontier.size())));
            BlockPos q = from.relative(WEIGHTED[r.nextInt(WEIGHTED.length)]);
            if (!level.isLoaded(q) || q.distSqr(f.origin) > 96 * 96) continue;
            BlockState s = level.getBlockState(q);
            if (s.isAir()) {
                // Cruza el hueco de la cueva y se pega a la pared del otro lado
                BlockPos wall = q.relative(Direction.getRandom(r));
                if (convertible(level.getBlockState(wall))) q = wall; else continue;
                s = level.getBlockState(q);
            }
            if (BiomasaBlock.isHiveBlock(s)) {
                if (r.nextInt(4) == 0) addFrontier(f, q, r);
                continue;
            }
            if (!convertible(s)) continue;
            // Prefiere las superficies de las cuevas; dentro de la roca maciza avanza despacio
            if (!exposed(level, q) && r.nextInt(5) != 0) continue;
            level.setBlock(q, BiomasaBlock.decoration(r, Math.max(2, Evolution.phaseAt(level, q))), 2);
            addFrontier(f, q, r);
            budget--;
        }
    }

    private static void addFrontier(Foco f, BlockPos p, RandomSource r) {
        f.frontier.add(p.asLong());
        if (f.frontier.size() > 400) f.frontier.remove(r.nextInt(f.frontier.size() / 2));
    }

    // ================= Canal hacia la superficie =================

    private static int targetRadius(ServerLevel level, Foco f) {
        if (!f.surfaced()) return 0;
        long since = level.getGameTime() - f.surfacedAt;
        return (int) Math.min(Config.get(Config.CHANNEL_MAX_RADIUS, 8), since / (long) (RADIUS_INTERVAL / Math.max(0.1, (Config.get(Config.FOCO_SPEED, 1.0) * Regulador.expansion(level)))));
    }

    /** ¿Se puede comer este bloque al abrir el canal? Todo lo natural que no sea mena, ni duro, ni de un jugador. */
    private static boolean diggable(ServerLevel level, BlockPos p, BlockState s) {
        if (s.isAir() || !s.getFluidState().isEmpty() && s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) return false;
        if (s.is(net.neoforged.neoforge.common.Tags.Blocks.ORES) || s.hasBlockEntity() || s.is(BlockTags.FEATURES_CANNOT_REPLACE)
            || s.is(Parasitafilia.FOCO.get()) || s.is(Parasitafilia.MURO.get()) || PurificadorBlock.isProtected(level, p)) return false;
        float hardness = s.getDestroySpeed(level, p);
        return hardness >= 0 && hardness < 30;
    }

    private static void channel(ServerLevel level, Foco f) {
        if (f.age(level) < CHANNEL_DELAY / Math.max(0.1, (Config.get(Config.FOCO_SPEED, 1.0) * Regulador.expansion(level)))) return;
        if (f.surfaced() && f.digY > f.top && f.radius >= targetRadius(level, f)) return;
        var r = level.getRandom();
        int budget = (int) Math.max(1, Math.round(10 * (Config.get(Config.FOCO_SPEED, 1.0) * Regulador.expansion(level))));
        int x = f.origin.getX(), z = f.origin.getZ();
        if (f.top == Integer.MIN_VALUE) f.top = topOf(level, x, z, f.radius);
        for (int guard = 0; guard < 6 && budget > 0; guard++) {
            if (f.digY > f.top) {
                // Pasada terminada: el canal llegó arriba
                if (!f.surfaced()) surfaced(level, f);
                if (f.radius < targetRadius(level, f)) {
                    f.radius++;
                    f.digY = f.origin.getY() + 1;
                    f.top = topOf(level, x, z, f.radius);
                }
                return;
            }
            int y = f.digY;
            boolean layerDone = true;
            int R = f.radius;
            for (int dx = -R - 1; dx <= R + 1 && budget > 0; dx++) for (int dz = -R - 1; dz <= R + 1 && budget > 0; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > R + 1.3) continue;
                BlockPos p = new BlockPos(x + dx, y, z + dz);
                if (!level.isLoaded(p)) continue;
                BlockState s = level.getBlockState(p);
                if (d <= R + 0.5) {
                    // Interior: primero se vuelve biomasa y después se la come
                    if (BiomasaBlock.isHiveBlock(s)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                        if (r.nextInt(6) == 0) level.playSound(null, p, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 0.8f, 0.5f);
                        budget--;
                        layerDone = false;
                    } else if (diggable(level, p, s)) {
                        level.setBlock(p, BiomasaBlock.decoration(r, 3), 2);
                        budget--;
                        layerDone = false;
                    }
                } else if (convertible(s)) {
                    // Paredes del canal forradas de carne
                    level.setBlock(p, BiomasaBlock.decoration(r, 3), 2);
                    addFrontier(f, p, r);
                    budget--;
                    layerDone = false;
                }
            }
            if (layerDone) f.digY++;
        }
    }

    /** Altura de la superficie sobre el canal: el bloque sólido más alto en el disco (sin contar agua). */
    private static int topOf(ServerLevel level, int x, int z, int radius) {
        int top = Integer.MIN_VALUE;
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++)
            if (dx * dx + dz * dz <= (radius + 0.5) * (radius + 0.5))
                top = Math.max(top, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x + dx, z + dz) - 1);
        return top;
    }

    private static BlockPos mouth(ServerLevel level, Foco f) {
        int x = f.origin.getX(), z = f.origin.getZ();
        return new BlockPos(x, Math.max(f.top, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z)), z);
    }

    private static void surfaced(ServerLevel level, Foco f) {
        f.surfacedAt = level.getGameTime();
        BlockPos m = mouth(level, f);
        // La boca del canal: la carne desborda sobre la superficie
        var r = level.getRandom();
        for (BlockPos p : BlockPos.betweenClosed(m.offset(-4, -3, -4), m.offset(4, 2, 4))) {
            BlockState s = level.getBlockState(p);
            if (convertible(s) && exposed(level, p) && r.nextInt(3) != 0) level.setBlock(p, BiomasaBlock.decoration(r, 3), 3);
        }
        Evolution.addAt(level, m, 400);
        for (var p : level.players()) if (p.distanceToSqr(m.getX(), m.getY(), m.getZ()) < 256 * 256) {
            p.sendSystemMessage(Component.translatable(f.ocean ? "parasitafilia.foco.surfaced_ocean" : "parasitafilia.foco.surfaced",
                m.getX(), m.getZ()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            level.playSound(null, p.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 1.5f, 0.6f);
        }
        Diario.log(level.getServer(), "parasitafilia.diary.foco_surfaced", m.getX(), m.getZ());
    }

    private static void died(ServerLevel level, Foco f) {
        for (var p : level.players()) if (p.distanceToSqr(f.origin.getX(), f.origin.getY(), f.origin.getZ()) < 128 * 128) {
            p.sendSystemMessage(Component.translatable("parasitafilia.foco.destroyed").withStyle(ChatFormatting.GOLD));
            Logros.award(p, "foco");
        }
        Diario.log(level.getServer(), "parasitafilia.diary.foco_destroyed", f.origin.getX(), f.origin.getZ());
    }

    /** Los jugadores cerca de un foco todavía oculto oyen latidos bajo sus pies. */
    private static void heartbeat(ServerLevel level, Foco f) {
        for (var p : level.players()) {
            double d = p.distanceToSqr(f.origin.getX(), f.origin.getY(), f.origin.getZ());
            if (d > 64 * 64) continue;
            float vol = (float) (1.0 - Math.sqrt(d) / 64.0);
            level.playSound(null, p.blockPosition().below(2), SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 0.3f + vol, 0.5f);
            if (!p.getPersistentData().getBooleanOr("pf_foco_oido", false)) {
                p.getPersistentData().putBoolean("pf_foco_oido", true);
                p.sendOverlayMessage(Component.translatable("parasitafilia.foco.heard").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
            }
        }
    }

    /** ¿Hay infección aquí? Zona en fase 1+, bioma infectado o teñido, dimensión colmena, o a menos de 96 bloques de un foco. */
    public static boolean infectedHere(ServerLevel level, BlockPos pos) {
        if (level.dimension().equals(Colmena.DIMENSION)) return true;
        if (level.dimension().equals(net.minecraft.world.level.Level.END) && EndInfeccion.infected(level.getServer())
            && (long) pos.getX() * pos.getX() + (long) pos.getZ() * pos.getZ() < (long) EndInfeccion.RADIUS * EndInfeccion.RADIUS) return true;
        if (Evolution.phaseAt(level, pos) >= 1) return true;
        var b = level.getBiome(pos);
        if (b.is(Clima.BIOMA_INFECTADO) || isWaterTier(b)) return true;
        for (BlockPos o : get(level).origins()) {
            long dx = o.getX() - pos.getX(), dz = o.getZ() - pos.getZ();
            if (dx * dx + dz * dz < 96 * 96) return true;
        }
        return false;
    }

    /** El foco pare parásitos en su cámara y, si ya salió, en la boca del canal. */
    private static void breed(ServerLevel level, Foco f) {
        if (level.getNearestPlayer(f.origin.getX(), f.origin.getY(), f.origin.getZ(), 128, false) == null) return;
        int phase = Math.max(1, Evolution.phaseAt(level, f.origin));
        BlockPos[] spots = f.surfaced() ? new BlockPos[]{f.origin.above(), mouth(level, f).above()} : new BlockPos[]{f.origin.above()};
        for (BlockPos at : spots) {
            if (!level.isLoaded(at)) continue;
            int near = level.getEntitiesOfClass(Parasite.class, new net.minecraft.world.phys.AABB(at).inflate(32), p -> true).size();
            if (near >= 3 + phase) continue;
            var type = level.getRandom().nextInt(3) == 0 ? HiveEvents.waveType(level, phase) : ParasiteEntities.RASTRERO.get();
            var mob = type.spawn(level, at, net.minecraft.world.entity.EntitySpawnReason.EVENT);
            if (mob != null) level.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.05);
        }
    }

    /** Para pruebas y comandos: envejece un foco y corre ciclos de trabajo. */
    public static String simulate(ServerLevel level, BlockPos origin, long extraAge, int cycles) {
        var data = get(level);
        for (Foco f : data.list) if (f.origin.equals(origin)) {
            f.born -= extraAge;
            if (f.surfaced()) f.surfacedAt -= extraAge;
            for (int i = 0; i < cycles; i++) { spread(level, f); channel(level, f); }
            data.setDirty();
            return "frontera=" + f.frontier.size() + " capa=" + f.digY + " cima=" + f.top + " radio=" + f.radius + " superficie=" + f.surfaced() + " oceano=" + f.ocean;
        }
        return "sin foco";
    }

    public String describe(ServerLevel level) {
        StringBuilder sb = new StringBuilder();
        for (Foco f : list) sb.append(String.format("%n  %s · %.1f días · radio %d · %s", f.origin.toShortString(), f.age(level) / 24000.0, f.radius,
            f.surfaced() ? "en superficie" : "subterráneo"));
        return sb.toString();
    }

    /** Mata los focos cercanos (dispersor atmosférico). */
    public void killNear(ServerLevel level, BlockPos pos, int radius) {
        for (var it = list.iterator(); it.hasNext(); ) {
            Foco f = it.next();
            if (f.origin.distSqr(pos) > (long) radius * radius) continue;
            if (level.isLoaded(f.origin)) level.setBlock(f.origin, Blocks.DIRT.defaultBlockState(), 3);
            it.remove();
            setDirty();
        }
    }

    // ================= Océano: el agua se tiñe =================

    public static ResourceKey<Biome> waterTier(int tier) {
        return ResourceKey.create(Registries.BIOME, Parasitafilia.id(WATER_TIERS[tier - 1]));
    }

    public static boolean isWaterTier(Holder<Biome> b) {
        for (int i = 1; i <= 4; i++) if (b.is(waterTier(i))) return true;
        return false;
    }

    private static int tierOf(Holder<Biome> b) {
        for (int i = 1; i <= 4; i++) if (b.is(waterTier(i))) return i;
        return 0;
    }

    /** Radio teñido crece con los días; la intensidad máxima sube de rosa (1) a negro (4) cada 2 días. */
    public static int tierAt(double dist, long ageTicks) {
        double days = ageTicks / 24000.0;
        double R = Math.min(192, 24 + days * 32);
        if (dist >= R) return 0;
        int maxTier = (int) Math.min(4, 1 + Math.floor(days / 2));
        return Math.max(1, (int) Math.ceil((1 - dist / R) * maxTier));
    }

    private static void tintWater(ServerLevel level, Foco f) {
        long age = f.age(level);
        double R = Math.min(192, 24 + age / 24000.0 * 32);
        int cr = (int) Math.ceil(R / 16);
        int side = cr * 2 + 1;
        var lookup = level.registryAccess().lookupOrThrow(Registries.BIOME);
        List<ChunkAccess> changed = new ArrayList<>();
        // Unos pocos chunks por ciclo, recorriendo el cuadrado en orden
        for (int n = 0; n < 6; n++) {
            int idx = f.waterCursor++ % (side * side);
            int cx = (f.origin.getX() >> 4) + idx % side - cr, cz = (f.origin.getZ() >> 4) + idx / side - cr;
            BlockPos center = new BlockPos(cx * 16 + 8, level.getSeaLevel() - 1, cz * 16 + 8);
            if (!level.isLoaded(center)) continue;
            double dist = Math.sqrt(Math.pow(center.getX() - f.origin.getX(), 2) + Math.pow(center.getZ() - f.origin.getZ(), 2));
            int tier = tierAt(dist, age);
            if (tier == 0) continue;
            var target = lookup.getOrThrow(waterTier(tier));
            ChunkAccess chunk = level.getChunk(center);
            boolean[] any = {false};
            chunk.fillBiomesFromNoise((qx, qy, qz, sampler) -> {
                Holder<Biome> current = chunk.getNoiseBiome(qx, qy, qz);
                boolean water = current.is(BiomeTags.IS_OCEAN) || current.is(BiomeTags.IS_DEEP_OCEAN) || current.is(BiomeTags.IS_RIVER) || isWaterTier(current);
                if (!water || tierOf(current) >= tier) return current;
                any[0] = true;
                return target;
            }, level.getChunkSource().randomState().sampler());
            if (any[0]) { chunk.markUnsaved(); changed.add(chunk); }
        }
        if (!changed.isEmpty()) level.getChunkSource().chunkMap.resendBiomesForChunks(changed);
    }

    /** El núcleo de un foco: late, brilla y suelta esporas. Romperlo mata el foco. */
    public static final class Bloque extends net.minecraft.world.level.block.Block {
        public Bloque(Properties p) { super(p); }

        @Override public void animateTick(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, RandomSource r) {
            if (r.nextInt(3) == 0)
                level.addParticle(net.minecraft.core.particles.ParticleTypes.CRIMSON_SPORE, pos.getX() + r.nextDouble(), pos.getY() + 1.05, pos.getZ() + r.nextDouble(), 0, 0.02, 0);
            if (r.nextInt(30) == 0)
                level.playLocalSound(pos, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 1.2f, 0.6f, false);
        }
    }

    private Focos() {}
}
