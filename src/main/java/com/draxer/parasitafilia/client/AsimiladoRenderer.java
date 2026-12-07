package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.Asimilado;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/**
 * Asimilado de jugador: se dibuja con el modelo y la skin del jugador (Maniquí doble), su equipo y la infección encima.
 * Si no viene de un jugador (o el doble no está listo), usa el modelo propio del Asimilado.
 */
final class AsimiladoRenderer extends ClientSetup.Renderer<Asimilado> {
    AsimiladoRenderer(EntityRendererProvider.Context ctx, Identifier skin) {
        super(ctx, new Models.AsimiladoHumano(Meshes.asimiladoHumano()), skin, 1.0f, 0.5f);
    }

    @Override public void extractRenderState(Asimilado mob, ParasiteRenderState state, float partialTick) {
        super.extractRenderState(mob, state, partialTick);
        int visor = ClientSetup.visorOutline(mob);
        if (visor != 0) state.outlineColor = visor;
        state.inner = null;
        state.rise = mob.riseProgress(partialTick);
        state.bodyYaw = mob.yBodyRot;
        if (!mob.hasOwner() || mob.renderDummy == null) return;
        try {
            EntityRenderState inner = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(mob.renderDummy, partialTick);
            inner.setRenderData(ClientSetup.INFECTED, Boolean.TRUE);
            inner.setRenderData(ClientSetup.SOURCE, "asimilado");
            inner.setRenderData(ClientSetup.EVO, mob.evoStage());
            inner.setRenderData(ClientSetup.SEED, mob.getId());
            inner.setRenderData(ClientSetup.LOOK, ClientSetup.lookAt(mob, partialTick));
            inner.nameTag = state.nameTag;
            inner.nameTagAttachment = state.nameTagAttachment;
            inner.outlineColor = state.outlineColor;
            inner.lightCoords = state.lightCoords;
            if (inner instanceof LivingEntityRenderState living) {
                float fuse = mob.fuseProgress(partialTick), birth = mob.birthProgress(partialTick);
                living.scale *= (1 - 0.65f * fuse) * (1 - 0.6f * birth);
            }
            state.inner = inner;
        } catch (Throwable t) {
            InfectedRenderer.report("asimilado", "mannequin", t);
            state.inner = null;
        }
    }

    @Override public void submit(ParasiteRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.inner == null) { super.submit(state, pose, collector, camera); return; }
        boolean shaking = state.shake > 0 || state.rise > 0;
        if (shaking) { pose.pushPose(); Shake.rise(pose, state.bodyYaw, state.rise); if (state.shake > 0) Shake.apply(pose, state.ageInTicks, state.shake); }
        try {
            submitInner(state.inner, pose, collector, camera);
        } catch (Throwable t) {
            InfectedRenderer.report("asimilado", "mannequin", t);
            // Si el renderizador del jugador falla, vuelve al modelo propio
            if (shaking) pose.popPose();
            super.submit(state, pose, collector, camera);
            return;
        }
        if (shaking) pose.popPose();
    }

    private static <S extends EntityRenderState> void submitInner(S inner, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(inner).submit(inner, pose, collector, camera);
    }
}
