package com.draxer.parasitafilia;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Contagio → asimilación, puntos de evolución, mejoras por fase y comando /parasitafilia. */
public final class InfectionEvents {
    private static final Identifier BONUS_HEALTH = Parasitafilia.id("phase_health");
    private static final Identifier BONUS_DAMAGE = Parasitafilia.id("phase_damage");

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        var server = level.getServer();
        var evolution = Evolution.get(server);
        var killer = event.getSource().getEntity();

        if (victim instanceof Parasite parasite) {
            if (killer instanceof Player player) {
                evolution.add(server, -2);
                Research.recordKill(player, parasite);
                int chance = parasite instanceof InfectedBoss || parasite instanceof Reina ? 1 : parasite instanceof Nodo ? 1 : 4;
                if (victim.getRandom().nextInt(chance) == 0)
                    victim.spawnAtLocation(level, new net.minecraft.world.item.ItemStack(Parasitafilia.MUESTRA.get(),
                        parasite instanceof InfectedBoss || parasite instanceof Reina ? 16 : parasite instanceof Nodo ? 4 : 1));
            }
            if (evolution.phase() >= 2 && victim.getRandom().nextInt(4) == 0) BiomasaBlock.seed(level, victim.blockPosition(), 2 + evolution.phase());
            return;
        }
        if (victim instanceof ArmorStand) return;

        if (killer instanceof Parasite parasite) {
            evolution.add(server, victim instanceof Player ? parasite.killValue() * 5L : parasite.killValue());
            parasite.onDevour(level, victim);
        }

