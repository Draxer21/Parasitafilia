package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.InfectedMob;
import com.draxer.parasitafilia.Parasitafilia;
import com.mojang.logging.LogUtils;
import java.util.Comparator;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

/**
 * Prueba visual en CI (solo con -Dparasitafilia.clienttest=true): el cliente entra al servidor de prueba,
 * mira a varios infectados, saca capturas y registra si el cuerpo vanilla se pudo dibujar.
 */
@EventBusSubscriber(modid = Parasitafilia.MODID, value = Dist.CLIENT)
public final class ClientSelfTest {
    private static final Logger LOG = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("parasitafilia.clienttest");
    private static int ticks = -1, shots;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!ENABLED) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (mc.screen != null && ticks > 0) mc.setScreen(null);
        ticks++;
        if (ticks == 1) LOG.info("[Parasitafilia clienttest] dentro del mundo");
        if (ticks >= 200 && ticks % 60 == 0 && shots < 6) {
            var targets = mc.level.getEntitiesOfClass(InfectedMob.class, mc.player.getBoundingBox().inflate(48));
            targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(mc.player)));
            if (targets.size() > shots) look(mc, targets.get(shots * Math.max(1, targets.size() / 7)));
            int withDummy = (int) targets.stream().filter(m -> m.renderDummy != null).count();
            LOG.info("[Parasitafilia clienttest] infectados visibles: {}, con doble: {}", targets.size(), withDummy);
        }
        if (ticks >= 220 && (ticks - 20) % 60 == 0 && shots < 6) {
            int n = shots++;
            try {
                net.minecraft.client.Screenshot.grab(mc.gameDirectory, "parasitafilia_" + n + ".png", mc.getMainRenderTarget(), 1,
                    msg -> LOG.info("[Parasitafilia clienttest] captura {}: {}", n, msg.getString()));
            } catch (Throwable t) {
                LOG.error("[Parasitafilia clienttest] no se pudo capturar", t);
            }
        }
        if (ticks == 620) {
            LOG.info("[Parasitafilia clienttest] FIN");
            mc.stop();
        }
    }

    private static void look(Minecraft mc, Entity target) {
        var p = mc.player;
        var d = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(p.getEyePosition());
        // Se acerca a 4 bloques del objetivo para que se vea grande
        var dir = d.normalize();
        var dest = target.position().subtract(dir.x * 4, 0, dir.z * 4);
        p.setPos(dest.x, Math.max(dest.y, target.getY()) + 1, dest.z);
        d = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(p.getEyePosition());
        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90);
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        p.setYRot(yaw); p.setXRot(pitch); p.yRotO = yaw; p.xRotO = pitch;
        p.getAbilities().flying = true;
        LOG.info("[Parasitafilia clienttest] mirando a {}", target.getType());
    }

    private ClientSelfTest() {}
}
