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

    static ModelPart nodo() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var core = r.addOrReplaceChild("core", box(0, 0, -8, -14, -8, 16, 14, 16), PartPose.offset(0, 24, 0));
        core.addOrReplaceChild("heart", box(64, 0, -4, -4, -4, 8, 8, 8), PartPose.offset(0, -16, 0));
        for (int i = 0; i < 6; i++) {
            float a = i * (float) Math.PI / 3;
            var t = core.addOrReplaceChild("tendril" + i, box(0, 30, -1.5f, -12, -1.5f, 3, 12, 3),
                PartPose.offsetAndRotation((float) Math.cos(a) * 6, -12, (float) Math.sin(a) * 6, (float) Math.sin(a) * 0.5f, 0, -(float) Math.cos(a) * 0.5f));
            t.addOrReplaceChild("tip", box(12, 30, -1, -8, -1, 2, 8, 2), PartPose.offsetAndRotation(0, -12, 0, 0.3f, 0, 0));
        }
        for (int i = 0; i < 4; i++) {
            float a = i * (float) Math.PI / 2 + 0.4f;
            core.addOrReplaceChild("pod" + i, box(32, 30, -2.5f, -2.5f, -2.5f, 5, 5, 5), PartPose.offset((float) Math.cos(a) * 8.5f, -6, (float) Math.sin(a) * 8.5f));
        }
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    static ModelPart alado() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var body = r.addOrReplaceChild("body", box(0, 0, -3, -2, -6, 6, 4, 12), PartPose.offset(0, 18, 0));
        body.addOrReplaceChild("head", box(0, 16, -2.5f, -2, -4, 5, 4, 4).texOffs(18, 16).addBox(-2, 0, -5.5f, 4, 1, 2), PartPose.offset(0, 0, -6));
        var tail = body.addOrReplaceChild("tail", box(36, 0, -1.5f, -1, 0, 3, 2, 8), PartPose.offset(0, 0, 6));
        tail.addOrReplaceChild("stinger", box(36, 10, -0.5f, -0.5f, 0, 1, 1, 5), PartPose.offsetAndRotation(0, 0, 8, 0.4f, 0, 0));
        var wl = body.addOrReplaceChild("wing_l", box(0, 30, -14, 0, -4, 14, 1, 10), PartPose.offset(-3, -1, -2));
        wl.addOrReplaceChild("tip", box(0, 42, -12, 0, -3, 12, 1, 7), PartPose.offset(-14, 0, 0));
        var wr = body.addOrReplaceChild("wing_r", box(0, 30, 0, 0, -4, 14, 1, 10), PartPose.offset(3, -1, -2));
        wr.addOrReplaceChild("tip", box(0, 42, 0, 0, -3, 12, 1, 7), PartPose.offset(14, 0, 0));
        body.addOrReplaceChild("claws", box(48, 16, -2, 2, -2, 4, 3, 1), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    static ModelPart emboscador() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var body = r.addOrReplaceChild("body", box(0, 0, -7, -5, -6, 14, 5, 12), PartPose.offset(0, 21, 0));
        var jawU = body.addOrReplaceChild("jaw_top", box(0, 18, -6, -2, -8, 12, 2, 8), PartPose.offset(0, -3, -6));
        jawU.addOrReplaceChild("teeth", box(40, 18, -5.5f, 0, -7.5f, 11, 1, 1), PartPose.ZERO);
        var jawL = body.addOrReplaceChild("jaw_bottom", box(0, 28, -6, 0, -8, 12, 2, 8), PartPose.offset(0, -1, -6));
        jawL.addOrReplaceChild("teeth", box(40, 18, -5.5f, -1, -7.5f, 11, 1, 1), PartPose.ZERO);
        body.addOrReplaceChild("eyes", box(40, 22, -4, -1, -0.5f, 8, 1, 1), PartPose.offset(0, -5, -5));
        for (int i = 0; i < 4; i++) {
            float z = -4 + i * 3;
            r.addOrReplaceChild("leg_l" + i, box(40, 26, -5, -0.5f, -0.5f, 5, 1, 1), PartPose.offsetAndRotation(-7, 19, z, 0, 0, -0.5f));
            r.addOrReplaceChild("leg_r" + i, box(40, 26, 0, -0.5f, -0.5f, 5, 1, 1), PartPose.offsetAndRotation(7, 19, z, 0, 0, 0.5f));
        }
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    static ModelPart fusionado() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var body = r.addOrReplaceChild("body", box(0, 0, -9, -18, -6, 18, 18, 12), PartPose.offset(0, 14, 0));
        body.addOrReplaceChild("lump1", box(60, 0, -4, -4, -4, 8, 8, 8), PartPose.offsetAndRotation(-8, -16, 2, 0.3f, 0.2f, 0));
        body.addOrReplaceChild("lump2", box(60, 0, -4, -4, -4, 8, 8, 8), PartPose.offsetAndRotation(7, -12, 4, -0.2f, 0.5f, 0.3f));
        body.addOrReplaceChild("head1", box(0, 30, -4, -7, -4, 8, 7, 8), PartPose.offsetAndRotation(-4, -18, -2, 0, 0.3f, -0.3f));
        body.addOrReplaceChild("head2", box(32, 30, -3, -6, -3, 6, 6, 6), PartPose.offsetAndRotation(5, -17, -3, 0.2f, -0.4f, 0.4f));
        body.addOrReplaceChild("head3", box(32, 30, -3, -6, -3, 6, 6, 6), PartPose.offsetAndRotation(0, -4, -7, -1.2f, 0, 0));
        r.addOrReplaceChild("arm_r", box(88, 0, -6, -2, -3, 6, 20, 6), PartPose.offset(-9, -1, 0));
        r.addOrReplaceChild("arm_l", box(88, 0, 0, -2, -3, 6, 20, 6), PartPose.offset(9, -1, 0));
        r.addOrReplaceChild("arm_extra", box(88, 28, -2, -2, -2, 4, 14, 4), PartPose.offsetAndRotation(-7, 3, 5, 0.6f, 0, 0.4f));
        r.addOrReplaceChild("leg_r", box(0, 46, -3, 0, -3, 6, 10, 6), PartPose.offset(-4.5f, 14, 0));
        r.addOrReplaceChild("leg_l", box(0, 46, -3, 0, -3, 6, 10, 6), PartPose.offset(4.5f, 14, 0));
        r.addOrReplaceChild("leg_extra", box(24, 46, -2, 0, -2, 4, 10, 4), PartPose.offset(0, 14, 4));
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    static ModelPart reina() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var abdomen = r.addOrReplaceChild("abdomen", box(0, 0, -10, -10, 0, 20, 14, 26), PartPose.offset(0, 12, 2));
        abdomen.addOrReplaceChild("sac", box(92, 0, -7, -7, 0, 14, 12, 10), PartPose.offset(0, 0, 24));
        var thorax = r.addOrReplaceChild("thorax", box(0, 40, -8, -16, -6, 16, 18, 12), PartPose.offsetAndRotation(0, 10, 0, -0.25f, 0, 0));
        var head = thorax.addOrReplaceChild("head", box(56, 40, -6, -10, -8, 12, 10, 10), PartPose.offset(0, -16, -2));
        head.addOrReplaceChild("crown", box(100, 40, -7, -6, -2, 14, 6, 2).texOffs(100, 48).addBox(-5, -10, -1, 10, 4, 1), PartPose.offsetAndRotation(0, -9, 0, -0.3f, 0, 0));
        head.addOrReplaceChild("jaw", box(56, 60, -5, 0, -8, 10, 3, 8), PartPose.offset(0, 0, 0));
        head.addOrReplaceChild("mandible_l", box(100, 56, -1, 0, -6, 2, 2, 6), PartPose.offsetAndRotation(-5, 0, -8, 0, 0.4f, 0));
        head.addOrReplaceChild("mandible_r", box(100, 56, -1, 0, -6, 2, 2, 6), PartPose.offsetAndRotation(5, 0, -8, 0, -0.4f, 0));
        thorax.addOrReplaceChild("arm_l", box(0, 70, -3, -2, -3, 5, 22, 5).texOffs(24, 70).addBox(-4, 18, -8, 7, 3, 9), PartPose.offsetAndRotation(-10, -14, -2, -0.4f, 0, 0.2f));
        thorax.addOrReplaceChild("arm_r", box(0, 70, -2, -2, -3, 5, 22, 5).texOffs(24, 70).addBox(-3, 18, -8, 7, 3, 9), PartPose.offsetAndRotation(10, -14, -2, -0.4f, 0, -0.2f));
        for (int i = 0; i < 3; i++) {
            float z = -2 + i * 9;
            r.addOrReplaceChild("leg_l" + i, box(56, 80, -12, -1.5f, -1.5f, 12, 3, 3).texOffs(56, 88).addBox(-14, -1, -1, 3, 14, 2),
                PartPose.offsetAndRotation(-10, 13, z, 0, 0, -0.35f));
            r.addOrReplaceChild("leg_r" + i, box(56, 80, 0, -1.5f, -1.5f, 12, 3, 3).texOffs(56, 88).addBox(11, -1, -1, 3, 14, 2),
                PartPose.offsetAndRotation(10, 13, z, 0, 0, 0.35f));
        }
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    static ModelPart gusanoCabeza() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var head = r.addOrReplaceChild("head", box(0, 0, -16, -32, -16, 32, 32, 28), PartPose.offset(0, 24, 0));
        for (int i = 0; i < 4; i++) {
            float a = i * (float) Math.PI / 2;
            head.addOrReplaceChild("fang" + i, box(0, 60, -2, -2, -14, 4, 4, 14),
                PartPose.offsetAndRotation((float) Math.cos(a) * 12, -16 + (float) Math.sin(a) * 12, -16, 0, 0, a));
        }
        head.addOrReplaceChild("maw", box(40, 60, -10, -10, -1, 20, 20, 1), PartPose.offset(0, -16, -16));
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    static ModelPart gusanoSegmento() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        r.addOrReplaceChild("seg", box(0, 0, -14, -14, -14, 28, 28, 28), PartPose.ZERO);
        r.addOrReplaceChild("ring", box(0, 60, -15, -15, -3, 30, 30, 6), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    static ModelPart leviatan() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var body = r.addOrReplaceChild("body", box(0, 0, -10, -10, -12, 20, 18, 24), PartPose.offset(0, 14, 0));
        var head = body.addOrReplaceChild("head", box(0, 44, -8, -8, -16, 16, 14, 16), PartPose.offset(0, 0, -12));
        head.addOrReplaceChild("jaw", box(64, 44, -7, 0, -15, 14, 4, 15), PartPose.offset(0, 4, 0));
        head.addOrReplaceChild("eyes", box(64, 64, -8.5f, -6, -14, 17, 2, 2), PartPose.ZERO);
        var tail1 = body.addOrReplaceChild("tail1", box(88, 0, -7, -7, 0, 14, 13, 18), PartPose.offset(0, 0, 12));
        var tail2 = tail1.addOrReplaceChild("tail2", box(0, 76, -4, -4, 0, 8, 8, 16), PartPose.offset(0, 0, 18));
        tail2.addOrReplaceChild("fluke", box(48, 76, -12, -1, 0, 24, 2, 10), PartPose.offset(0, 0, 16));
        body.addOrReplaceChild("fin_l", box(0, 100, -16, -1, -6, 16, 2, 12), PartPose.offsetAndRotation(-10, 2, -2, 0, 0, 0.3f));
        body.addOrReplaceChild("fin_r", box(0, 100, 0, -1, -6, 16, 2, 12), PartPose.offsetAndRotation(10, 2, -2, 0, 0, -0.3f));
        body.addOrReplaceChild("dorsal", box(48, 100, -1, -10, -8, 2, 10, 16), PartPose.offset(0, -10, 0));
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    static ModelPart corazon() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var heart = r.addOrReplaceChild("heart", box(0, 0, -16, -36, -14, 32, 36, 28), PartPose.offset(0, 18, 0));
        heart.addOrReplaceChild("lobe_l", box(0, 64, -10, -12, -10, 20, 14, 20), PartPose.offset(-9, -36, 0));
        heart.addOrReplaceChild("lobe_r", box(0, 64, -10, -12, -10, 20, 14, 20), PartPose.offset(9, -36, 0));
        for (int i = 0; i < 3; i++)
            heart.addOrReplaceChild("artery" + i, box(80, 64, -3, -16, -3, 6, 16, 6), PartPose.offsetAndRotation(-8 + i * 8, -46, -2 + i * 2, (i - 1) * 0.3f, 0, (1 - i) * 0.25f));
        for (int i = 0; i < 8; i++) {
            float a = i * (float) Math.PI / 4;
            var t = r.addOrReplaceChild("tentacle" + i, box(104, 64, -2, -2, 0, 4, 4, 18), PartPose.offsetAndRotation((float) Math.cos(a) * 14, 22, (float) Math.sin(a) * 12, 0, -a + (float) Math.PI / 2, 0));
            t.addOrReplaceChild("tip", box(104, 90, -1.5f, -1.5f, 0, 3, 3, 14), PartPose.offset(0, 0, 18));
        }
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    static ModelPart capullo() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        var core = r.addOrReplaceChild("core", box(0, 0, -9, -18, -9, 18, 18, 18), PartPose.offset(0, 24, 0));
        core.addOrReplaceChild("shell", box(0, 36, -10, -19, -10, 20, 20, 20, 0.2f), PartPose.ZERO);
        for (int i = 0; i < 6; i++) {
            float a = i * (float) Math.PI / 3;
            core.addOrReplaceChild("vein" + i, box(80, 0, -1, -16, -1, 2, 16, 2), PartPose.offsetAndRotation((float) Math.cos(a) * 9, -1, (float) Math.sin(a) * 9,
                (float) Math.sin(a) * 0.35f, 0, -(float) Math.cos(a) * 0.35f));
            core.addOrReplaceChild("limb" + i, box(88, 0, -1.5f, -1.5f, 0, 3, 3, 8), PartPose.offsetAndRotation((float) Math.cos(a) * 9, -6 - (i % 3) * 3, (float) Math.sin(a) * 9,
                0.4f, -a + (float) Math.PI / 2, 0));
        }
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    private Meshes() {}
}