        boolean infected = victim.hasEffect(Parasitafilia.CONTAGIO) || killer instanceof Parasite;
        if (!infected || Config.dimensionBlocked(level)) return;
        var victimId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        if (Config.get(Config.NO_INFECT, java.util.List.<String>of()).contains(victimId)) return;
        assimilate(level, victim);
        evolution.add(server, 25);
    }

    /** El cuerpo de la víctima se levanta como forma parasitaria. */
    private static void assimilate(ServerLevel level, LivingEntity victim) {
        EntityType<? extends Parasite> form;
        int count = 1;
        EntityType<InfectedMob> infected = ParasiteEntities.infectedFor(victim.getType());
        if (infected != null) {
            form = infected;
        } else if (victim instanceof Player || victim instanceof AbstractVillager || victim instanceof AbstractIllager
            || victim instanceof Zombie || victim instanceof net.minecraft.world.entity.monster.Witch) {
            form = ParasiteEntities.ASIMILADO_HUMANO.get();
        } else if (victim instanceof Animal && victim.getBbHeight() >= 0.7f) {
            form = ParasiteEntities.ASIMILADO_BESTIA.get();
        } else {
            form = ParasiteEntities.RASTRERO.get();
            count = victim.getBbWidth() * victim.getBbHeight() > 0.8f ? 2 : 1;
        }
        for (int i = 0; i < count; i++) {
            var mob = form.create(level, EntitySpawnReason.CONVERSION);
            if (mob == null) return;
            mob.snapTo(victim.getX() + (i * 0.4), victim.getY(), victim.getZ(), victim.getYRot(), 0);
            if (mob instanceof InfectedBoss boss) {
                boss.snapTo(victim.getX(), victim.getY() + 2, victim.getZ(), victim.getYRot(), 0);
                for (var player : level.getServer().getPlayerList().getPlayers())
                    player.sendSystemMessage(Component.translatable("parasitafilia.boss.risen", victim.getDisplayName())
                        .withStyle(net.minecraft.ChatFormatting.DARK_PURPLE, net.minecraft.ChatFormatting.BOLD));
            }
            if (victim instanceof Player player) {
                mob.setCustomName(Component.translatable("entity.parasitafilia.asimilado_de", player.getName()));
                mob.setPersistenceRequired();
                // El Asimilado se lleva tu equipo puesto: mátalo para recuperarlo
                if (i == 0 && !level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY)) {
                    for (var slot : new net.minecraft.world.entity.EquipmentSlot[]{
                            net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                            net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET,
                            net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.entity.EquipmentSlot.OFFHAND}) {
                        var stack = player.getItemBySlot(slot);
                        if (stack.isEmpty()) continue;
                        mob.setItemSlot(slot, stack.copy());
                        mob.setDropChance(slot, 2.0f);
                        player.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
                    }
                }
            } else if (victim.hasCustomName()) {
                mob.setCustomName(victim.getCustomName());
                mob.setPersistenceRequired();
            }
            level.addFreshEntity(mob);
        }
        level.sendParticles(ParticleTypes.SQUID_INK, victim.getX(), victim.getY(0.5), victim.getZ(), 20, 0.3, 0.4, 0.3, 0.02);
        level.playSound(null, victim.blockPosition(), SoundEvents.ZOMBIE_INFECT, SoundSource.HOSTILE, 1, 0.6f);
        if (Evolution.phase(level) >= 2) BiomasaBlock.seed(level, victim.blockPosition(), 3);
    }

    /** Los parásitos nuevos aparecen más fuertes en fases altas. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getEntity() instanceof Parasite parasite) || !(event.getLevel() instanceof ServerLevel level)) return;
        if (parasite.mutations() == 0 && Config.get(Config.MUTATIONS, true) && !(parasite instanceof Nodo)) {
            int mask = Mutation.roll(parasite.getRandom(), Evolution.phase(level), parasite instanceof InfectedBoss || parasite instanceof Reina);
            if (mask != 0) parasite.mutate(mask);
        }
        double bonus = Evolution.statBonus(Evolution.phase(level));
        if (bonus <= 0) return;
        var health = parasite.getAttribute(Attributes.MAX_HEALTH);
        var damage = parasite.getAttribute(Attributes.ATTACK_DAMAGE);
        if (health != null && !health.hasModifier(BONUS_HEALTH)) {
            health.addPermanentModifier(new AttributeModifier(BONUS_HEALTH, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            parasite.setHealth(parasite.getMaxHealth());
        }
        if (damage != null && !damage.hasModifier(BONUS_DAMAGE)) {
            damage.addPermanentModifier(new AttributeModifier(BONUS_DAMAGE, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    /** Comida contaminada: la carne parasitaria y lo que se come junto a biomasa contagian. */
    @SubscribeEvent
    public static void onEat(net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level)) return;
        var stack = event.getItem();
        if (!stack.has(net.minecraft.core.component.DataComponents.FOOD)) return;
        boolean tainted = stack.is(Parasitafilia.CARNE_PARASITARIA.get());
        if (!tainted) {
            var origin = player.blockPosition();
            for (var p : net.minecraft.core.BlockPos.betweenClosed(origin.offset(-2, -2, -2), origin.offset(2, 1, 2)))
                if (level.getBlockState(p).is(Parasitafilia.BIOMASA.get())) { tainted = true; break; }
        }
        if (tainted && player.getRandom().nextInt(tainted && stack.is(Parasitafilia.CARNE_PARASITARIA.get()) ? 2 : 3) == 0) {
            Parasitafilia.infect(player, null, 600, 0);
            player.sendOverlayMessage(Component.translatable("parasitafilia.food.tainted").withStyle(net.minecraft.ChatFormatting.DARK_GREEN));
        }
    }

    @SubscribeEvent
    public static void onClone(net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone event) {
        Research.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("parasitafilia")
            .then(Commands.literal("fase")
                .executes(ctx -> {
                    var evo = Evolution.get(ctx.getSource().getServer());
                    int next = Math.min(Evolution.MAX_PHASE, evo.phase() + 1);
                    ctx.getSource().sendSuccess(() -> Component.translatable("parasitafilia.command.status",
                        evo.phase(), Component.translatable("parasitafilia.phase." + evo.phase()),
                        evo.points(), Evolution.THRESHOLDS[next]), false);
                    return evo.phase();
                })
                .then(Commands.argument("fase", IntegerArgumentType.integer(0, Evolution.MAX_PHASE))
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .executes(ctx -> {
                        int phase = IntegerArgumentType.getInteger(ctx, "fase");
                        Evolution.get(ctx.getSource().getServer()).setPhase(ctx.getSource().getServer(), phase);
                        return phase;
                    })))
            .then(Commands.literal("bestiario").executes(ctx -> {
                var player = ctx.getSource().getPlayerOrException();
                ctx.getSource().sendSuccess(() -> Research.bestiary(player), false);
                return 1;
            }))
            .then(Commands.literal("investigacion").executes(ctx -> {
                var player = ctx.getSource().getPlayerOrException();
                ctx.getSource().sendSuccess(() -> Research.status(player), false);
                return Research.tier(player);
            }))
            .then(Commands.literal("adaptacion")
                .executes(ctx -> {
                    var evo = Evolution.get(ctx.getSource().getServer());
                    var msg = Component.translatable("parasitafilia.adapt.title").copy();
                    for (var type : Evolution.Adapt.values())
                        msg.append(Component.literal("\n - ")).append(Component.translatable("parasitafilia.adapt." + type.name().toLowerCase(java.util.Locale.ROOT)))
                            .append(Component.literal(": " + evo.adaptation(type) + " (" + Math.round(evo.adaptDamage().getOrDefault(type.name(), 0.0)) + ")"));
                    ctx.getSource().sendSuccess(() -> msg, false);
                    return 1;
                })
                .then(Commands.literal("reiniciar").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(ctx -> {
                    Evolution.get(ctx.getSource().getServer()).resetAdaptation();
                    return 1;
                })))
            .then(Commands.literal("puntos")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("cantidad", IntegerArgumentType.integer(-100000, 100000))
                    .executes(ctx -> {
                        int amount = IntegerArgumentType.getInteger(ctx, "cantidad");
                        var evo = Evolution.get(ctx.getSource().getServer());
                        evo.add(ctx.getSource().getServer(), amount);
                        ctx.getSource().sendSuccess(() -> Component.translatable("parasitafilia.command.points", evo.points()), true);
                        return (int) evo.points();
                    }))));
    }

    private InfectionEvents() {}
}
