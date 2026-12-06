package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.BiomasaBlock;
import com.draxer.parasitafilia.ParasiteSounds;
import com.draxer.parasitafilia.Parasitafilia;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Ambiente de zona infectada (cliente): cuanto más tejido de la colmena hay alrededor, más se tiñe la niebla,
 * más esporas flotan y suena el zumbido de la colmena. Además, el contagio tiñe los bordes de la pantalla.
 */
@EventBusSubscriber(modid = Parasitafilia.MODID, value = Dist.CLIENT)
public final class ClientAmbient {
    private static float target, intensity;
    private static int soundCooldown;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.level == null || mc.isPaused()) return;
        if (player.tickCount % 20 == 0) {
            int count = 0;
            BlockPos origin = player.blockPosition();
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-6, -3, -6), origin.offset(6, 3, 6)))
                if (BiomasaBlock.isHiveBlock(mc.level.getBlockState(p))) count++;
            target = Math.min(1f, count / 70f);
        }
        intensity += (target - intensity) * 0.05f;
        if (intensity > 0.05f) {
            var r = player.getRandom();
            int n = (int) (intensity * 4);
            for (int i = 0; i < n; i++)
                mc.level.addParticle(r.nextInt(3) == 0 ? ParticleTypes.ASH : ParticleTypes.SPORE_BLOSSOM_AIR,
                    player.getX() + r.nextGaussian() * 8, player.getY() + r.nextDouble() * 5, player.getZ() + r.nextGaussian() * 8, 0, 0, 0);
            if (--soundCooldown <= 0 && intensity > 0.3f) {
                soundCooldown = 160;
                mc.getSoundManager().play(SimpleSoundInstance.forAmbientAddition(ParasiteSounds.AMBIENTE.get()));
            }
        }
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.ComputeFogColor event) {
        var mcw = Minecraft.getInstance();
        if (mcw.player != null && mcw.level != null && mcw.player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)) {
            var key = mcw.level.getBiome(mcw.player.blockPosition()).unwrapKey();
            if (key.isPresent() && key.get().identifier().getPath().startsWith("marea_")) {
                int tier = key.get().identifier().getPath().charAt(6) - '0';
                float[][] c = {{0.55f, 0.35f, 0.45f}, {0.55f, 0.12f, 0.15f}, {0.30f, 0.04f, 0.06f}, {0.03f, 0.01f, 0.015f}};
                float[] col = c[Math.max(0, Math.min(3, tier - 1))];
                event.setRed(col[0]); event.setGreen(col[1]); event.setBlue(col[2]);
                return;
            }
        }
        if (com.draxer.parasitafilia.ClientBridge.bloodMoon) {
            event.setRed(event.getRed() * 0.5f + 0.35f);
            event.setGreen(event.getGreen() * 0.35f);
            event.setBlue(event.getBlue() * 0.35f);
        } else if (com.draxer.parasitafilia.ClientBridge.acidRain && Minecraft.getInstance().level != null && Minecraft.getInstance().level.isRaining()) {
            event.setRed(event.getRed() * 0.7f + 0.08f);
            event.setGreen(event.getGreen() * 0.8f + 0.16f);
            event.setBlue(event.getBlue() * 0.6f);
        }
        if (intensity <= 0.01f) return;
        float k = intensity * 0.75f;
        event.setRed(event.getRed() + (0.36f - event.getRed()) * k);
        event.setGreen(event.getGreen() + (0.08f - event.getGreen()) * k);
        event.setBlue(event.getBlue() + (0.14f - event.getBlue()) * k);
    }

    /** Capa de interfaz: viñeta rojiza según la etapa del contagio y la zona infectada. */
    static void vignette(GuiGraphicsExtractor g, DeltaTracker delta) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var effect = mc.player.getEffect(Parasitafilia.CONTAGIO);
        float stage = effect == null ? 0 : (effect.getAmplifier() + 1) / 5f;
        float strength = Math.max(stage, intensity * 0.35f);
        if (strength <= 0.01f) return;
        float pulse = 0.85f + 0.15f * (float) Math.sin(mc.player.tickCount * 0.15f);
        int alpha = (int) (strength * pulse * 150);
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        int edge = Math.max(12, (int) (Math.min(w, h) * (0.12f + strength * 0.12f)));
        int c = (alpha << 24) | 0x5A0A1E, none = 0x005A0A1E;
        g.fillGradient(0, 0, w, edge, c, none);
        g.fillGradient(0, h - edge, w, h, none, c);
        int steps = 8;
        for (int i = 0; i < steps; i++) {
            int a = alpha * (steps - i) / steps;
            int col = (a << 24) | 0x5A0A1E;
            int x0 = edge * i / steps, x1 = edge * (i + 1) / steps;
            g.fill(x0, 0, x1, h, col);
            g.fill(w - x1, 0, w - x0, h, col);
        }
    }

    private static final String[] TREND = {"\u2193", "\u2192", "\u2191"};
    private static final int[] PHASE_COLOR = {0xFF7FD37F, 0xFFD8E070, 0xFFE8B050, 0xFFE07030, 0xFFD03030, 0xFF9A1050};

    /** Indicador de zona: fase y tendencia arriba a la izquierda; aviso de luna de sangre y lluvia ácida. */
    static void hud(GuiGraphicsExtractor g, DeltaTracker delta) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int phase = Math.max(0, Math.min(5, com.draxer.parasitafilia.ClientBridge.phase));
        int trend = Math.max(-1, Math.min(1, com.draxer.parasitafilia.ClientBridge.trend));
        var font = mc.font;
        var line = net.minecraft.network.chat.Component.translatable("parasitafilia.hud.phase", phase).getString() + " " + TREND[trend + 1];
        int x = 4, y = 4;
        g.fill(x - 2, y - 2, x + font.width(line) + 2, y + 10, 0x80000000);
        g.text(font, line, x, y, PHASE_COLOR[phase]);
        y += 12;
        if (com.draxer.parasitafilia.ClientBridge.bloodMoon) {
            String moon = net.minecraft.network.chat.Component.translatable("parasitafilia.hud.blood_moon").getString();
            g.fill(x - 2, y - 2, x + font.width(moon) + 2, y + 10, 0x80000000);
            g.text(font, moon, x, y, 0xFFE02020);
            y += 12;
        }
        if (com.draxer.parasitafilia.ClientBridge.acidRain && mc.level != null && mc.level.isRaining()) {
            String acid = net.minecraft.network.chat.Component.translatable("parasitafilia.hud.acid_rain").getString();
            g.fill(x - 2, y - 2, x + font.width(acid) + 2, y + 10, 0x80000000);
            g.text(font, acid, x, y, 0xFF9AE040);
        }
    }

    @EventBusSubscriber(modid = Parasitafilia.MODID, value = Dist.CLIENT)
    public static final class Layers {
        @SubscribeEvent
        public static void register(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, Parasitafilia.id("contagio"), ClientAmbient::vignette);
            event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, Parasitafilia.id("zona"), ClientAmbient::hud);
        }
    }

    // ---- Música dinámica ----
    private static net.minecraft.sounds.Music calm, tension, combat, moon;

    private static net.minecraft.sounds.Music music(net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> s, boolean replace) {
        return new net.minecraft.sounds.Music(s, replace ? 20 : 1200, replace ? 100 : 3600, replace);
    }

    @SubscribeEvent
    public static void music(net.neoforged.neoforge.client.event.SelectMusicEvent event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (calm == null) {
            calm = music(ParasiteSounds.MUSICA_CALMA, false);
            tension = music(ParasiteSounds.MUSICA_TENSION, false);
            combat = music(ParasiteSounds.MUSICA_COMBATE, true);
            moon = music(ParasiteSounds.MUSICA_LUNA, true);
        }
        boolean fighting = !mc.level.getEntitiesOfClass(com.draxer.parasitafilia.Parasite.class, mc.player.getBoundingBox().inflate(16),
            p -> p.isAggressive()).isEmpty();
        if (fighting) event.setMusic(combat);
        else if (com.draxer.parasitafilia.ClientBridge.bloodMoon) event.setMusic(moon);
        else if (com.draxer.parasitafilia.ClientBridge.phase >= 3 || intensity > 0.3f) event.setMusic(tension);
        else if (com.draxer.parasitafilia.ClientBridge.phase >= 1 && event.getOriginalMusic() == net.minecraft.sounds.Musics.GAME) event.setMusic(calm);
    }

    private ClientAmbient() {}
}
