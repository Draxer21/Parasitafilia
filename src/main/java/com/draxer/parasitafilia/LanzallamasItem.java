package com.draxer.parasitafilia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lanzallamas: mantén clic derecho para lanzar fuego en cono (6 bloques). Quema biomasa. Se recarga con polvo de blaze en el yunque. */
public final class LanzallamasItem extends Item {
    public LanzallamasItem(Properties properties) { super(properties); }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (stack.getDamageValue() >= stack.getMaxDamage() - 1) return InteractionResult.FAIL;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 72000; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.NONE; }

    @Override public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel server)) return;
        Vec3 look = user.getLookAngle();
        Vec3 eye = user.getEyePosition().add(look.scale(0.6)).add(0, -0.2, 0);
        for (int i = 0; i < 6; i++) {
            Vec3 v = look.scale(0.6 + user.getRandom().nextDouble() * 0.3).add(user.getRandom().nextGaussian() * 0.06, user.getRandom().nextGaussian() * 0.06, user.getRandom().nextGaussian() * 0.06);
            server.sendParticles(ParticleTypes.FLAME, eye.x, eye.y, eye.z, 0, v.x, v.y, v.z, 1);
        }
        if (remaining % 4 == 0) {
            if (remaining % 8 == 0) user.playSound(SoundEvents.BLAZE_SHOOT, 0.5f, 0.6f + user.getRandom().nextFloat() * 0.2f);
            AABB area = user.getBoundingBox().expandTowards(look.scale(6)).inflate(1.2);
            for (var target : server.getEntitiesOfClass(LivingEntity.class, area, e -> e != user && e.isAlive())) {
                Vec3 to = target.getBoundingBox().getCenter().subtract(eye);
                if (to.length() > 6.5 || to.normalize().dot(look) < 0.8) continue;
                target.igniteForSeconds(5);
                target.hurtServer(server, Fuego.source(server, user, user), target instanceof Parasite ? 3.5f : 2f);
            }
            for (int d = 1; d <= 6; d++) {
                BlockPos p = BlockPos.containing(eye.add(look.scale(d)));
                Fuego.burnBiomass(server, p);
                Fuego.burnBiomass(server, p.below());
            }
        }
        if (remaining % 10 == 0) stack.hurtAndBreak(1, user, user.getUsedItemHand());
        if (stack.getDamageValue() >= stack.getMaxDamage() - 1) user.stopUsingItem();
    }
}
