package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.Parasitafilia;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Crecimientos parasitarios (tentáculos, pústulas y quitina) que brotan del lomo de cada infectado. */
final class Growths {
    static final Identifier TEXTURE = Parasitafilia.id("textures/entity/crecimientos.png");
    private static ModelPart part;

    private static ModelPart part() {
        if (part != null) return part;
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        r.addOrReplaceChild("mass", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -3, -2, 6, 4, 5), PartPose.ZERO);
        r.addOrReplaceChild("pustule1", CubeListBuilder.create().texOffs(0, 10).addBox(-1.5f, -1.5f, -1.5f, 3, 3, 3), PartPose.offset(3, -3, 1));
        r.addOrReplaceChild("pustule2", CubeListBuilder.create().texOffs(0, 10).addBox(-1, -1, -1, 2, 2, 2), PartPose.offset(-3.5f, -2, 2));
        r.addOrReplaceChild("plate", CubeListBuilder.create().texOffs(12, 10).addBox(-2.5f, -0.5f, -2, 5, 1, 4), PartPose.offsetAndRotation(-1, -3.5f, 0, 0.3f, 0, -0.4f));
        float[][] t = {{-1.5f, -2, 2, 0.9f, -0.5f}, {1.5f, -2.5f, 2, 1.1f, 0.6f}, {0, -3, 0, 0.3f, 0}};
        for (int i = 0; i < t.length; i++) {
            var base = r.addOrReplaceChild("tentacle" + i, CubeListBuilder.create().texOffs(0, 16).addBox(-0.75f, -6, -0.75f, 1.5f, 6, 1.5f),
                PartPose.offsetAndRotation(t[i][0], t[i][1], t[i][2], t[i][3], t[i][4], 0));
            base.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(8, 16).addBox(-0.5f, -5, -0.5f, 1, 5, 1),
                PartPose.offsetAndRotation(0, -6, 0, 0.5f, 0, 0));
        }
        part = LayerDefinition.create(mesh, 32, 32).bakeRoot();
        return part;
    }

    /** Dibuja el cúmulo en el espacio del modelo de un mob vivo (pies en y=1.501, frente en -z). */
    static void submit(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, float width, float height, float scale, float age) {
        float s = Math.max(0.3f, Math.min(4f, width / Math.max(0.01f, scale)));
        pose.pushPose();
        pose.translate(0, 1.501f - 0.82f * height / Math.max(0.01f, scale), 0.22f * width / Math.max(0.01f, scale));
        pose.scale(s, s, s);
        wiggle(age);
        collector.submitModelPart(part(), pose, RenderTypes.entityCutout(TEXTURE), light, overlay, null);
        pose.popPose();
    }

    /** Variante para renderizadores no vivos (dragón): centro del cuerpo, espacio de mundo. */
    static void submitLoose(PoseStack pose, SubmitNodeCollector collector, int light, float width, float height, float bodyRot, float age) {
        pose.pushPose();
        pose.translate(0, height * 0.55f, 0);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180 - bodyRot));
        pose.scale(-1, -1, 1);
        float s = Math.min(6f, width * 0.35f);
        pose.scale(s, s, s);
        wiggle(age);
        collector.submitModelPart(part(), pose, RenderTypes.entityCutout(TEXTURE), light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, null);
        pose.popPose();
    }

    private static void wiggle(float age) {
        var root = part();
        for (int i = 0; i < 3; i++) {
            var t = root.getChild("tentacle" + i);
            t.zRot = (float) Math.sin(age * 0.12f + i * 2.1f) * 0.25f;
            t.getChild("tip").xRot = 0.5f + (float) Math.sin(age * 0.15f + i) * 0.35f;
        }
    }

    private Growths() {}
}
