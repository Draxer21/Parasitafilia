package com.draxer.parasitafilia;

import com.mojang.serialization.Codec;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Desmembramiento de zombis, esqueletos y aldeanos (normales e infectados). El servidor solo guarda una máscara por mob
 * con lo que le falta; se calcula al golpear, nunca cada tick. El miembro que vuela y el muñón los dibuja cada cliente.
 */
public final class Cortes {
    private Cortes() {}

    public static final int CABEZA = 1, BRAZO_D = 2, BRAZO_I = 4, PIERNA_D = 8, PIERNA_I = 16;
    private static final Set<String> TYPES = Set.of("zombie", "husk", "drowned", "zombie_villager", "skeleton", "stray", "bogged", "parched",
        "wither_skeleton", "villager", "wandering_trader");
    private static final TagKey<Item> CORTA = tag("corta"), CORTA_FUERTE = tag("corta_fuerte"), NO_CORTA = tag("no_corta");
    /** Mobs normales que se desangran: ticks que les quedan. */
    private static final Map<LivingEntity, Integer> BLEEDING = new WeakHashMap<>();

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Parasitafilia.MODID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> MASK = ATTACHMENTS.register("cortes",
        () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("mask")).sync(ByteBufCodecs.VAR_INT).build());

    static void register(IEventBus bus) { ATTACHMENTS.register(bus); }
    private static TagKey<Item> tag(String name) { return TagKey.create(Registries.ITEM, Parasitafilia.id(name)); }

    public static int mask(LivingEntity e) { return e.hasData(MASK) ? e.getData(MASK) : 0; }

    private static String kind(LivingEntity e) {
        if (e instanceof InfectedMob im) return im.sourceId();
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
        return key.getNamespace().equals("minecraft") ? key.getPath() : "";
    }

    public static boolean canCut(LivingEntity e) { return !(e instanceof Player) && !e.isBaby() && TYPES.contains(kind(e)); }
    public static boolean bony(String kind) { return kind.contains("skeleton") || kind.equals("stray") || kind.equals("bogged") || kind.equals("parched"); }

    /** Lo que salpica: hueso, carne infectada o sangre. */
    static BlockState gore(LivingEntity e) {
        if (e instanceof Parasite) return Parasitafilia.BIOMASA.get().defaultBlockState();
        return bony(kind(e)) ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.REDSTONE_BLOCK.defaultBlockState();
    }

    /** Qué tan bien corta un arma: 0 nada, 1 espada, 2 hacha. Las desconocidas de otros mods, según su daño. */
    static int sharpness(LivingEntity attacker, ItemStack weapon) {
        if (weapon.isEmpty() || weapon.is(NO_CORTA)) return 0;
        if (weapon.is(CORTA_FUERTE)) return 2;
        if (weapon.is(CORTA)) return 1;
        return weapon.isDamageableItem() && attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) >= 7 ? 1 : 0;
    }

    @SubscribeEvent
    public static void hurt(LivingDamageEvent.Post event) {
        var victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || event.getHealthDamage() <= 0) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || event.getSource().getDirectEntity() != attacker) return;
        if (!Config.get(Config.DISMEMBER, true) || !canCut(victim)) return;
        boolean infected = victim instanceof Parasite;
        if (!infected && !Config.get(Config.DISMEMBER_NORMAL, true)) return;
        int sharp = sharpness(attacker, attacker.getMainHandItem());
        if (sharp == 0) return;
        boolean dead = victim.getHealth() <= 0;
        double share = event.getHealthDamage() / Math.max(1, victim.getMaxHealth());
        double chance;
        if (dead) chance = sharp == 2 ? 0.85 : 0.55;
        else {
            if (!infected && share < 0.25) return;           // un mob sano solo pierde un miembro vivo con un golpe fuerte
            chance = (sharp == 2 ? 0.20 : 0.10) + share * 0.6;
            if (!attacker.onGround() && attacker.fallDistance > 0) chance *= 1.5;   // golpe crítico
            if (!infected) chance *= 0.6;
        }
        if (victim.getRandom().nextDouble() > chance * Config.get(Config.DISMEMBER_CHANCE, 1.0)) return;
        int limb = aim(attacker, victim);
        if (allowed(victim, limb, dead)) cut(level, victim, limb, attacker);
    }

    /** Vivo no pierde las dos piernas, y solo un infectado sigue peleando sin cabeza. */
    private static boolean allowed(LivingEntity victim, int limb, boolean dead) {
        int mask = mask(victim);
        if ((mask & limb) != 0) return false;
        if (limb == CABEZA) return dead || victim instanceof Parasite;
        return limb < PIERNA_D || (mask & (PIERNA_D | PIERNA_I)) == 0;
    }

    /** A qué miembro apunta quien golpea: altura y lado donde su mirada pasa más cerca del eje del cuerpo. */
    static int aim(LivingEntity attacker, LivingEntity victim) {
        var r = victim.getRandom();
        if (!(attacker instanceof Player)) return 1 << r.nextInt(5);
        Vec3 eye = attacker.getEyePosition(), look = attacker.getLookAngle();
        double dx = victim.getX() - eye.x, dz = victim.getZ() - eye.z, flat = look.x * look.x + look.z * look.z;
        double t = flat < 1e-4 ? 0 : Math.max(0, Math.min(8, (dx * look.x + dz * look.z) / flat));
        double h = (eye.y + look.y * t - victim.getY()) / victim.getBbHeight();
        double ox = eye.x + look.x * t - victim.getX(), oz = eye.z + look.z * t - victim.getZ();
        double yaw = Math.toRadians(victim.yBodyRot);
        double side = -(ox * Math.cos(yaw) + oz * Math.sin(yaw));      // > 0: su derecha
        boolean right = Math.abs(side) < 0.04 ? r.nextBoolean() : side > 0;
        if (h > 0.76) return CABEZA;
        if (h < 0.38) return right ? PIERNA_D : PIERNA_I;
        return right ? BRAZO_D : BRAZO_I;
    }

    /** Corta un miembro: marca, consecuencias, sonido y aviso a los clientes que lo ven. */
    public static void cut(ServerLevel level, LivingEntity victim, int limb, LivingEntity attacker) {
        String kind = kind(victim);
        // Los aldeanos llevan los brazos cruzados en una sola pieza: se van juntos
        int bits = (limb == BRAZO_D || limb == BRAZO_I) && (kind.equals("villager") || kind.equals("wandering_trader")) ? BRAZO_D | BRAZO_I : limb;
        setMask(victim, mask(victim) | bits);
        double h = victim.getBbHeight() * (limb == CABEZA ? 0.88 : limb < PIERNA_D ? 0.72 : 0.38);
        Vec3 push = attacker == null ? Vec3.ZERO : victim.position().subtract(attacker.position()).multiply(1, 0, 1).normalize().scale(0.18);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, gore(victim)), victim.getX(), victim.getY() + h, victim.getZ(), 22, 0.15, 0.12, 0.15, 0.12);
        level.playSound(null, victim.blockPosition(), bony(kind) ? SoundEvents.SKELETON_HURT : SoundEvents.SLIME_SQUISH, victim.getSoundSource(), 1f, 0.7f);
        level.playSound(null, victim.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, victim.getSoundSource(), 0.7f, 0.7f);
        PacketDistributor.sendToPlayersTrackingEntity(victim, new Red.Corte(victim.getId(), limb, push.x, push.z));
        if (victim.getHealth() <= 0) return;
        if ((bits & BRAZO_D) != 0) dropWeapon(level, victim);
        if (!(victim instanceof Parasite) && !bony(kind)) BLEEDING.put(victim, 160);
    }

    /** Pone la máscara y sus consecuencias (también al convertirse en infectado un cuerpo mutilado). */
    public static void setMask(LivingEntity e, int mask) {
        e.setData(MASK, mask);
        int arms = Integer.bitCount(mask & (BRAZO_D | BRAZO_I)), legs = Integer.bitCount(mask & (PIERNA_D | PIERNA_I));
        modifier(e, Attributes.ATTACK_DAMAGE, "sin_brazo", arms * -0.25);
        modifier(e, Attributes.MOVEMENT_SPEED, "sin_pierna", legs * -0.4);
        modifier(e, Attributes.FOLLOW_RANGE, "sin_cabeza", (mask & CABEZA) != 0 ? -0.7 : 0);
    }

    private static void modifier(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, String id, double value) {
        var inst = e.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(Parasitafilia.id(id));
        if (value != 0) inst.addPermanentModifier(new AttributeModifier(Parasitafilia.id(id), value, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Sin el brazo derecho pierde el arma; casi siempre se rompe, para no regalar botín. */
    private static void dropWeapon(ServerLevel level, LivingEntity victim) {
        ItemStack held = victim.getItemBySlot(EquipmentSlot.MAINHAND);
        if (held.isEmpty()) return;
        if (!held.is(Items.TRIDENT) && victim.getRandom().nextInt(6) == 0) victim.spawnAtLocation(level, held.copy());
        victim.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    /** Una vez por segundo: los mutilados sanos se desangran un rato. */
    static void tickBleeding() {
        if (BLEEDING.isEmpty()) return;
        for (Iterator<Map.Entry<LivingEntity, Integer>> it = BLEEDING.entrySet().iterator(); it.hasNext();) {
            var e = it.next();
            var v = e.getKey();
            int left = e.getValue() - 20;
            if (left <= 0 || !v.isAlive() || !(v.level() instanceof ServerLevel level)) { it.remove(); continue; }
            e.setValue(left);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, gore(v)), v.getX(), v.getY(0.6), v.getZ(), 6, 0.2, 0.2, 0.2, 0.02);
            if (left % 40 == 0) v.hurtServer(level, level.damageSources().generic(), 1);
        }
    }
}
