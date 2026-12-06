package com.draxer.parasitafilia;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Clima y transformación del mundo: luna de sangre, lluvia ácida, biomas infectados, agujas y aldeas colmena. */
public final class Clima {
    public static final ResourceKey<Biome> BIOMA_INFECTADO = ResourceKey.create(Registries.BIOME, Parasitafilia.id("infectado"));
    private static boolean announcedMoon;

    // ---- Luna de sangre ----
    /** Cada N noches (configurable), en el Overworld: más parásitos, evolución doble y mente colmena en cualquier fase. */
    public static boolean bloodMoon(ServerLevel level) {
        if (!Config.get(Config.BLOOD_MOON, true) || !level.dimension().equals(Level.OVERWORLD)) return false;
        long day = level.getOverworldClockTime() / 24000L;
        int every = Config.get(Config.BLOOD_MOON_EVERY, 8);
        return day > 0 && day % every == every - 1 && level.isDarkOutside();
    }

    static void tickBloodMoon(ServerLevel level) {
        boolean on = bloodMoon(level);
        if (on && !announcedMoon) {
            announcedMoon = true;
            for (var p : level.players()) {
                Avisos.title(p, Component.translatable("parasitafilia.bloodmoon.title").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                    Component.translatable("parasitafilia.bloodmoon.sub").withStyle(ChatFormatting.RED), 20, 80, 30);
                level.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6f, 0.4f);
            }
            Diario.log(level.getServer(), "parasitafilia.diary.bloodmoon");
        } else if (!on && announcedMoon) {
            announcedMoon = false;
            for (var p : level.players()) p.sendOverlayMessage(Component.translatable("parasitafilia.bloodmoon.end").withStyle(ChatFormatting.GRAY));
        }
    }

    // ---- Lluvia ácida ----
    public static boolean acidRainAt(ServerLevel level, ServerPlayer p) {
        return Config.get(Config.ACID_RAIN, true) && level.isRaining() && Evolution.phaseAt(level, p.blockPosition()) >= 4;
    }

    static void tickAcidRain(ServerLevel level, ServerPlayer p) {
        if (!acidRainAt(level, p) || p.isCreative() || p.isSpectator()) return;
        BlockPos head = p.blockPosition().above();
        if (!level.isRainingAt(head)) return;
        if (!p.getItemBySlot(EquipmentSlot.HEAD).is(Parasitafilia.CASCO_QUITINA.get())) {
            p.hurtServer(level, level.damageSources().magic(), 1);
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                var stack = p.getItemBySlot(slot);
                if (!stack.isEmpty() && stack.isDamageableItem() && !QuitinaArmor.isChitin(stack)) stack.hurtAndBreak(1, p, slot);
            }
            p.sendOverlayMessage(Component.translatable("parasitafilia.acidrain.burn").withStyle(ChatFormatting.GREEN));
        }
        // Pudre cultivos a la intemperie
        RandomSource r = level.getRandom();
        for (int i = 0; i < 6; i++) {
            BlockPos c = p.blockPosition().offset(r.nextInt(17) - 8, r.nextInt(5) - 2, r.nextInt(17) - 8);
            if (level.getBlockState(c).is(BlockTags.CROPS) && level.isRainingAt(c)) level.setBlockAndUpdate(c, Blocks.DEAD_BUSH.defaultBlockState());
        }
    }

    // ---- Biomas infectados y agujas ----
    static void tickBiomes(ServerLevel level, ServerPlayer p) {
        if (!Config.get(Config.INFECTED_BIOMES, true) || level.dimension().equals(Colmena.DIMENSION)) return;
        RandomSource r = level.getRandom();
        BlockPos probe = p.blockPosition().offset((r.nextInt(7) - 3) * 16, 0, (r.nextInt(7) - 3) * 16);
        if (Evolution.phaseAt(level, probe) < 3) return;
        if (!level.isLoaded(probe)) return;
        if (level.getBiome(probe).is(BIOMA_INFECTADO)) return;
        Holder<Biome> infected = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(BIOMA_INFECTADO);
        ChunkAccess chunk = level.getChunk(probe);
        // El agua (océanos, ríos y mareas de un foco) la tiñe el foco, no la zona
        chunk.fillBiomesFromNoise((x, y, z, sampler) -> {
            Holder<Biome> cur = chunk.getNoiseBiome(x, y, z);
            return cur.is(net.minecraft.tags.BiomeTags.IS_OCEAN) || cur.is(net.minecraft.tags.BiomeTags.IS_DEEP_OCEAN)
                || cur.is(net.minecraft.tags.BiomeTags.IS_RIVER) || Focos.isWaterTier(cur) ? cur : infected;
        }, level.getChunkSource().randomState().sampler());
        chunk.markUnsaved();
        level.getChunkSource().chunkMap.resendBiomesForChunks(List.of(chunk));
        if (r.nextInt(5) == 0) spire(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            probe.offset(r.nextInt(16) - 8, 0, r.nextInt(16) - 8)), r);
    }

    /** Devuelve los chunks de alrededor a su bioma original (vacuna atmosférica). */
    public static void restoreBiomes(ServerLevel level, BlockPos center, int chunkRadius) {
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        List<ChunkAccess> changed = new java.util.ArrayList<>();
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
            BlockPos p = center.offset(dx * 16, 0, dz * 16);
            if (!level.isLoaded(p)) continue;
            var sea = level.getBiome(p.atY(level.getSeaLevel() - 1));
            if (!level.getBiome(p).is(BIOMA_INFECTADO) && !sea.is(BIOMA_INFECTADO) && !Focos.isWaterTier(sea)) continue;
            ChunkAccess chunk = level.getChunk(p);
            chunk.fillBiomesFromNoise(source::getNoiseBiome, sampler);
            chunk.markUnsaved();
            changed.add(chunk);
        }
        if (!changed.isEmpty()) level.getChunkSource().chunkMap.resendBiomesForChunks(changed);
    }

    /** Aguja de carne: columna de tendones y biomasa coronada por un ojo de la colmena. */
    public static void spire(ServerLevel level, BlockPos base, RandomSource r) {
        if (!level.getBlockState(base.below()).isSolid()) return;
        int h = 6 + r.nextInt(9);
        for (int y = 0; y < h; y++) {
            BlockPos p = base.above(y);
            if (!level.getBlockState(p).canBeReplaced() && !level.getBlockState(p).isAir()) break;
            level.setBlockAndUpdate(p, (y % 3 == 0 ? Parasitafilia.BIOMASA : Parasitafilia.TENDONES).get().defaultBlockState());
            if (y < h / 2 && r.nextInt(3) == 0) {
                var side = p.relative(net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(r));
                if (level.getBlockState(side).isAir()) level.setBlockAndUpdate(side, Parasitafilia.TENDONES.get().defaultBlockState());
            }
            if (y == h - 1) level.setBlockAndUpdate(p.above(), Parasitafilia.OJO.get().defaultBlockState());
        }
    }

    // ---- Aldeas colmena ----
    static void tickVillages(ServerLevel level, ServerPlayer p) {
        var area = p.getBoundingBox().inflate(48);
        var infectedVillagers = level.getEntitiesOfClass(InfectedMob.class, area,
            m -> m.sourceId().equals("villager") || m.sourceId().equals("zombie_villager"));
        if (infectedVillagers.size() < 3) return;
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.npc.villager.AbstractVillager.class, area).isEmpty()) return;
        BlockPos center = infectedVillagers.get(0).blockPosition();
        var diary = Diario.get(level.getServer());
        long key = (((long) (center.getX() >> 4)) << 32) | ((center.getZ() >> 4) & 0xffffffffL);
        if (!diary.markVillage(key)) return;
        RandomSource r = level.getRandom();
        int converted = 0;
        for (int i = 0; i < 1500 && converted < 260; i++) {
            BlockPos b = center.offset(r.nextInt(49) - 24, r.nextInt(13) - 4, r.nextInt(49) - 24);
            var st = level.getBlockState(b);
            if (st.is(BlockTags.PLANKS) || st.is(BlockTags.LOGS) || st.is(Blocks.COBBLESTONE) || st.is(Blocks.GLASS_PANE)
                || st.is(BlockTags.WOOL) || st.is(Blocks.DIRT_PATH) || st.is(Blocks.MOSSY_COBBLESTONE) || st.is(BlockTags.TERRACOTTA)) {
                level.setBlockAndUpdate(b, BiomasaBlock.decoration(r, 4));
                converted++;
            }
        }
        ParasiteEntities.NODO.get().spawn(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center), EntitySpawnReason.EVENT);
        for (var pl : level.players()) if (pl.distanceToSqr(center.getX(), center.getY(), center.getZ()) < 160 * 160)
            pl.sendSystemMessage(Component.translatable("parasitafilia.village.fallen", center.getX(), center.getZ()).withStyle(ChatFormatting.DARK_RED));
        Diario.log(level.getServer(), "parasitafilia.diary.village", center.getX(), center.getZ());
    }

    private Clima() {}
}
