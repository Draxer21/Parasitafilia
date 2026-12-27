package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.InfectedMob;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/**
 * Dibuja un infectado delegando en el renderizador vanilla del mob original (a través de su doble),
 * de modo que conserva cuerpo y animaciones; la {@link InfectionLayer} añade la infección encima.
 */
public final class InfectedRenderer extends EntityRenderer<InfectedMob, InfectedRenderState> {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static final java.util.Set<String> REPORTED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Registra una sola vez por tipo y etapa por qué no se pudo dibujar el cuerpo vanilla. */
    static void report(String where, Object type, Throwable t) {
        if (REPORTED.add(where + ":" + type)) LOG.error("[Parasitafilia render] fallo en {} para {}", where, type, t);
    }

    InfectedRenderer(EntityRendererProvider.Context ctx, float shadow) {
        super(ctx);
        this.shadowRadius = shadow;
    }

    @Override public InfectedRenderState createRenderState() { return new InfectedRenderState(); }

    @Override public void extractRenderState(InfectedMob mob, InfectedRenderState state, float partialTick) {
        super.extractRenderState(mob, state, partialTick);
        state.inner = null;
        state.bodyRot = mob.yBodyRot;
        state.rise = mob.riseProgress(partialTick);
        var dummy = mob.renderDummy;
        if (dummy == null) { if (mob.tickCount > 40) report("doble nulo", mob.getType(), new IllegalStateException("renderDummy == null")); return; }
        try {
            EntityRenderState inner = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(dummy, partialTick);
            inner.setRenderData(ClientSetup.INFECTED, Boolean.TRUE);
            inner.setRenderData(ClientSetup.SOURCE, mob.sourceId());
            inner.setRenderData(CortesCliente.CUTS, com.draxer.parasitafilia.Cortes.mask(mob));
            inner.setRenderData(ClientSetup.EVO, mob.evoStage());
            inner.setRenderData(ClientSetup.SEED, mob.getId());
            inner.setRenderData(ClientSetup.LOOK, ClientSetup.lookAt(mob, partialTick));
            inner.nameTag = null;
            inner.lightCoords = state.lightCoords;
            int visor = ClientSetup.visorOutline(mob);
            if (visor != 0) { inner.outlineColor = visor; state.outlineColor = visor; }
            float fuse = mob.fuseProgress(partialTick), birth = mob.birthProgress(partialTick);
            state.shake = Math.max(fuse, birth * 0.6f);
            if (inner instanceof LivingEntityRenderState living) {
                living.scale *= (1 - 0.65f * fuse) * (1 - 0.6f * birth);
                // Movimiento antinatural: tirones, la cabeza que gira de golpe hacia atrás y un andar a trompicones
                float age = mob.tickCount + partialTick;
                float jerk = Twitch.jerk(mob.getId(), age);
                if (jerk != 0) {
                    living.yRot += jerk * 70;
                    state.shake = Math.max(state.shake, Math.abs(jerk) * 0.12f);
                }
                float spin = (age + Math.floorMod(mob.getId() * 53, 400)) % 400;
                if (spin < 25) living.yRot += 180 * (float) Math.sin(Math.min(1, spin / 6f) * Math.PI / 2) * (spin > 19 ? (25 - spin) / 6f : 1);
                living.walkAnimationPos += (float) Math.sin(age * 0.9f + mob.getId()) * 0.35f * living.walkAnimationSpeed;
            }
            state.inner = inner;
        } catch (Throwable t) {
            report("extract", dummy.getType(), t);
            state.inner = null;
        }
    }

    @Override public void submit(InfectedRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        boolean shaking = state.shake > 0 || state.rise > 0;
        if (shaking) { pose.pushPose(); Shake.rise(pose, state.bodyRot, state.rise); if (state.shake > 0) Shake.apply(pose, state.ageInTicks, state.shake); }
        if (state.inner != null) {
            try {
                submitInner(state.inner, pose, collector, camera);
                if (!(state.inner instanceof LivingEntityRenderState))
                    Growths.submitLoose(pose, collector, state.lightCoords, state.boundingBoxWidth, state.boundingBoxHeight, state.bodyRot, state.ageInTicks);
            } catch (Throwable t) {
                report("submit", state.inner.entityType, t);
                // Si el renderizador vanilla no acepta el doble, al menos se ven los crecimientos.
                Growths.submitLoose(pose, collector, state.lightCoords, state.boundingBoxWidth, state.boundingBoxHeight, state.bodyRot, state.ageInTicks);
            }
        }
        else Growths.submitLoose(pose, collector, state.lightCoords, state.boundingBoxWidth, state.boundingBoxHeight, state.bodyRot, state.ageInTicks);
        if (shaking) pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    private static <S extends EntityRenderState> void submitInner(S inner, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        boolean dragon = inner.entityType == net.minecraft.world.entity.EntityTypes.ENDER_DRAGON;
        if (dragon) DragonInfectadoRenderer.force = true;
        try { Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(inner).submit(inner, pose, collector, camera); }
        finally { if (dragon) DragonInfectadoRenderer.force = false; }
    }
}
