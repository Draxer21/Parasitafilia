package com.draxer.parasitafilia.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Geometría (cubos) de cada parásito. Diseños originales de Parasitafilia. */
final class Meshes {
    private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
    }
    private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d, float grow) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d, new CubeDeformation(grow));
    }

    static ModelPart rastrero() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var head = r.addOrReplaceChild("head", box(0, 0, -2, -2, -3, 4, 3, 3), PartPose.offset(0, 21, -4));
        head.addOrReplaceChild("mandible_l", box(14, 0, -0.5f, 0, -2.5f, 1, 1, 3), PartPose.offset(-1.3f, 0.3f, -2.5f));
        head.addOrReplaceChild("mandible_r", box(14, 0, -0.5f, 0, -2.5f, 1, 1, 3), PartPose.offset(1.3f, 0.3f, -2.5f));
        head.addOrReplaceChild("eyes", box(22, 0, -1.5f, -2.6f, -3.2f, 3, 1, 1), PartPose.ZERO);
        var s1 = r.addOrReplaceChild("seg1", box(0, 6, -2.5f, -2.5f, 0, 5, 4, 4), PartPose.offset(0, 21, -4));
        var s2 = s1.addOrReplaceChild("seg2", box(0, 14, -2, -2, 0, 4, 3, 4), PartPose.offset(0, 0, 4));
        s2.addOrReplaceChild("seg3", box(0, 21, -1.5f, -1.5f, 0, 3, 2, 3), PartPose.offset(0, 0.3f, 4));
        s1.addOrReplaceChild("spine1", box(28, 6, -0.5f, -2, 0, 1, 2, 1), PartPose.offsetAndRotation(0, -2.5f, 1, -0.5f, 0, 0));
        s2.addOrReplaceChild("spine2", box(28, 6, -0.5f, -2, 0, 1, 2, 1), PartPose.offsetAndRotation(0, -2, 1, -0.5f, 0, 0));
        float[] zs = {-3f, -0.5f, 2f};
        for (int i = 0; i < 3; i++) {
            r.addOrReplaceChild("leg_l" + i, box(32, 0, -4, -0.5f, -0.5f, 4, 1, 1), PartPose.offsetAndRotation(-2, 21.5f, zs[i], 0, 0, -0.55f));
            r.addOrReplaceChild("leg_r" + i, box(32, 0, 0, -0.5f, -0.5f, 4, 1, 1), PartPose.offsetAndRotation(2, 21.5f, zs[i], 0, 0, 0.55f));
        }
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    static ModelPart asimiladoHumano() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var head = r.addOrReplaceChild("head", box(0, 0, -4, -8, -4, 8, 6, 8), PartPose.ZERO);
        head.addOrReplaceChild("jaw", box(0, 14, -4, 0, -8, 8, 2, 8, -0.2f).texOffs(32, 0).addBox(-3, -1, -8.5f, 6, 1, 1), PartPose.offset(0, -2, 4));
        head.addOrReplaceChild("growth", box(32, 14, -2, -3, -2, 4, 4, 4), PartPose.offsetAndRotation(2.5f, -8, 1, 0, 0, 0.4f));
        var body = r.addOrReplaceChild("body", box(16, 24, -4, 0, -2, 8, 12, 4), PartPose.ZERO);
        body.addOrReplaceChild("tumor", box(40, 24, -2.5f, -2.5f, -2.5f, 5, 5, 5), PartPose.offsetAndRotation(3.5f, 2, 0.5f, 0.3f, 0.2f, 0.2f));
        body.addOrReplaceChild("ribs", box(40, 36, -3.5f, 0, -0.5f, 7, 5, 1, 0.1f), PartPose.offset(0, 4, -2.2f));
        var t1 = body.addOrReplaceChild("tentacle1", box(0, 50, -1, -1, 0, 2, 2, 6), PartPose.offsetAndRotation(-1, 3, 2, 0.7f, -0.3f, 0));
        var t2 = t1.addOrReplaceChild("tentacle2", box(16, 50, -0.75f, -0.75f, 0, 1.5f, 1.5f, 6), PartPose.offsetAndRotation(0, 0, 6, -0.5f, 0, 0));
        t2.addOrReplaceChild("tentacle3", box(32, 50, -0.5f, -0.5f, 0, 1, 1, 5), PartPose.offsetAndRotation(0, 0, 6, -0.5f, 0, 0));
        r.addOrReplaceChild("arm_r", box(40, 44, -3, -2, -2, 4, 12, 4), PartPose.offset(-5, 2, 0));
        var armL = r.addOrReplaceChild("arm_l", box(48, 0, -1, -2, -2, 4, 14, 4), PartPose.offset(5, 2, 0));
        armL.addOrReplaceChild("claw", box(56, 18, -0.5f, 0, -0.5f, 1, 4, 1).texOffs(56, 18).addBox(1.5f, 0, -0.5f, 1, 4, 1), PartPose.offset(0.5f, 12, -1));
        r.addOrReplaceChild("leg_r", box(0, 24, -2, 0, -2, 4, 12, 4), PartPose.offset(-1.9f, 12, 0));
        r.addOrReplaceChild("leg_l", box(0, 24, -2, 0, -2, 4, 12, 4), PartPose.offset(1.9f, 12, 0));
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    static ModelPart asimiladoBestia() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var body = r.addOrReplaceChild("body", box(0, 0, -4, -3, -8, 8, 7, 16), PartPose.offset(0, 13, 0));
        for (int i = 0; i < 4; i++)
            body.addOrReplaceChild("spine" + i, box(48, 0, -0.5f, -4, -0.5f, 1, 4, 1), PartPose.offsetAndRotation((i % 2 == 0 ? -1.5f : 1.5f), -3, -6 + i * 4, -0.5f, 0, (i % 2 == 0 ? -0.2f : 0.2f)));
        body.addOrReplaceChild("growth", box(0, 44, -3, -3, -3, 6, 5, 6), PartPose.offsetAndRotation(-2.5f, -2, 2, 0.2f, 0.3f, -0.3f));
        var head = r.addOrReplaceChild("head", box(0, 23, -3, -3, -6, 6, 6, 6), PartPose.offset(0, 12, -8));
        head.addOrReplaceChild("jaw", box(24, 23, -2.5f, 0, -6, 5, 2, 6), PartPose.offset(0, 2.5f, 0.5f));
        head.addOrReplaceChild("mandible_l", box(48, 6, -0.5f, 0, -3, 1, 3, 3), PartPose.offsetAndRotation(-3, 0, -5, 0, 0.4f, 0.3f));
        head.addOrReplaceChild("mandible_r", box(48, 6, -0.5f, 0, -3, 1, 3, 3), PartPose.offsetAndRotation(3, 0, -5, 0, -0.4f, -0.3f));
        var tail = r.addOrReplaceChild("tail", box(24, 35, -1, -1, 0, 2, 2, 7), PartPose.offsetAndRotation(0, 11, 8, -0.5f, 0, 0));
        tail.addOrReplaceChild("tail2", box(24, 44, -0.5f, -0.5f, 0, 1, 1, 6), PartPose.offsetAndRotation(0, 0, 7, 0.4f, 0, 0));
        r.addOrReplaceChild("leg_fl", box(0, 35, -1.5f, 0, -1.5f, 3, 8, 3), PartPose.offset(-3, 16, -6));
        r.addOrReplaceChild("leg_fr", box(0, 35, -1.5f, 0, -1.5f, 3, 8, 3), PartPose.offset(3, 16, -6));
        r.addOrReplaceChild("leg_bl", box(12, 35, -1.5f, 0, -1.5f, 3, 8, 3), PartPose.offset(-3, 16, 6));
        r.addOrReplaceChild("leg_br", box(12, 35, -1.5f, 0, -1.5f, 3, 8, 3), PartPose.offset(3, 16, 6));
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    static ModelPart escupidor() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var sac = r.addOrReplaceChild("sac", box(0, 0, -6, -10, -6, 12, 10, 12), PartPose.offset(0, 14, 2));
        sac.addOrReplaceChild("pustule1", box(48, 0, -1.5f, -1.5f, -1.5f, 3, 3, 3), PartPose.offset(-5, -8, 3));
        sac.addOrReplaceChild("pustule2", box(48, 0, -1.5f, -1.5f, -1.5f, 3, 3, 3), PartPose.offset(4.5f, -6, 5));
        sac.addOrReplaceChild("pustule3", box(48, 6, -2, -2, -2, 4, 4, 4), PartPose.offset(1, -10, 0));
        var neck = r.addOrReplaceChild("neck", box(0, 22, -2, -9, -2, 4, 9, 4), PartPose.offsetAndRotation(0, 8, -3, 0.35f, 0, 0));
        var head = neck.addOrReplaceChild("head", box(16, 22, -3, -4, -5, 6, 5, 6), PartPose.offset(0, -9, 0));
        head.addOrReplaceChild("lip_top", box(16, 33, -2.5f, -1, -3, 5, 1, 3), PartPose.offset(0, -0.5f, -5));
        head.addOrReplaceChild("lip_bottom", box(16, 33, -2.5f, 0, -3, 5, 1, 3), PartPose.offset(0, 0.5f, -5));
        head.addOrReplaceChild("frill", box(40, 22, -5, -3, 0, 10, 6, 1), PartPose.offsetAndRotation(0, -2, 0.5f, -0.3f, 0, 0));
        float[][] legs = {{-4, -2}, {4, -2}, {-4, 6}, {4, 6}};
        for (int i = 0; i < 4; i++) {
            var upper = r.addOrReplaceChild("leg" + i, box(0, 40, -1, 0, -1, 2, 6, 2), PartPose.offsetAndRotation(legs[i][0], 12, legs[i][1], 0, 0, legs[i][0] < 0 ? 0.6f : -0.6f));
            upper.addOrReplaceChild("lower", box(8, 40, -1, 0, -1, 2, 8, 2), PartPose.offsetAndRotation(0, 6, 0, 0, 0, legs[i][0] < 0 ? -0.75f : 0.75f));
        }
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    static ModelPart bruto() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var body = r.addOrReplaceChild("body", box(0, 0, -7, -14, -4.5f, 14, 14, 9), PartPose.offsetAndRotation(0, 12, 0, 0.35f, 0, 0));
        body.addOrReplaceChild("hump", box(46, 0, -5, -4, -3, 10, 7, 7), PartPose.offsetAndRotation(0, -13, 3, -0.4f, 0, 0));
        body.addOrReplaceChild("growth_l", box(80, 0, -3, -3, -3, 6, 6, 6), PartPose.offsetAndRotation(-6, -10, 3, 0.3f, 0.4f, 0));
        body.addOrReplaceChild("spines", box(80, 12, -4, -5, 0, 8, 5, 1).texOffs(80, 12).addBox(-3, -4, 3, 6, 4, 1), PartPose.offsetAndRotation(0, -15, 1, -0.6f, 0, 0));
        var head = body.addOrReplaceChild("head", box(0, 23, -3.5f, -5, -6, 7, 6, 6), PartPose.offsetAndRotation(0, -12, -4.5f, -0.35f, 0, 0));
        head.addOrReplaceChild("jaw", box(26, 23, -3, 0, -6, 6, 2, 6).texOffs(26, 31).addBox(-2.5f, -1, -6.2f, 5, 1, 1), PartPose.offset(0, 1, 0));
        var armR = r.addOrReplaceChild("arm_r", box(0, 35, -6, -2, -3, 6, 16, 6), PartPose.offset(-7.5f, 1, -2));
        armR.addOrReplaceChild("fist", box(24, 35, -3.5f, 0, -3.5f, 7, 6, 7), PartPose.offset(-3, 14, 0));
        var armL = r.addOrReplaceChild("arm_l", box(0, 35, 0, -2, -3, 6, 16, 6, 0.3f), PartPose.offset(7.5f, 1, -2));
        armL.addOrReplaceChild("fist", box(24, 35, -3.5f, 0, -3.5f, 7, 6, 7, 0.4f), PartPose.offset(3, 14, 0));
        r.addOrReplaceChild("leg_r", box(52, 35, -2.5f, 0, -2.5f, 5, 12, 5), PartPose.offset(-3.5f, 12, 1));
        r.addOrReplaceChild("leg_l", box(52, 35, -2.5f, 0, -2.5f, 5, 12, 5), PartPose.offset(3.5f, 12, 1));
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    private Meshes() {}
}
