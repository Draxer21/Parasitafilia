package com.draxer.parasitafilia;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Asedios: en zonas de fase 4+, la colmena localiza la base del jugador (el chunk donde más bloques ha colocado),
 * avisa con antelación y ataca en 3 oleadas con Excavadores, Alados y un Comandante de asedio.
 * Matar al comandante dispersa las oleadas restantes.
 */
public final class Asedios {
    private static final String BASE = "pf_base_bloques", SIEGE_AT = "pf_asedio_en";
    private static final int WARNING_TICKS = 12000;

    /** Asedios en curso: jugador → estado. */
    private static final Map<UUID, Siege> ACTIVE = new HashMap<>();
    private static final class Siege {
        BlockPos base; int wave; long nextWave; UUID commander; final List<UUID> mobs = new ArrayList<>();
    }

    /** Cuenta bloques colocados por chunk para encontrar la base. */
    @SubscribeEvent
    public static void placed(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        var pos = event.getPos();
        String key = (pos.getX() >> 4) + "," + (pos.getZ() >> 4) + "," + p.level().dimension().identifier();
        CompoundTag counts = p.getPersistentData().getCompoundOrEmpty(BASE);
        counts.putInt(key, counts.getIntOr(key, 0) + 1);
        if (counts.size() > 64) {
            // Conserva solo los chunks con más bloques
            String weakest = null; int min = Integer.MAX_VALUE;
            for (String k : counts.keySet()) { int v = counts.getIntOr(k, 0); if (v < min) { min = v; weakest = k; } }
            if (weakest != null) counts.remove(weakest);
        }
        p.getPersistentData().put(BASE, counts);
    }

    /** Base del jugador en su dimensión actual (o null si aún no tiene ≥80 bloques en un chunk). */
    public static BlockPos base(ServerPlayer p) {
        CompoundTag counts = p.getPersistentData().getCompoundOrEmpty(BASE);
        String dim = p.level().dimension().identifier().toString();
        String best = null; int max = 79;
        for (String k : counts.keySet()) {
            int v = counts.getIntOr(k, 0);
            if (v > max && k.endsWith("," + dim)) { max = v; best = k; }
        }
        if (best == null) return null;
        String[] parts = best.split(",");
        int cx = Integer.parseInt(parts[0]), cz = Integer.parseInt(parts[1]);
        return new BlockPos(cx * 16 + 8, p.getBlockY(), cz * 16 + 8);
    }

