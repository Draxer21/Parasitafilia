package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.Gusano;
import com.draxer.parasitafilia.Parasitafilia;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Cabeza del gusano + segmentos que siguen el camino recorrido. */
final class GusanoRenderer extends ClientSetup.Renderer<Gusano> {
    private static final Identifier SKIN = Parasitafilia.id("textures/entity/gusano.png");
    private final ModelPart segment = Meshes.gusanoSegmento();

    GusanoRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Models.GusanoCabeza(Meshes.gusanoCabeza()), SKIN, 1.0f, 1.5f);
    }

    @Override public void extractRenderState(Gusano mob, ParasiteRenderState state, float partialTick) {
        super.extractRenderState(mob, state, partialTick);
        int visor = ClientSetup.visorOutline(mob);
        if (visor != 0) state.outlineColor = visor;
        List<Vec3> offsets = new ArrayList<>();
        Vec3 here = mob.getPosition(partialTick);
        int i = 0;
        for (Vec3 p : mob.trail) {
            if (++i % 3 != 0) continue;
            offsets.add(p.subtract(here));
            if (offsets.size() >= Gusano.SEGMENTS) break;
        }
        state.segments = offsets;
    }

    @Override public void submit(ParasiteRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, pose, collector, camera);
        if (state.segments == null) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        int n = 0;
        for (Vec3 off : state.segments) {
            float scale = 1.0f - n++ * 0.06f;
            pose.pushPose();
            pose.translate(off.x, off.y + 1.0, off.z);
            pose.scale(-scale, -scale, scale);
            collector.submitModelPart(segment, pose, RenderTypes.entityCutout(SKIN), state.lightCoords, overlay, null);
            pose.popPose();
        }
    }
}
