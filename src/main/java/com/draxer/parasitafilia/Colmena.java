package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Dimensión de la colmena: portal de carne, arena del Corazón y viaje de ida y vuelta. */
public final class Colmena {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Parasitafilia.id("colmena"));
    public static final BlockPos ARENA = new BlockPos(0, 24, 0);

    /** Portal de carne: al pisarlo viaja a la colmena (o de vuelta a casa desde ella). */
    public static final class Portal extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);
        public Portal(Properties p) { super(p); }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

        @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (entity instanceof ServerPlayer player && level instanceof ServerLevel server) travel(server, player);
            super.stepOn(level, pos, state, entity);
        }

        @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(3) == 0)
                level.addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, pos.getX() + random.nextDouble(), pos.getY() + 0.8, pos.getZ() + random.nextDouble(), 0, 0.05, 0);
            if (random.nextInt(6) == 0)
                level.addParticle(ParticleTypes.SQUID_INK, pos.getX() + random.nextDouble(), pos.getY() + 0.8, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
        }
    }

    static void travel(ServerLevel from, ServerPlayer player) {
        long now = from.getGameTime();
        if (player.getPersistentData().getLongOr("pf_portal_cd", 0L) > now) return;
        player.getPersistentData().putLong("pf_portal_cd", now + 100);
        var server = from.getServer();
        if (from.dimension().equals(DIMENSION)) {
            player.teleport(player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.PLAY_PORTAL_SOUND));
            return;
        }
        ServerLevel hive = server.getLevel(DIMENSION);
        if (hive == null) return;
        ensureArena(hive);
        player.getPersistentData().putLong("pf_portal_cd", now + 100);
        player.teleport(new TeleportTransition(hive, Vec3.atBottomCenterOf(ARENA.offset(0, 1, 14)), Vec3.ZERO, 180, 0, TeleportTransition.PLAY_PORTAL_SOUND));
        player.sendSystemMessage(Component.translatable("parasitafilia.hive.enter").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
    }

    /** Prepara la arena: zona en fase 5, el Corazón (si no está) y el portal de regreso. */
    public static void ensureArena(ServerLevel hive) {
        hive.getChunkAt(ARENA);
        if (Zones.get(hive).phaseAt(ARENA) < 5) Zones.get(hive).setPhase(hive, ARENA, 5);
        if (hive.getEntitiesOfClass(CorazonColmena.class, new AABB(ARENA).inflate(96)).isEmpty()) {
            var heart = ParasiteEntities.CORAZON.get().create(hive, EntitySpawnReason.STRUCTURE);
            if (heart != null) {
                heart.snapTo(ARENA.getX() + 0.5, ARENA.getY() + 1, ARENA.getZ() + 0.5, 0, 0);
                hive.addFreshEntity(heart);
            }
        }
        buildReturnPortal(hive, ARENA.offset(0, 0, 20));
        // Plataforma de llegada
        for (int x = -2; x <= 2; x++) for (int z = 12; z <= 16; z++)
            hive.setBlockAndUpdate(ARENA.offset(x, 0, z), Parasitafilia.TENDONES.get().defaultBlockState());
    }

    /** Portal de 3×3 rodeado de tendones, a ras del suelo. */
    public static void buildReturnPortal(ServerLevel level, BlockPos center) {
        BlockPos c = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center).below();
        build(level, c);
    }

    static void build(Level level, BlockPos c) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            BlockPos p = c.offset(x, 0, z);
            boolean inner = Math.abs(x) <= 1 && Math.abs(z) <= 1;
            level.setBlockAndUpdate(p, inner ? Parasitafilia.PORTAL.get().defaultBlockState() : Parasitafilia.TENDONES.get().defaultBlockState());
            for (int y = 1; y <= 2; y++) if (!level.getBlockState(p.above(y)).isAir()) level.removeBlock(p.above(y), false);
        }
    }

    /** Corazón de la Reina: úsalo sobre tejido de la colmena en una zona de fase 5 para abrir el portal. */
    public static final class CorazonReinaItem extends Item {
        public CorazonReinaItem(Properties p) { super(p); }

        @Override public InteractionResult useOn(UseOnContext ctx) {
            Level level = ctx.getLevel();
            BlockPos pos = ctx.getClickedPos();
            var player = ctx.getPlayer();
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            boolean creative = player != null && player.isCreative();
            if (!BiomasaBlock.isHiveBlock(level.getBlockState(pos)) || (!creative && Evolution.phaseAt(server, pos) < 5)) {
                if (player != null) player.sendOverlayMessage(Component.translatable("parasitafilia.portal.need").withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }
            build(level, pos);
            level.playSound(null, pos, ParasiteSounds.RUGIDO_REINA.get(), SoundSource.BLOCKS, 3, 0.5f);
            server.sendParticles(ParticleTypes.EXPLOSION, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 3, 1, 0.5, 1, 0);
            ctx.getItemInHand().consume(1, player);
            return InteractionResult.SUCCESS;
        }
    }

    private Colmena() {}
}
