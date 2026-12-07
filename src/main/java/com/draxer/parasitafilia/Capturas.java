package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;

/** Frasco de captura, neutralizador de olor y escáner de campo. */
public final class Capturas {
    /** Frasco vacío: clic derecho sobre un Rastrero herido (≤50 % de vida) para atraparlo. */
    public static final class Frasco extends Item {
        public Frasco(Properties p) { super(p); }

        @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            if (!(target instanceof Rastrero r)) return InteractionResult.PASS;
            if (r.getHealth() > r.getMaxHealth() / 2) {
                if (!player.level().isClientSide()) player.sendOverlayMessage(Component.translatable("parasitafilia.jar.too_strong").withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }
            if (player.level() instanceof ServerLevel level) {
                r.discard();
                stack.consume(1, player);
                if (!player.getInventory().add(new ItemStack(Parasitafilia.FRASCO_LLENO.get()))) player.drop(new ItemStack(Parasitafilia.FRASCO_LLENO.get()), false);
                level.playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1, 0.8f);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Frasco con un Rastrero: se agita cerca de parásitos; vale 20 de investigación; clic sobre un bloque lo libera. */
    public static final class FrascoLleno extends Item {
        public FrascoLleno(Properties p) { super(p); }

        @Override public InteractionResult useOn(UseOnContext ctx) {
            if (ctx.getLevel() instanceof ServerLevel level) {
                ParasiteEntities.RASTRERO.get().spawn(level, ctx.getClickedPos().above(), EntitySpawnReason.MOB_SUMMONED);
                ctx.getItemInHand().consume(1, ctx.getPlayer());
                if (ctx.getPlayer() != null) ctx.getPlayer().getInventory().add(new ItemStack(Parasitafilia.FRASCO.get()));
                level.playSound(null, ctx.getClickedPos(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1, 0.8f);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** El frasco lleno se agita si hay parásitos a 24 bloques (cada 2 s). */
    static void tickJar(ServerLevel level, ServerPlayer p) {
        if (!p.getInventory().contains(new ItemStack(Parasitafilia.FRASCO_LLENO.get()))) return;
        int n = level.getEntitiesOfClass(Parasite.class, p.getBoundingBox().inflate(24), e -> !(e instanceof CapulloFusion)).size();
        if (n == 0) return;
        p.sendOverlayMessage(Component.translatable("parasitafilia.jar.shakes", n).withStyle(ChatFormatting.YELLOW));
        level.playSound(null, p.blockPosition(), SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 0.4f, 1.6f + Math.min(n, 10) * 0.05f);
    }

    /** Efecto "Sin olor": los parásitos solo te detectan a 5 bloques (salvo que los ataques). */
    public static final class SinOlor extends MobEffect {
        public SinOlor() { super(MobEffectCategory.BENEFICIAL, 0x9BD8C8); }
    }

    /** Neutralizador de olor: se bebe al instante. */
    public static final class Neutralizador extends Item {
        public Neutralizador(Properties p) { super(p); }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide()) {
                player.addEffect(new MobEffectInstance(Parasitafilia.SIN_OLOR, 6000, 0));
                player.getItemInHand(hand).consume(1, player);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS, 1, 1.2f);
                if (!player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE)))
                    player.drop(new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE), false);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Escáner de campo: apunta a un parásito (24 bloques) y muestra vida, evolución, mutaciones y debilidad. */
    public static final class Escaner extends Item {
        public Escaner(Properties p) { super(p); }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
            if (player.isShiftKeyDown()) {
                // Pulso: marca con brillo a todos los parásitos a 32 bloques durante 10 s (lo ve todo el equipo)
                var found = sl.getEntitiesOfClass(Parasite.class, player.getBoundingBox().inflate(32), e -> !(e instanceof CapulloFusion));
                for (var e : found) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 200, 0, false, false));
                sl.playSound(null, player.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 1.5f, 0.6f);
                sl.sendParticles(ParticleTypes.SCULK_CHARGE_POP, player.getX(), player.getY(1.0), player.getZ(), 30, 2, 1, 2, 0.1);
                player.sendOverlayMessage(Component.translatable("parasitafilia.scanner.pulse", found.size()).withStyle(ChatFormatting.AQUA));
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 600);
                return InteractionResult.SUCCESS;
            }
            var eye = player.getEyePosition();
            var end = eye.add(player.getLookAngle().scale(24));
            EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(player, eye, end,
                new AABB(eye, end).inflate(1), e -> e instanceof Parasite, 24 * 24);
            if (hit == null || !(hit.getEntity() instanceof Parasite p)) {
                player.sendOverlayMessage(Component.translatable("parasitafilia.scanner.none").withStyle(ChatFormatting.GRAY));
                return InteractionResult.SUCCESS;
            }
            String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(p.getType()).getPath();
            var msg = Component.translatable("parasitafilia.scanner.header").withStyle(ChatFormatting.AQUA).copy()
                .append(Component.literal("\n")).append(p.getDisplayName())
                .append(Component.literal("\n")).append(Component.translatable("parasitafilia.scanner.health", Math.round(p.getHealth()), Math.round(p.getMaxHealth())))
                .append(Component.literal("\n")).append(Component.translatable("parasitafilia.scanner.stage", Component.translatable("parasitafilia.evo." + p.evoStage())))
                .append(Component.literal("\n")).append(Component.translatable("parasitafilia.scanner.mutations",
                    p.mutations() == 0 ? Component.translatable("parasitafilia.scanner.none_mut") : Mutation.describe(p.mutations())))
                .append(Component.literal("\n")).append(Component.translatable(HerramientasItems.Bestiario.weaknessKey(id)));
            player.sendSystemMessage(msg);
            ((ServerLevel) level).sendParticles(ParticleTypes.GLOW, p.getX(), p.getY(1.1), p.getZ(), 10, 0.3, 0.3, 0.3, 0);
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 20);
            return InteractionResult.SUCCESS;
        }
    }

    private Capturas() {}
}
