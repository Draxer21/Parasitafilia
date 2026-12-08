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
        ticks++;
        if (ticks == 1) LOG.info("[Parasitafilia clienttest] dentro del mundo");
        if (ticks == 150) {
            var targets = mc.level.getEntitiesOfClass(InfectedMob.class, mc.player.getBoundingBox().inflate(64));
            LOG.info("[Parasitafilia clienttest] infectados visibles: {}, con doble: {}", targets.size(), targets.stream().filter(m -> m.renderDummy != null).count());
        }
        // El servidor nos lleva por la galería: una estación cada 80 ticks desde el tick 100; capturamos 60 ticks después
        if (ticks >= 160 && (ticks - 160) % 80 == 0 && shots < 38) {
            int n = shots++;
            try {
                net.minecraft.client.Screenshot.grab(mc, false);
                LOG.info("[Parasitafilia clienttest] captura {}", n);
            } catch (Throwable t) {
                LOG.error("[Parasitafilia clienttest] no se pudo capturar", t);
            }
        }
        // Al final, el panel del simbionte con un árbol a medio comprar
        if (ticks == 160 + 80 * 37 + 20) {
            com.draxer.parasitafilia.ClientBridge.symbiont = true;
            com.draxer.parasitafilia.ClientBridge.symEarned = 48;
            com.draxer.parasitafilia.ClientBridge.symSpent = 31;
            com.draxer.parasitafilia.ClientBridge.symMask = (1 << 0) | (1 << 1) | (1 << 6) | (1 << 7);
            com.draxer.parasitafilia.ClientBridge.symActive = 1;
            SimbionteScreen.open();
        }
        if (ticks == 160 + 80 * 37 + 70) {
            try { net.minecraft.client.Screenshot.grab(mc, false); LOG.info("[Parasitafilia clienttest] captura del panel"); }
            catch (Throwable t) { LOG.error("[Parasitafilia clienttest] no se pudo capturar el panel", t); }
            com.draxer.parasitafilia.ClientBridge.regCanEdit = true;
            com.draxer.parasitafilia.ClientBridge.regDay = 1;
            ReguladorScreen.open();
        }
        if (ticks == 160 + 80 * 37 + 110) {
            try { net.minecraft.client.Screenshot.grab(mc, false); LOG.info("[Parasitafilia clienttest] captura del regulador"); }
            catch (Throwable t) { LOG.error("[Parasitafilia clienttest] no se pudo capturar el regulador", t); }
        }
        if (ticks == 160 + 80 * 38 + 40) {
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
