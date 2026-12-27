package com.draxer.parasitafilia;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /parasitafilia: estado por zona, mapa, bestiario, investigación, adaptación y herramientas de administración. */
public final class Comandos {
    private static BlockPos here(CommandSourceStack src) { return BlockPos.containing(src.getPosition()); }

    static MutableComponent status(ServerLevel level, BlockPos pos) {
        int phase = Evolution.phaseAt(level, pos);
        long pts = Evolution.zonesEnabled() ? Zones.get(level).pointsOf(Zones.get(level).root(Zones.key(pos))) : Evolution.get(level).points();
        int next = Math.min(Evolution.MAX_PHASE, phase + 1);
        MutableComponent msg = Component.translatable("parasitafilia.command.status", phase,
            Component.translatable("parasitafilia.phase." + phase), pts, Evolution.THRESHOLDS[next]).copy();
        if (Evolution.zonesEnabled()) {
            var z = Zones.get(level);
            long root = z.root(Zones.key(pos));
            msg.append(Component.literal("\n")).append(Component.translatable("parasitafilia.command.zone",
                Zones.rx(pos), Zones.rz(pos), z.size(root), z.isFrozen(pos) ? "❄" : "").withStyle(ChatFormatting.GRAY));
        }
        return msg;
    }

    /** Mapa de texto 11×11 zonas alrededor de una posición, con la fase de cada una. */
    private static long key2(int x, int z) { return ((long) x << 32) | (z & 0xffffffffL); }

