package com.draxer.parasitafilia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Carne reformante: lo que queda de un creeper infectado al estallar dentro de la infección.
 * La masa se arrastra hacia la biomasa más cercana, se la come para crecer y al final se reforma
 * en un creeper de la etapa siguiente (Abominación y luego Coloso), más grande y fuerte cuanta más biomasa comió.
 * Si la matas antes (el fuego le hace el doble), el creeper no vuelve.
 */
public class Reforma extends Parasite {
    private static final EntityDataAccessor<Integer> MASS = SynchedEntityData.defineId(Reforma.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(Reforma.class, EntityDataSerializers.INT);
    public static final int MAX_MASS = 10, MIN_TICKS = 160, MAX_TICKS = 420;
    private int tier = 1, carriedEvo, carriedMass, carriedTraits, carriedDevoured;
    private BlockPos food;

    public Reforma(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 20;
        setPersistenceRequired();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MASS, 0);
        builder.define(AGE, 0);
    }

    public int mass() { return entityData.get(MASS); }
    public int age() { return entityData.get(AGE); }
    /** 0..1 hacia la reforma (para que el modelo lata más rápido). */
    public float progress(float partial) { return Math.min(1f, (age() + partial) / hatchAt()); }
    private int hatchAt() { return Math.min(MAX_TICKS, MIN_TICKS + mass() * 26); }

    @Override protected boolean canEvolve() { return false; }
    @Override protected boolean canFeed() { return false; }
    @Override public int requiredPhase() { return 99; }
    @Override public int killValue() { return 10; }
    @Override public boolean isPushable() { return false; }
    @Override protected void registerGoals() {}

