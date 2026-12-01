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
    static final Identifier OVERLAY = Parasitafilia.id("textures/entity/infeccion_overlay.png");

    InfectionLayer(RenderLayerParent<S, M> parent) { super(parent); }

    @Override public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        if (!Boolean.TRUE.equals(state.getRenderData(ClientSetup.INFECTED)) || state.isInvisible) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        collector.submitModel(getParentModel(), state, pose, RenderTypes.entityTranslucent(OVERLAY), light, overlay, 0xFFFFFFFF, null);
        Growths.submit(pose, collector, light, overlay, state.boundingBoxWidth, state.boundingBoxHeight, state.scale, state.ageInTicks);
    }
}