    public static MutableComponent map(ServerLevel level, BlockPos pos) {
        var z = Zones.get(level);
        int cx = Zones.rx(pos), cz = Zones.rz(pos);
        ChatFormatting[] colors = {ChatFormatting.DARK_GRAY, ChatFormatting.GREEN, ChatFormatting.YELLOW, ChatFormatting.GOLD,
            ChatFormatting.RED, ChatFormatting.DARK_RED};
        MutableComponent out = Component.translatable("parasitafilia.map.title", Zones.regionBlocks()).withStyle(ChatFormatting.GOLD);
        var hordes = new java.util.HashSet<Long>();
        for (long[] h : Hordas.get(level).positions())
            hordes.add(key2(Zones.rx(BlockPos.containing(h[0], 64, h[1])), Zones.rz(BlockPos.containing(h[0], 64, h[1]))));
        for (int dz = -5; dz <= 5; dz++) {
            out.append(Component.literal("\n"));
            for (int dx = -5; dx <= 5; dx++) {
                int p = Evolution.zonesEnabled() ? z.phaseOfRegion(cx + dx, cz + dz) : Evolution.get(level).phase();
                boolean horde = hordes.contains(key2(cx + dx, cz + dz));
                String glyph = dx == 0 && dz == 0 ? "◉" : horde ? "H" : p == 0 ? "·" : String.valueOf(p);
                out.append(Component.literal(glyph + " ").withStyle(dx == 0 && dz == 0 ? ChatFormatting.AQUA : horde ? ChatFormatting.LIGHT_PURPLE : colors[p]));
            }
        }
        if (!hordes.isEmpty()) out.append(Component.literal("\n")).append(Component.translatable("parasitafilia.map.hordes").withStyle(ChatFormatting.LIGHT_PURPLE));
        var nodes = level.getEntitiesOfClass(Nodo.class, new AABB(pos).inflate(160));
        if (!nodes.isEmpty()) {
            out.append(Component.literal("\n")).append(Component.translatable("parasitafilia.map.nodes").withStyle(ChatFormatting.LIGHT_PURPLE));
            nodes.stream().sorted((a, b) -> Double.compare(a.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)), b.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)))).limit(4).forEach(n ->
                out.append(Component.literal("\n  " + n.blockPosition().toShortString() + " (" + (int) Math.sqrt(n.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos))) + "m)")));
        }
        return out;
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("parasitafilia")
            .then(Commands.literal("fase")
                .executes(ctx -> {
                    var src = ctx.getSource();
                    src.sendSuccess(() -> status(src.getLevel(), here(src)), false);
                    return Evolution.phaseAt(src.getLevel(), here(src));
                })
                .then(Commands.argument("fase", IntegerArgumentType.integer(0, Evolution.MAX_PHASE)).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .executes(ctx -> {
                        int phase = IntegerArgumentType.getInteger(ctx, "fase");
                        var src = ctx.getSource();
                        if (Evolution.zonesEnabled()) Zones.get(src.getLevel()).setPhase(src.getLevel(), here(src), phase);
                        else Evolution.get(src.getLevel()).setPhase(src.getServer(), phase);
                        return phase;
                    }))
                .then(Commands.literal("global").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(Commands.argument("fase", IntegerArgumentType.integer(0, Evolution.MAX_PHASE))
                    .executes(ctx -> {
                        Evolution.get(ctx.getSource().getServer()).setPhase(ctx.getSource().getServer(), IntegerArgumentType.getInteger(ctx, "fase"));
                        return 1;
                    }))))
            .then(Commands.literal("puntos").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("cantidad", IntegerArgumentType.integer(-100000, 100000)).executes(ctx -> {
                    var src = ctx.getSource();
                    Evolution.addAt(src.getLevel(), here(src), IntegerArgumentType.getInteger(ctx, "cantidad"));
                    src.sendSuccess(() -> status(src.getLevel(), here(src)), true);
                    return 1;
                })))
            .then(Commands.literal("mapa").executes(ctx -> {
                var src = ctx.getSource();
                src.sendSuccess(() -> map(src.getLevel(), here(src)), false);
                return 1;
            }))
            .then(Commands.literal("rendimiento").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(ctx -> {
                    var src = ctx.getSource();
                    src.sendSuccess(() -> Rendimiento.report(src.getServer()), false);
                    return 1;
                }))
            .then(Commands.literal("focos").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(ctx -> {
                    var src = ctx.getSource();
                    var data = Focos.get(src.getLevel());
                    src.sendSuccess(() -> Component.literal("Focos: " + data.origins().size() + data.describe(src.getLevel())), false);
                    return 1;
                })
                .then(Commands.literal("crear").executes(ctx -> {
                    var src = ctx.getSource();
                    var spot = Focos.findSpot(src.getLevel(), here(src), src.getLevel().getRandom());
                    if (spot == null) { src.sendFailure(Component.literal("No encontré roca bajo tierra cerca.")); return 0; }
                    Focos.create(src.getLevel(), spot);
                    src.sendSuccess(() -> Component.literal("Foco creado en " + spot.toShortString()), true);
                    return 1;
                })))
            .then(Commands.literal("zonas").executes(ctx -> {
                var src = ctx.getSource();
                var list = Zones.get(src.getLevel()).summary();
                MutableComponent msg = Component.translatable("parasitafilia.zones.title", list.size()).withStyle(ChatFormatting.GOLD);
                list.stream().limit(10).forEach(e -> {
                    var c = Zones.center(e[0]);
                    int p = Zones.phaseFor(e[1]);
                    msg.append(Component.literal("\n - ")).append(Component.translatable("parasitafilia.zones.entry", p,
                        Component.translatable("parasitafilia.phase." + p), e[2], c.getX(), c.getZ()));
                });
                src.sendSuccess(() -> msg, false);
                return list.size();
            }))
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
            .then(Commands.literal("simbionte").executes(ctx -> {
                var player = ctx.getSource().getPlayerOrException();
                ctx.getSource().sendSuccess(() -> SimbionteHabilidades.status(player), false);
                return 1;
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
            // ---- Administración ----
            .then(Commands.literal("limpiar").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("biomasa").then(Commands.argument("radio", IntegerArgumentType.integer(1, 128)).executes(ctx -> {
                    var src = ctx.getSource();
                    int r = IntegerArgumentType.getInteger(ctx, "radio");
                    int n = 0;
                    BlockPos c = here(src);
                    for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r)))
                        if (BiomasaBlock.isHiveBlock(src.getLevel().getBlockState(p))) { src.getLevel().setBlock(p, Blocks.DIRT.defaultBlockState(), 2); n++; }
                    int count = n;
                    src.sendSuccess(() -> Component.translatable("parasitafilia.admin.biomass", count), true);
                    return n;
                })))
                .then(Commands.literal("parasitos").then(Commands.argument("radio", IntegerArgumentType.integer(1, 512)).executes(ctx -> {
                    var src = ctx.getSource();
                    int r = IntegerArgumentType.getInteger(ctx, "radio");
                    var list = src.getLevel().getEntitiesOfClass(Parasite.class, new AABB(here(src)).inflate(r));
                    list.forEach(p -> p.discard());
                    src.sendSuccess(() -> Component.translatable("parasitafilia.admin.parasites", new Object[]{list.size()}), true);
                    return list.size();
                }))))
            .then(Commands.literal("colmena").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("desactivar").executes(ctx -> freeze(ctx.getSource(), true)))
                .then(Commands.literal("activar").executes(ctx -> freeze(ctx.getSource(), false))))
            .then(Commands.literal("guia").executes(ctx -> {
                var player = ctx.getSource().getPlayerOrException();
                player.getInventory().add(Logros.guide());
                return 1;
            })));
    }

    private static int freeze(CommandSourceStack src, boolean value) {
        Zones.get(src.getLevel()).setFrozen(here(src), value);
        src.sendSuccess(() -> Component.translatable(value ? "parasitafilia.admin.frozen" : "parasitafilia.admin.unfrozen"), true);
        return 1;
    }

    private Comandos() {}
}
