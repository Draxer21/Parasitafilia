package com.draxer.parasitafilia;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * La colmena llega al End: un enderman infectado cruza en cuanto puede, infecta al Dragón y la isla central
 * se cubre de biomasa. Desde ese momento todo dragón del End (también los que se invoquen de nuevo) es un
 * Dragón Infectado: más vida, esporas, ácido, crías y contagio al golpear.
 */
public final class EndInfeccion extends SavedData {
    public static final String TAG = "pf_dragon_infectado";
    public static final int RADIUS = 110;
    /** Si nadie llega al End en este tiempo desde que llegó la colmena, el dragón muta solo. */
    public static final long HYDRA_DELAY = 72000;
    private boolean infected, hydra;
    private int arrived, pendingSpawn;
    private long infectedAt;

    private EndInfeccion() {}
    private EndInfeccion(boolean infected, int arrived, int pendingSpawn, boolean hydra, long infectedAt) {
        this.infected = infected; this.arrived = arrived; this.pendingSpawn = pendingSpawn; this.hydra = hydra; this.infectedAt = infectedAt;
    }

    public static final Codec<EndInfeccion> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.BOOL.fieldOf("infected").forGetter(e -> e.infected),
        Codec.INT.fieldOf("arrived").forGetter(e -> e.arrived),
        Codec.INT.fieldOf("pending").forGetter(e -> e.pendingSpawn),
        Codec.BOOL.optionalFieldOf("hydra", false).forGetter(e -> e.hydra),
        Codec.LONG.optionalFieldOf("infected_at", 0L).forGetter(e -> e.infectedAt)).apply(i, EndInfeccion::new));

    public static boolean hydra(MinecraftServer server) { return server != null && get(server).hydra; }
    public static void setHydra(MinecraftServer server) { var d = get(server); d.hydra = true; d.setDirty(); }
    /** Ya pasó demasiado tiempo: el dragón muta sin esperar a la pelea. */
    public static boolean overdue(MinecraftServer server) {
        var d = get(server);
        return d.infected && server.overworld().getGameTime() - d.infectedAt > HYDRA_DELAY;
    }
    public static final SavedDataType<EndInfeccion> TYPE = new SavedDataType<>(Parasitafilia.id("end_infeccion"), EndInfeccion::new, CODEC, null);

    public static EndInfeccion get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }
    public static boolean infected(MinecraftServer server) { return server != null && get(server).infected; }
    public int arrived() { return arrived; }

    /** Solo para la galería y el autotest. */
    public static void force(MinecraftServer server) { var d = get(server); if (!d.infected) d.infectedAt = server.overworld().getGameTime(); d.infected = true; d.setDirty(); }

    /** Un enderman infectado cruza al End llevándose la colmena. */
    public static void cross(ServerLevel from, InfectedMob enderman) {
        var server = from.getServer();
        var data = get(server);
        boolean first = !data.infected;
        if (first) data.infectedAt = server.overworld().getGameTime();
        data.infected = true;
        data.arrived++;
        data.pendingSpawn = Math.min(6, data.pendingSpawn + 1);
        data.setDirty();
        from.sendParticles(ParticleTypes.PORTAL, enderman.getX(), enderman.getY(0.5), enderman.getZ(), 120, 0.6, 1.4, 0.6, 1.2);
        from.sendParticles(ParticleTypes.SQUID_INK, enderman.getX(), enderman.getY(0.5), enderman.getZ(), 40, 0.4, 1.2, 0.4, 0.05);
        from.playSound(null, enderman.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 3f, 0.4f);
        enderman.discard();
        if (first) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.sendSystemMessage(Component.translatable("parasitafilia.end.cross").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
                p.level().playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.6f, 0.5f);
            }
            Diario.log(server, "parasitafilia.diary.end", enderman.getBlockX(), enderman.getBlockZ());
        }
    }

    /** Un enderman infectado que ya está en el End infecta la isla sin tener que cruzar. */
    public static void fromWithin(ServerLevel end, InfectedMob enderman) {
        var data = get(end.getServer());
        if (data.infected) return;
        data.infectedAt = end.getServer().overworld().getGameTime();
        data.infected = true;
        data.arrived++;
        data.setDirty();
        for (ServerPlayer p : end.getServer().getPlayerList().getPlayers())
            p.sendSystemMessage(Component.translatable("parasitafilia.end.cross").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }

    public static boolean isDragon(LivingEntity e) { return e.getType() == net.minecraft.world.entity.EntityTypes.ENDER_DRAGON; }
    private static final java.util.Set<java.util.UUID> ENRAGED = new java.util.HashSet<>();
    public static boolean isInfectedDragon(LivingEntity e) {
        if (!isDragon(e)) return false;
        var hp = e.getAttribute(Attributes.MAX_HEALTH);
        return hp != null && hp.hasModifier(Parasitafilia.id("dragon_infectado"));
    }

    /** Convierte al dragón: el nombre llega a la barra de jefe sola, la vida se multiplica. */
    public static void infectDragon(ServerLevel level, LivingEntity dragon) {
        if (isInfectedDragon(dragon)) return;
        dragon.setCustomName(Component.translatable("parasitafilia.end.dragon").withStyle(ChatFormatting.DARK_RED));
        var key = Parasitafilia.id("dragon_infectado");
        var hp = dragon.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) { hp.removeModifier(key); hp.addPermanentModifier(new AttributeModifier(key, 1.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)); }
        var armor = dragon.getAttribute(Attributes.ARMOR);
        if (armor != null) { armor.removeModifier(key); armor.addPermanentModifier(new AttributeModifier(key, 8, AttributeModifier.Operation.ADD_VALUE)); }
        dragon.setHealth(dragon.getMaxHealth());
        bossBar(level);
        level.sendParticles(ParticleTypes.SQUID_INK, dragon.getX(), dragon.getY(0.5), dragon.getZ(), 300, 6, 3, 6, 0.1);
        level.playSound(null, dragon.blockPosition(), ParasiteSounds.RUGIDO_REINA.get(), SoundSource.HOSTILE, 6f, 0.5f);
    }

    /** Pinta de rojo la barra de jefe y oscurece el cielo (por reflexión: la pelea del End no expone su barra). */
    static void bossBar(ServerLevel level) { bossBar(level, "parasitafilia.end.dragon", net.minecraft.world.BossEvent.BossBarColor.RED); }

    static void bossBar(ServerLevel level, String nameKey, net.minecraft.world.BossEvent.BossBarColor color) {
        try {
            Object fight = null;
            for (var m : ServerLevel.class.getMethods()) {
                String n = m.getReturnType().getSimpleName();
                if (m.getParameterCount() == 0 && !m.getReturnType().isPrimitive() && (n.contains("DragonFight") || n.contains("EndFight")))
                    { fight = m.invoke(level); break; }
            }
            if (fight == null) return;
            for (var f : fight.getClass().getDeclaredFields())
                if (net.minecraft.server.level.ServerBossEvent.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    var ev = (net.minecraft.server.level.ServerBossEvent) f.get(fight);
                    ev.setName(Component.translatable(nameKey).withStyle(ChatFormatting.DARK_RED));
                    ev.setColor(color);
                    ev.setDarkenScreen(true);
                    ev.setCreateWorldFog(true);
                }
        } catch (Throwable ignored) {}
    }

    /** Cada tick del servidor. */
    public static void tick(MinecraftServer server, long ticks) {
        if (!infected(server)) return;
        ServerLevel end = server.getLevel(Level.END);
        if (end == null) return;
        boolean players = !end.players().isEmpty();
        for (var dragon : end.getEntities(net.minecraft.world.entity.EntityTypes.ENDER_DRAGON, e -> e.isAlive()))
            if (isInfectedDragon(dragon)) Hydra.tick(end, dragon, ticks);
        if (players && ticks % 10 == 0) spreadIsland(end, Boolean.getBoolean("parasitafilia.selftest") ? 1500 : 70);
        if (ticks % 20 != 0) return;
        var data = get(server);
        if (players && data.pendingSpawn > 0) {
            for (int i = 0; i < data.pendingSpawn; i++) spawnNear(end, new BlockPos(end.getRandom().nextInt(40) - 20, 0, end.getRandom().nextInt(40) - 20), "enderman");
            data.pendingSpawn = 0;
            data.setDirty();
        }
        for (var dragon : end.getEntities(net.minecraft.world.entity.EntityTypes.ENDER_DRAGON, e -> e.isAlive())) {
            if (!isInfectedDragon(dragon)) infectDragon(end, dragon);
            tickDragon(end, dragon, ticks / 20);
        }
        if (players && ticks % 400 == 0)
            for (var crystal : end.getEntities(net.minecraft.world.entity.EntityTypes.END_CRYSTAL, e -> e.isAlive() && e.blockPosition().getY() > 70)) {
                end.sendParticles(ParticleTypes.SQUID_INK, crystal.getX(), crystal.getY(), crystal.getZ(), 30, 0.5, 0.5, 0.5, 0.05);
                if (end.getEntitiesOfClass(Parasite.class, crystal.getBoundingBox().inflate(40)).size() < 16)
                    ParasiteEntities.RASTRERO.get().spawn(end, crystal.blockPosition().below(2), EntitySpawnReason.MOB_SUMMONED);
            }
    }

    private static void tickDragon(ServerLevel end, LivingEntity dragon, long sec) {
        if (dragon.isDeadOrDying()) return;
        boolean hydra = Hydra.isHydra(dragon);
        boolean enraged = dragon.getHealth() < dragon.getMaxHealth() * 0.4f && !Hydra.isHydra(dragon);
        if (enraged && ENRAGED.add(dragon.getUUID())) {
            for (var p : end.players()) p.sendSystemMessage(Component.translatable("parasitafilia.end.enraged").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            for (int i = 0; i < 4; i++) spawnNear(end, dragon.blockPosition(), "enderman");
            end.playSound(null, dragon.blockPosition(), ParasiteSounds.RUGIDO_REINA.get(), SoundSource.HOSTILE, 8f, 0.4f);
        }
        if (sec % 2 == 0) end.sendParticles(ParticleTypes.SQUID_INK, dragon.getX(), dragon.getY(0.5), dragon.getZ(), 25, 3, 1.5, 3, 0.02);
        if (sec % 3 == 0 && dragon.getHealth() < dragon.getMaxHealth()) dragon.heal(enraged ? 3 : 1);
        ServerPlayer target = null;
        double best = 160 * 160;
        for (var p : end.players()) if (!p.isSpectator() && !p.isCreative() && p.distanceToSqr(dragon) < best) { best = p.distanceToSqr(dragon); target = p; }
        if (target == null) return;
        // Lluvia de esporas sobre el jugador
        if (sec % (hydra ? 12 : enraged ? 5 : 8) == 0) {
            var cloud = new AreaEffectCloud(end, target.getX(), target.getY(), target.getZ());
            cloud.setRadius(3.5f);
            cloud.setDuration(160);
            cloud.setRadiusPerTick(-0.01f);
            cloud.setCustomParticle(ParticleTypes.SQUID_INK);
            cloud.addEffect(new MobEffectInstance(Parasitafilia.CONTAGIO, 400, 1));
            end.addFreshEntity(cloud);
            end.playSound(null, target.blockPosition(), SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 3f, 0.5f);
        }
        // Escupitajos de ácido (la Hydra los cambia por sus tres cabezas)
        if (!hydra && sec % (enraged ? 3 : 6) == 1 && Math.sqrt(best) < 90) {
            for (int i = 0; i < (enraged ? 5 : 3); i++) {
                var acid = new AcidoProyectil(dragon, end, new ItemStack(Parasitafilia.CARNE_PARASITARIA.get()));
                acid.setPos(dragon.getX(), dragon.getY(0.5), dragon.getZ());
                double dx = target.getX() - acid.getX(), dy = target.getY(0.5) - acid.getY(), dz = target.getZ() - acid.getZ();
                acid.shoot(dx, dy, dz, 1.8f, 10);
                end.addFreshEntity(acid);
            }
        }
        // Crías
        if (sec % (hydra ? 20 : enraged ? 10 : 16) == 2 && end.getEntitiesOfClass(Parasite.class, target.getBoundingBox().inflate(32)).size() < 14) {
            for (int i = 0; i < 2; i++) spawnNear(end, target.blockPosition(), i == 0 ? null : "endermite");
        }
    }

    private static void spawnNear(ServerLevel end, BlockPos around, String infectedId) {
        int x = around.getX() + end.getRandom().nextInt(17) - 8, z = around.getZ() + end.getRandom().nextInt(17) - 8;
        BlockPos pos = end.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
        if (pos.getY() <= end.getMinY() + 1) return;
        if (infectedId == null) { ParasiteEntities.RASTRERO.get().spawn(end, pos, EntitySpawnReason.MOB_SUMMONED); return; }
        var type = ParasiteEntities.INFECTED.get(infectedId);
        if (type != null) type.get().spawn(end, pos, EntitySpawnReason.MOB_SUMMONED);
    }

    /** La isla central se cubre de biomasa (sin tocar obsidiana, bedrock ni portales). */
    public static int spreadIsland(ServerLevel end, int columns) {
        int done = 0;
        for (int i = 0; i < columns; i++) {
            double a = end.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(end.getRandom().nextDouble()) * RADIUS;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            if (!end.hasChunkAt(new BlockPos(x, 64, z))) continue;
            BlockPos top = end.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, new BlockPos(x, 0, z)).below();
            for (int d = 0; d < 2; d++) {
                BlockPos p = top.below(d);
                if (!end.getBlockState(p).is(Blocks.END_STONE)) break;
                if (d == 1 && end.getRandom().nextInt(3) != 0) break;
                end.setBlock(p, Parasitafilia.BIOMASA.get().defaultBlockState(), 2);
                done++;
            }
            if (end.getRandom().nextInt(20) == 0) end.sendParticles(ParticleTypes.SQUID_INK, x + 0.5, top.getY() + 1.2, z + 0.5, 4, 0.3, 0.1, 0.3, 0.01);
        }
        return done;
    }

    /** El dragón contagia lo que golpea. */
    public static void onDragonHit(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source) {
        if (source.getEntity() instanceof LivingEntity le && isInfectedDragon(le) && !(victim instanceof Parasite))
            Parasitafilia.infect(victim, le, 600, 1);
    }

    /** Al morir el Dragón Infectado. */
    public static void onDragonDeath(ServerLevel level, LivingEntity dragon) {
        if (!isInfectedDragon(dragon)) return;
        boolean hydra = Hydra.isHydra(dragon);
        for (int i = 0; i < (hydra ? 16 : 8); i++) dragon.spawnAtLocation(level, new ItemStack(Parasitafilia.NUCLEO_EVOLUTIVO.get(), 2));
        for (var p : level.players()) p.sendSystemMessage(Component.translatable(hydra ? "parasitafilia.hydra.dead" : "parasitafilia.end.dead").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }
}
