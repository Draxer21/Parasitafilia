package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.Parasitafilia;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Capa añadida a los renderizadores vanilla: solo actúa sobre los "dobles" de los infectados.
 * Cubre el modelo original con tejido parasitario y le hace brotar crecimientos.
 */
final class InfectionLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
    private static final Identifier VEINS = Parasitafilia.id("textures/entity/infeccion_venas.png");
    static final Identifier OVERLAY = Parasitafilia.id("textures/entity/infeccion_overlay.png");

    InfectionLayer(RenderLayerParent<S, M> parent) { super(parent); }

    @Override public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        if (state.isInvisible) return;
        if (!Boolean.TRUE.equals(state.getRenderData(ClientSetup.INFECTED))) {
            submitPlayer(pose, collector, light, state);
            stumps(pose, collector, light, state);
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        // En 26.2 la versión corta de submitModel recibe el color de CONTORNO, no el tinte: usar la completa (tinte, sprite, contorno)
        collector.submitModel(getParentModel(), state, pose, RenderTypes.entityTranslucent(OVERLAY), light, overlay, 0xFFFFFFFF, null, state.outlineColor, null);
        // Venas que laten: una segunda capa cuya opacidad sube y baja con el pulso
        int pulse = (int) (90 + 150 * Math.max(0, Math.sin(state.ageInTicks * 0.25f)));
        collector.submitModel(getParentModel(), state, pose, RenderTypes.entityTranslucent(VEINS), light, overlay, (pulse << 24) | 0xFFFFFF, null, state.outlineColor, null);
        stumps(pose, collector, light, state);
        String source = state.getRenderData(ClientSetup.SOURCE);
        Integer evo = state.getRenderData(ClientSetup.EVO), seed = state.getRenderData(ClientSetup.SEED);
        float[] look = state.getRenderData(ClientSetup.LOOK);
        try {
            getParentModel().setupAnim(state);
            Deformaciones.submit(pose, collector, light, overlay, getParentModel(), source == null ? "" : source,
                evo == null ? 0 : evo, seed == null ? 0 : seed, state.ageInTicks, look == null ? 0 : look[0], look == null ? 0 : look[1]);
        } catch (Throwable t) {
            InfectedRenderer.report("deformaciones", source, t);
            Growths.submit(pose, collector, light, overlay, state.boundingBoxWidth, state.boundingBoxHeight, state.scale, state.ageInTicks);
        }
    }

    private void stumps(PoseStack pose, SubmitNodeCollector collector, int light, S state) {
        Integer cuts = state.getRenderData(CortesCliente.CUTS);
        if (cuts == null || cuts == 0) return;
        try {
            getParentModel().setupAnim(state);
            CortesCliente.stumps(pose, collector, light, LivingEntityRenderer.getOverlayCoords(state, 0), getParentModel().root(), cuts,
                com.draxer.parasitafilia.Cortes.bony(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(state.entityType).getPath()));
        } catch (Throwable t) { InfectedRenderer.report("muñón", state.entityType, t); }
    }

    /** Contagio visible en jugadores: el tejido se extiende por la piel según la etapa; los simbiontes, en violeta. */
    private void submitPlayer(PoseStack pose, SubmitNodeCollector collector, int light, S state) {
        if (!(state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState avatar)) return;
        Integer stage = com.draxer.parasitafilia.ClientBridge.STAGES.get(avatar.id);
        if (stage == null || stage <= 0) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        int color = stage == 9 ? 0xB09040C0 : ((Math.min(255, 50 + stage * 40)) << 24) | 0xFFFFFF;
        collector.submitModel(getParentModel(), state, pose, RenderTypes.entityTranslucent(OVERLAY), light, overlay, color, null, state.outlineColor, null);
        if (stage >= 4 && stage != 9)
            Growths.submit(pose, collector, light, overlay, state.boundingBoxWidth, state.boundingBoxHeight, state.scale * 0.5f, state.ageInTicks);
    }
}
