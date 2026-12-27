package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.Cortes;
import com.draxer.parasitafilia.InfectedMob;
import com.draxer.parasitafilia.Miembro;
import com.draxer.parasitafilia.ParasiteEntities;
import com.draxer.parasitafilia.Parasitafilia;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.HashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;

/** Lado visual del desmembramiento: ocultar piezas, dibujar muñones y lanzar el miembro con la textura de su dueño. */
public final class CortesCliente {
    private CortesCliente() {}

    public static final ContextKey<Integer> CUTS = new ContextKey<>(Parasitafilia.id("cortes"));
    private static final int MAX = 40;
    private static final ArrayDeque<Miembro> FLYING = new ArrayDeque<>();
    private static int nextId = -1_900_000_000;
    private static final int[] BITS = {Cortes.CABEZA, Cortes.BRAZO_D, Cortes.BRAZO_I, Cortes.PIERNA_D, Cortes.PIERNA_I};
    private static final String[] NAMES = {"head", "right_arm", "left_arm", "right_leg", "left_leg"};

    /** Pieza dibujable: geometría propia (no la compartida), centro, tamaño y textura. */
    record Look(ModelPart part, float cx, float cy, float cz, float thick, float scale, Identifier texture, boolean infected) {}

    /** Oculta lo que falta y devuelve lo que ya no falta. */
    public static void apply(ModelPart root, int before, int now) {
        for (int i = 0; i < BITS.length; i++) {
            if (((before ^ now) & BITS[i]) == 0) continue;
            var p = find(root, i);
            if (p != null) p.visible = (now & BITS[i]) == 0;
        }
    }

    private static ModelPart find(ModelPart root, int i) {
        var path = Deformaciones.path(root, NAMES[i]);
        if (path == null && (i == 1 || i == 2)) path = Deformaciones.path(root, "arms");
        return path == null ? null : path.get(path.size() - 1);
    }

    /** Muñón en el lugar de cada pieza que falta. El modelo padre ya debe estar posado para este mob. */
    static void stumps(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, ModelPart root, int mask, boolean bony) {
        ModelPart done = null;
        for (int i = 0; i < BITS.length; i++) {
            if ((mask & BITS[i]) == 0) continue;
            var path = Deformaciones.path(root, NAMES[i]);
            boolean crossed = path == null;
            if (crossed) path = Deformaciones.path(root, "arms");
            if (path == null) continue;
            var part = path.get(path.size() - 1);
            if (part == done) continue;
            done = part;
            float[] b = Deformaciones.bounds(part);
            float w = b[3] - b[0], d = b[5] - b[2];
            pose.pushPose();
            root.translateAndRotate(pose);
            for (var p : path) p.translateAndRotate(pose);
            pose.translate((b[0] + b[3]) / 32f, (i == 0 ? b[4] : b[1]) / 16f, (b[2] + b[5]) / 32f);
            if (i == 0) pose.mulPose(Axis.XP.rotationDegrees(180));     // el del cuello mira hacia arriba
            if (!bony) {
                pose.pushPose();
                float k = i == 0 ? 0.62f : 0.94f;
                pose.scale(w / 4f * k, 1, d / 4f * k);
                Deformaciones.stump(pose, collector, light, overlay, "munon");
                pose.popPose();
            }
            float t = i == 0 ? 1.3f : crossed ? 1.2f : bony ? 1f : 0.9f;
            pose.scale(t, 1, t);
            Deformaciones.stump(pose, collector, light, overlay, "hueso");
            pose.popPose();
        }
    }

