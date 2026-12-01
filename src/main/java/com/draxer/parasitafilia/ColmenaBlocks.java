package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Bloques que la colmena hace crecer dentro de la biomasa. */
public final class ColmenaBlocks {
    /** Ojo de la colmena: vigila; si ve a un jugador cerca, avisa a los parásitos de 24 bloques. */
    public static final class Ojo extends Block {
        public Ojo(Properties p) { super(p); }

        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            if (!level.isClientSide()) level.scheduleTick(pos, this, 40);
        }

        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            var player = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, p -> p instanceof Player pl
                && !pl.isCreative() && !pl.isSpectator() && !Parasite.isOneOfThem(pl));
            if (player instanceof Player target) {
                int alerted = 0;
                for (var p : level.getEntitiesOfClass(Parasite.class, new AABB(pos).inflate(24), p -> p.getTarget() == null)) {
                    p.setTargetQuietly(target);
                    alerted++;
                }
                if (alerted > 0) level.playSound(null, pos, ParasiteSounds.SUSURRO.get(), SoundSource.HOSTILE, 1, 0.6f);
                level.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.01);
            }
            level.scheduleTick(pos, this, 60);
        }
    }

    /** Saco de esporas: revienta al pisarlo o romperlo, soltando una nube de contagio y larvas. */
    public static final class Saco extends Block {
        public Saco(Properties p) { super(p); }

        @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (level instanceof ServerLevel server && entity instanceof LivingEntity living && !(living instanceof Parasite)
                && !(living instanceof Player p && (p.isCreative() || p.isSpectator()))) burst(server, pos);
            super.stepOn(level, pos, state, entity);
        }

        @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            if (level instanceof ServerLevel server && !player.isCreative()) burst(server, pos);
            return super.playerWillDestroy(level, pos, state, player);
        }

        static void burst(ServerLevel level, BlockPos pos) {
            if (!level.getBlockState(pos).is(Parasitafilia.SACO.get())) return;
            level.setBlockAndUpdate(pos, Parasitafilia.BIOMASA.get().defaultBlockState());
            var cloud = new AreaEffectCloud(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
            cloud.setRadius(2.5f);
            cloud.setDuration(160);
            cloud.setRadiusPerTick(-0.01f);
            cloud.setCustomParticle(ParticleTypes.SPORE_BLOSSOM_AIR);
            cloud.addEffect(new MobEffectInstance(Parasitafilia.CONTAGIO, 400, 0));
            level.addFreshEntity(cloud);
            int n = 1 + level.getRandom().nextInt(2);
            for (int i = 0; i < n; i++) ParasiteEntities.RASTRERO.get().spawn(level, pos.above(), EntitySpawnReason.MOB_SUMMONED);
            level.playSound(null, pos, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 1.5f, 0.5f);
            level.playSound(null, pos, ParasiteSounds.ESTALLIDO.get(), SoundSource.HOSTILE, 1, 1);
        }
    }

    private ColmenaBlocks() {}
}