    /** Nace del estallido de un creeper: hereda su etapa evolutiva y apunta a la etapa de creeper siguiente. */
    public static void from(ServerLevel level, InfectedMob creeper) {
        var r = ParasiteEntities.REFORMA.get().create(level, EntitySpawnReason.CONVERSION);
        if (r == null) return;
        r.tier = creeper.creeperTier() + 1;
        r.carriedEvo = creeper.evoStage();
        r.carriedMass = creeper.reformMass();
        r.carriedTraits = creeper.creeperTraits();
        r.carriedDevoured = creeper.devoured();
        r.snapTo(creeper.getX(), creeper.getY(), creeper.getZ(), 0, 0);
        var hp = r.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(Math.min(1000, 30 * Math.pow(1.5, r.tier)));
        r.setHealth(r.getMaxHealth());
        level.addFreshEntity(r);
        level.playSound(null, r.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, r.getSoundSource(), 2f, 0.5f);
        for (var p : level.players()) if (p.distanceToSqr(r) < 64 * 64)
            p.sendSystemMessage(Component.translatable("parasitafilia.reforma.start").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
    }

    @Override public net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        return super.getDefaultDimensions(pose).scale(0.8f + mass() * 0.12f);
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MASS.equals(key)) refreshDimensions();
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || isOnFire()) amount *= 2;
        return super.hurtServer(level, source, amount);
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || isNoAi()) return;
        int age = age() + 1;
        entityData.set(AGE, age);
        int beat = Math.max(5, 22 - age / 15);
        if (age % beat == 0) {
            playSound(ParasiteSounds.LATIDO.get(), 1.3f, 0.6f + progress(0) * 0.6f);
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.6), getZ(), 4, getBbWidth() / 3, 0.2, getBbWidth() / 3, 0.02);
        }
        // Se arrastra hacia la biomasa y se la come
        if (mass() < MAX_MASS && age % 10 == 0) {
            if (food == null || !BiomasaBlock.isHiveBlock(level.getBlockState(food))) food = findBiomass(level, 14);
            if (food != null) {
                double d = distanceToSqr(food.getX() + 0.5, food.getY() + 1, food.getZ() + 0.5);
                if (d > 5) getNavigation().moveTo(food.getX() + 0.5, food.getY() + 1, food.getZ() + 0.5, 0.7);
                else if (age % 20 == 0) eat(level, food);
            }
        }
        if (age >= hatchAt() || (mass() >= MAX_MASS && age >= MIN_TICKS)) reform(level);
    }

    /** Para la galería: congelada a media reforma. */
    public void showcase(int mass) {
        entityData.set(MASS, mass);
        entityData.set(AGE, hatchAt() * 2 / 3);
        refreshDimensions();
    }

    // Ganchos para el autotest del servidor
    public void eatForTest(BlockPos pos) { if (level() instanceof ServerLevel level) eat(level, pos); }
    public void reformForTest() { if (level() instanceof ServerLevel level) reform(level); }

    private void eat(ServerLevel level, BlockPos pos) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos)), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 20, 0.4, 0.2, 0.4, 0.1);
        if (!level.dimension().equals(Colmena.DIMENSION)) { level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 3); Cicatrices.mark(level, pos); }
        // También absorbe la biomasa vecina
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1)))
            if (!q.equals(pos) && random.nextInt(3) == 0 && BiomasaBlock.isHiveBlock(level.getBlockState(q)) && !level.dimension().equals(Colmena.DIMENSION))
                { level.setBlock(q, Blocks.DIRT.defaultBlockState(), 3); Cicatrices.mark(level, q.immutable()); }
        entityData.set(MASS, Math.min(MAX_MASS, mass() + 1));
        heal(8);
        playSound(SoundEvents.SLIME_SQUISH, 1.5f, 0.5f);
        food = null;
    }

    private void reform(ServerLevel level) {
        var type = ParasiteEntities.INFECTED.get("creeper");
        if (type == null) { discard(); return; }
        var born = type.get().create(level, EntitySpawnReason.CONVERSION);
        if (born == null) { discard(); return; }
        born.snapTo(getX(), getY(), getZ(), random.nextFloat() * 360, 0);
        born.applyCreeperTier(tier, carriedMass + mass());
        born.setCreeperTraits(carriedTraits, carriedDevoured);
        level.addFreshEntity(born);
        for (int k = 0; k < carriedEvo; k++) born.evolve();
        born.startBirth();
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(0.5), getZ(), 3, 0.8, 0.8, 0.8, 0);
        level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), 120, 1.5, 1.5, 1.5, 0.2);
        level.playSound(null, blockPosition(), ParasiteSounds.RUGIDO_REINA.get(), getSoundSource(), 3f, 0.5f);
        for (var p : level.players()) if (p.distanceToSqr(this) < 96 * 96) {
            Avisos.title(p, InfectedMob.tierName(tier).withStyle(ChatFormatting.DARK_RED),
                Component.translatable("parasitafilia.reforma.born", mass(), String.format("%.1f", InfectedMob.tierPower(tier, carriedMass + mass()))), 10, 60, 20);
        }
        Diario.log(level.getServer(), "parasitafilia.diary.reforma", getBlockX(), getBlockZ());
        discard();
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            spawnAtLocation(level, new ItemStack(Parasitafilia.NUCLEO_EVOLUTIVO.get(), 1 + tier));
            level.sendParticles(ParticleTypes.SMOKE, getX(), getY(0.5), getZ(), 30, 0.6, 0.6, 0.6, 0.03);
        }
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Tier", tier);
        out.putInt("Evo", carriedEvo);
        out.putInt("CarriedMass", carriedMass);
        out.putInt("Traits", carriedTraits);
        out.putInt("Devoured", carriedDevoured);
        out.putInt("Mass", mass());
        out.putInt("Age", age());
    }

    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        tier = in.getIntOr("Tier", 1);
        carriedEvo = in.getIntOr("Evo", 0);
        carriedMass = in.getIntOr("CarriedMass", 0);
        carriedTraits = in.getIntOr("Traits", 0);
        carriedDevoured = in.getIntOr("Devoured", 0);
        entityData.set(MASS, in.getIntOr("Mass", 0));
        entityData.set(AGE, in.getIntOr("Age", 0));
    }
}