    /** Programa asedios (cada 10 s por jugador). */
    static void tickPlayer(ServerLevel level, ServerPlayer p, int phaseHere) {
        if (!Config.get(Config.SIEGES, true) || p.isCreative() || ACTIVE.containsKey(p.getUUID())) return;
        long now = level.getGameTime();
        long at = p.getPersistentData().getLongOr(SIEGE_AT, 0L);
        BlockPos base = base(p);
        if (base == null) return;
        if (at > 0 && now >= at) {
            p.getPersistentData().putLong(SIEGE_AT, 0L);
            if (p.distanceToSqr(base.getX(), p.getY(), base.getZ()) < 128 * 128) start(level, p, base);
            else {
                // No estabas: la colmena infesta tu base
                BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base);
                BiomasaBlock.seed(level, ground, 40);
                p.sendSystemMessage(Component.translatable("parasitafilia.siege.missed", base.getX(), base.getZ()).withStyle(ChatFormatting.DARK_RED));
            }
            return;
        }
        if (at == 0 && Evolution.phaseAt(level, base) >= 4 && (Clima.bloodMoon(level) && Focos.infectedHere(level, base) || level.getRandom().nextInt(120) == 0)) {
            p.getPersistentData().putLong(SIEGE_AT, now + WARNING_TICKS);
            Avisos.title(p, Component.translatable("parasitafilia.siege.warn.title").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                Component.translatable("parasitafilia.siege.warn.sub", base.getX(), base.getZ()).withStyle(ChatFormatting.RED), 20, 80, 20);
            level.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.5f, 0.6f);
        }
    }

    private static void start(ServerLevel level, ServerPlayer p, BlockPos base) {
        Siege s = new Siege();
        s.base = base;
        s.nextWave = level.getGameTime();
        ACTIVE.put(p.getUUID(), s);
        Avisos.title(p, Component.translatable("parasitafilia.siege.start.title").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
            Component.translatable("parasitafilia.siege.start.sub").withStyle(ChatFormatting.RED), 10, 60, 20);
        level.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3f, 0.5f);
        Diario.log(level.getServer(), "parasitafilia.diary.siege", p.getName(), base.getX(), base.getZ());
    }

    /** Oleadas de los asedios en curso (cada segundo). */
    static void tickSieges(MinecraftServer server) {
        for (var it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Siege s = e.getValue();
            if (p == null || !(p.level() instanceof ServerLevel level)) { it.remove(); continue; }
            s.mobs.removeIf(id -> !(level.getEntity(id) instanceof Parasite m) || !m.isAlive());
            boolean commanderDead = s.commander != null && !(level.getEntity(s.commander) instanceof Parasite c && c.isAlive());
            if (commanderDead) {
                it.remove();
                p.sendSystemMessage(Component.translatable("parasitafilia.siege.broken").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                Diario.log(server, "parasitafilia.diary.siege_won", p.getName());
                for (var id : s.mobs) if (level.getEntity(id) instanceof Parasite m) m.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 400, 1));
                continue;
            }
            if (s.wave >= 3) {
                if (s.mobs.isEmpty()) {
                    it.remove();
                    p.sendSystemMessage(Component.translatable("parasitafilia.siege.survived").withStyle(ChatFormatting.GOLD));
                }
                continue;
            }
            if (level.getGameTime() < s.nextWave) continue;
            s.wave++;
            s.nextWave = level.getGameTime() + 800;
            int phase = Math.max(4, Evolution.phaseAt(level, s.base));
            int count = 4 + phase + s.wave * 2;
            for (int i = 0; i < count; i++) {
                double a = level.getRandom().nextDouble() * Math.PI * 2;
                BlockPos col = s.base.offset((int) (Math.cos(a) * 26), 0, (int) (Math.sin(a) * 26));
                BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, col);
                EntityType<? extends Parasite> type = i < 2 ? ParasiteEntities.EXCAVADOR.get() : i < 4 ? ParasiteEntities.ALADO.get() : HiveEvents.waveType(level, phase);
                var mob = type.spawn(level, pos, EntitySpawnReason.EVENT);
                if (mob != null) { mob.setPersistenceRequired(); mob.setTarget(p); s.mobs.add(mob.getUUID()); }
            }
            if (s.wave == 3) {
                double a = level.getRandom().nextDouble() * Math.PI * 2;
                BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s.base.offset((int) (Math.cos(a) * 22), 0, (int) (Math.sin(a) * 22)));
                var cmd = ParasiteEntities.BRUTO.get().spawn(level, pos, EntitySpawnReason.EVENT);
                if (cmd != null) {
                    cmd.mutate(Mutation.COMANDANTE.bit() | Mutation.BLINDADO.bit());
                    cmd.setCustomName(Component.translatable("parasitafilia.siege.commander").withStyle(ChatFormatting.DARK_RED));
                    cmd.setPersistenceRequired();
                    cmd.setTarget(p);
                    s.commander = cmd.getUUID();
                    s.mobs.add(cmd.getUUID());
                    Avisos.bossIntro(p, cmd);
                }
            }
            p.sendOverlayMessage(Component.translatable("parasitafilia.siege.wave", s.wave).withStyle(ChatFormatting.RED));
            level.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2f, 0.6f + s.wave * 0.1f);
        }
    }

    private Asedios() {}
}
