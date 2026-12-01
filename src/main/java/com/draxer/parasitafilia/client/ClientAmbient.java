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

    @EventBusSubscriber(modid = Parasitafilia.MODID, value = Dist.CLIENT)
    public static final class Layers {
        @SubscribeEvent
        public static void register(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, Parasitafilia.id("contagio"), ClientAmbient::vignette);
        }
    }

    private ClientAmbient() {}
}