    /** Llega un corte: crea el miembro que vuela, copiado del modelo y la textura de ese mob. */
    static void cut(int entityId, int limb, double px, double pz) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(entityId) instanceof LivingEntity victim)) return;
        try {
            Look look = look(victim, limb);
            if (look == null) return;
            FLYING.removeIf(Entity::isRemoved);
            while (FLYING.size() >= MAX) FLYING.poll().discard();
            var m = new Miembro(ParasiteEntities.MIEMBRO.get(), mc.level);
            m.setId(nextId++);
            m.look = look;
            String kind = victim instanceof InfectedMob im ? im.sourceId()
                : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).getPath();
            m.gore = look.infected ? Parasitafilia.BIOMASA.get().defaultBlockState()
                : Cortes.bony(kind) ? Blocks.BONE_BLOCK.defaultBlockState() : m.gore;
            double yaw = Math.toRadians(victim.yBodyRot);
            double side = (limb == Cortes.BRAZO_D ? 0.35 : limb == Cortes.BRAZO_I ? -0.35 : limb == Cortes.PIERNA_D ? 0.12 : limb == Cortes.PIERNA_I ? -0.12 : 0) * look.scale;
            double sx = -Math.cos(yaw) * side, sz = -Math.sin(yaw) * side;
            double h = victim.getBbHeight() * (limb == Cortes.CABEZA ? 0.85 : limb < Cortes.PIERNA_D ? 0.55 : 0.2);
            m.setPos(victim.getX() + sx, victim.getY() + h, victim.getZ() + sz);
            m.setOldPosAndRot();
            var r = mc.level.getRandom();
            m.heading = r.nextFloat() * 360;
            m.setDeltaMovement(px + sx * 0.35 + (r.nextDouble() - 0.5) * 0.08, 0.24 + r.nextDouble() * 0.12, pz + sz * 0.35 + (r.nextDouble() - 0.5) * 0.08);
            mc.level.addEntity(m);
            FLYING.add(m);
            if (Boolean.getBoolean("parasitafilia.clienttest"))
                com.mojang.logging.LogUtils.getLogger().info("[Parasitafilia clienttest] miembro {} de {} con textura {}", limb, kind, look.texture);
        } catch (Throwable t) { InfectedRenderer.report("miembro", victim.getType(), t); }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Look look(LivingEntity victim, int limb) {
        boolean infected = victim instanceof InfectedMob;
        Entity body = infected ? ((InfectedMob) victim).renderDummy : victim;
        if (body == null) return null;
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        if (!(dispatcher.getRenderer(body) instanceof LivingEntityRenderer renderer)) return null;
        var state = (LivingEntityRenderState) dispatcher.extractEntity(body, 1);
        ModelPart root = renderer.getModel().root();
        int i = Integer.numberOfTrailingZeros(limb);
        ModelPart source = find(root, i);
        if (source == null) return null;
        float[] b = Deformaciones.bounds(source);
        return new Look(copy(source), (b[0] + b[3]) / 2, (b[1] + b[4]) / 2, (b[2] + b[5]) / 2, Math.min(b[3] - b[0], b[5] - b[2]),
            state.scale * root.xScale, renderer.getTextureLocation(state), infected);
    }

    /** Copia de la geometría sin la pose: la original cambia con cada mob que se dibuja. */
    private static ModelPart copy(ModelPart p) {
        var kids = new HashMap<String, ModelPart>();
        for (var e : Deformaciones.children(p).entrySet()) {
            var k = copy(e.getValue());
            k.loadPose(e.getValue().getInitialPose());
            kids.put(e.getKey(), k);
        }
        return new ModelPart(Deformaciones.cubes(p), kids);
    }

    static final class State extends EntityRenderState { Look look; float spin, heading, shrink; }

    static final class Renderer extends EntityRenderer<Miembro, State> {
        Renderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0.2f; }
        @Override public State createRenderState() { return new State(); }
        @Override public void extractRenderState(Miembro m, State s, float partial) {
            super.extractRenderState(m, s, partial);
            s.look = (Look) m.look;
            s.spin = Mth.lerp(partial, m.spinO, m.spin);
            s.heading = m.heading;
            s.shrink = Math.min(1, (Miembro.LIFE - m.tickCount - partial) / 20f);
        }
        @Override public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            super.submit(s, pose, collector, camera);
            if (s.look == null || s.shrink <= 0) return;
            var l = s.look;
            float k = l.scale * s.shrink;
            pose.pushPose();
            pose.translate(0, l.thick / 32f * k, 0);
            pose.mulPose(Axis.YP.rotationDegrees(s.heading));
            pose.mulPose(Axis.XP.rotationDegrees(s.spin));
            pose.scale(-k, -k, k);
            pose.translate(-l.cx / 16f, -l.cy / 16f, -l.cz / 16f);
            collector.submitModelPart(l.part, pose, RenderTypes.entityCutout(l.texture), s.lightCoords, OverlayTexture.NO_OVERLAY, null);
            if (l.infected) collector.submitModelPart(l.part, pose, RenderTypes.entityTranslucent(InfectionLayer.OVERLAY), s.lightCoords, OverlayTexture.NO_OVERLAY, null);
            pose.popPose();
        }
    }
}
