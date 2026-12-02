package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Sistemas del mundo: propagación de zonas, eventos aleatorios, jefes ambientales, contagio entre jugadores y bandos. */
public final class Mundo {
    private static long ticks;

    @SubscribeEvent
    public static void serverTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ticks++;
        if (ticks % 600 == 0 && Evolution.zonesEnabled())
            for (ServerLevel level : server.getAllLevels()) if (!Config.dimensionBlocked(level)) Zones.get(level).spread(level);
        if (ticks % 100 == 0) teams(server);
        if (ticks % 100 == 0) Clima.tickBloodMoon(server.overworld());
        if (ticks % 20 == 0) Asedios.tickSieges(server);
        if (ticks % 600 == 0 && Config.get(Config.HORDES, true)) for (ServerLevel level : server.getAllLevels()) Hordas.tick(level, ticks);
        if (ticks % 1200 == 0) for (ServerLevel level : server.getAllLevels()) Red.sampleTrends(level);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (ticks % 20 == 0 && player.level() instanceof ServerLevel l)
                Red.tickPlayer(l, player, Clima.bloodMoon(l), Clima.acidRainAt(l, player));
            if (!(player.level() instanceof ServerLevel level) || Config.dimensionBlocked(level) || player.isSpectator()) continue;
            int phase = Evolution.phaseAt(level, player.blockPosition());
            if (ticks % 40 == 0) playerContagion(level, player);
            if (ticks % 40 == 0) Clima.tickAcidRain(level, player);
            if (ticks % 40 == 0) Clima.tickBiomes(level, player);
            if (ticks % 40 == 0) Capturas.tickJar(level, player);
            if (ticks % 1200 == 0) Clima.tickVillages(level, player);
            if (ticks % 200 == 0) Asedios.tickPlayer(level, player, phase);
            if (ticks % 6000 == 0 && Config.get(Config.RANDOM_EVENTS, true) && phase >= 1 && level.getRandom().nextInt(3) == 0)
                randomEvent(level, player, phase);
            if (ticks % 12000 == 0 && phase >= 4 && level.getRandom().nextInt(4) == 0
                && level.getEntitiesOfClass(Gusano.class, player.getBoundingBox().inflate(128)).isEmpty())
                spawnWorm(level, player);
            if (ticks % 600 == 0 && phase >= 4 && player.isInWater()) formLeviathan(level, player);
        }
    }

    // ---- Contagio entre jugadores ----
    private static void playerContagion(ServerLevel level, ServerPlayer player) {
        if (!Config.get(Config.PLAYER_CONTAGION, true)) return;
        var effect = player.getEffect(Parasitafilia.CONTAGIO);
        if (effect == null || effect.getAmplifier() < 1) return;
        for (var other : level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(2), o -> o != player && !o.isCreative()))
            if (level.getRandom().nextInt(6) == 0) Parasitafilia.infect(other, player, 400, 0);
    }

    @SubscribeEvent
    public static void playerHit(LivingIncomingDamageEvent event) {
        if (!Config.get(Config.PLAYER_CONTAGION, true)) return;
        if (event.getEntity() instanceof Player victim && event.getSource().getEntity() instanceof Player attacker && attacker != victim) {
            var effect = attacker.getEffect(Parasitafilia.CONTAGIO);
            if (effect != null && effect.getAmplifier() >= 1 && attacker.getRandom().nextInt(3) == 0) Parasitafilia.infect(victim, attacker, 500, 0);
        }
    }

    // ---- Bandos: humanos y simbiontes ----
    private static void teams(MinecraftServer server) {
        var board = server.getScoreboard();
        PlayerTeam humans = team(board, "pf_humanos", "parasitafilia.team.humans", ChatFormatting.GREEN);
        PlayerTeam symbionts = team(board, "pf_simbiontes", "parasitafilia.team.symbionts", ChatFormatting.DARK_PURPLE);
        for (var p : server.getPlayerList().getPlayers()) {
            String name = p.getScoreboardName();
            var current = board.getPlayersTeam(name);
            if (current != null && current != humans && current != symbionts) continue;
            PlayerTeam wanted = Simbiosis.is(p) ? symbionts : humans;
            if (current != wanted) board.addPlayerToTeam(name, wanted);
        }
    }

    private static PlayerTeam team(net.minecraft.world.scores.Scoreboard board, String id, String key, ChatFormatting color) {
        PlayerTeam t = board.getPlayerTeam(id);
        if (t == null) {
            t = board.addPlayerTeam(id);
            t.setDisplayName(Component.translatable(key));
            t.setPlayerPrefix(Component.literal(color == ChatFormatting.GREEN ? "✚ " : "☣ ").withStyle(color));
        }
        return t;
    }

    // ---- Eventos aleatorios ----
    private static void randomEvent(ServerLevel level, ServerPlayer player, int phase) {
        switch (level.getRandom().nextInt(3)) {
            case 0 -> villageHelp(level, player, phase);
            case 1 -> refugees(level, player);
            default -> meteor(level, player, phase);
        }
    }

    private static void villageHelp(ServerLevel level, ServerPlayer player, int phase) {
        var villagers = level.getEntitiesOfClass(AbstractVillager.class, player.getBoundingBox().inflate(160));
        if (villagers.isEmpty()) { refugees(level, player); return; }
        var target = villagers.get(level.getRandom().nextInt(villagers.size()));
        for (int i = 0; i < 3 + phase; i++) {
            double a = level.getRandom().nextDouble() * Math.PI * 2;
            BlockPos column = target.blockPosition().offset((int) (Math.cos(a) * 14), 0, (int) (Math.sin(a) * 14));
            var mob = HiveEvents.waveType(level, phase).spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column), EntitySpawnReason.EVENT);
            if (mob != null) mob.setTarget(target);
        }
        player.sendSystemMessage(Component.translatable("parasitafilia.event.village", target.blockPosition().getX(), target.blockPosition().getZ())
            .withStyle(ChatFormatting.YELLOW));
        level.playSound(null, target.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 3, 0.8f);
    }

    private static void refugees(ServerLevel level, ServerPlayer player) {
        double a = level.getRandom().nextDouble() * Math.PI * 2;
        BlockPos column = player.blockPosition().offset((int) (Math.cos(a) * 18), 0, (int) (Math.sin(a) * 18));
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        for (EntityType<?> type : new EntityType<?>[]{net.minecraft.world.entity.EntityTypes.VILLAGER, net.minecraft.world.entity.EntityTypes.VILLAGER, net.minecraft.world.entity.EntityTypes.WANDERING_TRADER}) {
            var e = type.spawn(level, pos, EntitySpawnReason.EVENT);
            if (e instanceof net.minecraft.world.entity.LivingEntity l) {
                l.addEffect(new MobEffectInstance(Parasitafilia.CONTAGIO, 3600, 1));
                l.getPersistentData().putBoolean("pf_refugiado", true);
            }
        }
        player.sendSystemMessage(Component.translatable("parasitafilia.event.refugees", pos.getX(), pos.getZ()).withStyle(ChatFormatting.YELLOW));
    }

    private static void meteor(ServerLevel level, ServerPlayer player, int phase) {
        double a = level.getRandom().nextDouble() * Math.PI * 2;
        int dist = 40 + level.getRandom().nextInt(40);
        BlockPos column = player.blockPosition().offset((int) (Math.cos(a) * dist), 0, (int) (Math.sin(a) * dist));
        level.getChunkAt(column);
        BlockPos impact = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        for (BlockPos p : BlockPos.betweenClosed(impact.offset(-4, -3, -4), impact.offset(4, 3, 4))) {
            double d = Math.sqrt(p.distSqr(impact));
            if (d < 3.2) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            else if (d < 4.4 && !level.getBlockState(p).isAir()) level.setBlock(p, BiomasaBlock.decoration(level.getRandom(), 4), 2);
        }
        BlockPos core = impact.below(3);
        level.setBlock(core, Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impact.getX(), impact.getY(), impact.getZ(), 2, 1, 1, 1, 0);
        level.playSound(null, impact, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 8, 0.5f);
        var nodo = ParasiteEntities.NODO.get().spawn(level, core.above(), EntitySpawnReason.EVENT);
        Evolution.addAt(level, impact, 100L * Math.max(1, phase));
        player.sendSystemMessage(Component.translatable("parasitafilia.event.meteor", impact.getX(), impact.getZ()).withStyle(ChatFormatting.YELLOW));
        var drop = new net.minecraft.world.entity.item.ItemEntity(level, core.getX() + 0.5, core.getY() + 1.5, core.getZ() + 0.5,
            new net.minecraft.world.item.ItemStack(Parasitafilia.NUCLEO_EVOLUTIVO.get(), 2 + level.getRandom().nextInt(3)));
        level.addFreshEntity(drop);
    }

    // ---- Jefes ambientales ----
    private static void spawnWorm(ServerLevel level, ServerPlayer player) {
        BlockPos pos = player.blockPosition().offset(level.getRandom().nextInt(21) - 10, -14, level.getRandom().nextInt(21) - 10);
        var worm = ParasiteEntities.GUSANO.get().create(level, EntitySpawnReason.EVENT);
        if (worm == null) return;
        worm.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        worm.setTarget(player);
        level.addFreshEntity(worm);
        player.sendSystemMessage(Component.translatable("parasitafilia.worm.coming").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 3, 0.4f);
    }

    private static void formLeviathan(ServerLevel level, ServerPlayer player) {
        var swimmers = level.getEntitiesOfClass(InfectedMob.class, player.getBoundingBox().inflate(32),
            m -> m.isInWater() && !m.isFusing() && InfectedRoster.has(m.sourceId(), InfectedRoster.SWIM) && !InfectedRoster.has(m.sourceId(), InfectedRoster.BOSS));
        if (swimmers.size() < 6 || !level.getEntitiesOfClass(Leviatan.class, player.getBoundingBox().inflate(128)).isEmpty()
            || !level.getEntitiesOfClass(CapulloFusion.class, player.getBoundingBox().inflate(64)).isEmpty()) return;
        CapulloFusion.begin(level, swimmers.subList(0, Math.min(8, swimmers.size())), CapulloFusion.RESULT_LEVIATAN);
        player.sendSystemMessage(Component.translatable("parasitafilia.leviathan.forming").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }

    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer target) Red.startTracking(viewer, target);
    }

    // ---- Dimensión de la colmena ----
    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getTo().equals(Colmena.DIMENSION) && event.getEntity().level() instanceof ServerLevel level) Colmena.ensureArena(level);
    }

    private Mundo() {}
}
