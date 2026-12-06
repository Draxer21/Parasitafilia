package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Dispersor atmosférico: la "cura" de una colmena. Requiere investigación nivel 4.
 * Se carga con núcleos evolutivos (+1) y vacunas III (+2) hasta 8; con la mano vacía se activa.
 * Durante 2 minutos libera vacuna al aire (daña parásitos a 32 bloques, cura a los jugadores) y al terminar
 * disuelve la colmena entera de esa zona (fase 0), limpia la biomasa cercana y devuelve los biomas a su estado original.
 */
public final class Dispersor extends Block {
    public static final IntegerProperty CHARGE = IntegerProperty.create("carga", 0, 8);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("activo");
    private static final int PULSES = 60;

    public Dispersor(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(CHARGE, 0).setValue(ACTIVE, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(CHARGE, ACTIVE); }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int add = stack.is(Parasitafilia.NUCLEO_EVOLUTIVO.get()) ? 1 : stack.is(Parasitafilia.VACUNA_III.get()) ? 2 : 0;
        if (add == 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (Research.tier(player) < 4) {
            player.sendOverlayMessage(Component.translatable("parasitafilia.dispersor.research").withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        if (state.getValue(ACTIVE) || state.getValue(CHARGE) >= 8) return InteractionResult.FAIL;
        level.setBlockAndUpdate(pos, state.setValue(CHARGE, Math.min(8, state.getValue(CHARGE) + add)));
        stack.consume(1, player);
        level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1, 0.8f + state.getValue(CHARGE) * 0.08f);
        player.sendOverlayMessage(Component.translatable("parasitafilia.dispersor.charge", Math.min(8, state.getValue(CHARGE) + add)).withStyle(ChatFormatting.AQUA));
        return InteractionResult.SUCCESS;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (state.getValue(ACTIVE)) return InteractionResult.FAIL;
        if (state.getValue(CHARGE) < 8) {
            player.sendOverlayMessage(Component.translatable("parasitafilia.dispersor.charge", state.getValue(CHARGE)).withStyle(ChatFormatting.AQUA));
            return InteractionResult.SUCCESS;
        }
        level.setBlockAndUpdate(pos, state.setValue(ACTIVE, true).setValue(CHARGE, 0));
        level.scheduleTick(pos, this, 1);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 3, 0.6f);
        for (var p : ((ServerLevel) level).players()) if (p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) < 200 * 200)
            p.sendSystemMessage(Component.translatable("parasitafilia.dispersor.start").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE)) return;
        var tag = Dispersor.progress(level, pos);
        tag[0]++;
        for (int i = 0; i < 40; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * 32;
            level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5 + Math.cos(a) * r, pos.getY() + 1 + random.nextDouble() * 20, pos.getZ() + 0.5 + Math.sin(a) * r, 1, 0, 0.05, 0, 0.02);
        }
        level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 15, 0.3, 2, 0.3, 0.15);
        for (var p : level.getEntitiesOfClass(Parasite.class, new AABB(pos).inflate(32)))
            if (!(p instanceof JefeBase)) p.hurtServer(level, level.damageSources().magic(), 4);
        for (var pl : level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(32))) pl.removeEffect(Parasitafilia.CONTAGIO);
        if (tag[0] >= PULSES) {
            finish(level, pos);
            level.setBlockAndUpdate(pos, state.setValue(ACTIVE, false));
            PROGRESS.remove(pos.immutable());
            return;
        }
        level.scheduleTick(pos, this, 40);
    }

    private static final java.util.Map<BlockPos, int[]> PROGRESS = new java.util.HashMap<>();
    private static int[] progress(ServerLevel level, BlockPos pos) { return PROGRESS.computeIfAbsent(pos.immutable(), k -> new int[1]); }

    private static void finish(ServerLevel level, BlockPos pos) {
        Zones.get(level).cleanse(level, pos);
        int cleaned = 0;
        for (BlockPos b : BlockPos.betweenClosed(pos.offset(-24, -8, -24), pos.offset(24, 8, 24)))
            if (BiomasaBlock.isHiveBlock(level.getBlockState(b))) { level.setBlock(b, Blocks.DIRT.defaultBlockState(), 2); cleaned++; }
        Focos.get(level).killNear(level, pos, 64);
        Clima.restoreBiomes(level, pos, 4);
        level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 3, 1.2f);
        for (var p : level.players()) if (p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) < 300 * 300) {
            p.sendSystemMessage(Component.translatable("parasitafilia.dispersor.done").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            Logros.award(p, "cura");
        }
        Diario.log(level.getServer(), "parasitafilia.diary.cure", pos.getX(), pos.getZ());
    }
}
