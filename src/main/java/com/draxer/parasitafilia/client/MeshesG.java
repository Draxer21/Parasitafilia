package com.draxer.parasitafilia.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/modelos.py: no editar a mano. Geometría de los modelos grotescos (0.8.0). */
final class MeshesG {
    static ModelPart rastrero() {
        var mesh = new MeshDefinition();
        java.util.Map<String, PartDefinition> p = new java.util.HashMap<>();
        p.put("", mesh.getRoot());
        p.put("head", p.get("").addOrReplaceChild("head", CubeListBuilder.create().texOffs(102, 0).addBox(-2.5f, -2f, -4f, 5f, 3f, 4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 20.5f, -7f, 0f, 0f, 0f)));
        p.put("eyes", p.get("head").addOrReplaceChild("eyes", CubeListBuilder.create().texOffs(32, 15).addBox(-2f, -2.6f, -4.4f, 4f, 1f, 1f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f)));
        p.put("mandible_l", p.get("head").addOrReplaceChild("mandible_l", CubeListBuilder.create().texOffs(28, 8).addBox(-0.6f, -0.5f, -3.5f, 1.2f, 1f, 3.5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-1.8f, 0.4f, -3.6f, 0f, 0f, 0f)));
        p.put("mandible_r", p.get("head").addOrReplaceChild("mandible_r", CubeListBuilder.create().texOffs(40, 8).addBox(-0.6f, -0.5f, -3.5f, 1.2f, 1f, 3.5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1.8f, 0.4f, -3.6f, 0f, 0f, 0f)));
        p.put("antenna_l", p.get("head").addOrReplaceChild("antenna_l", CubeListBuilder.create().texOffs(0, 8).addBox(-0.25f, -0.25f, -6f, 0.5f, 0.5f, 6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-1.5f, -2f, -3.5f, -0.6f, -0.4f, 0f)));
        p.put("antenna_r", p.get("head").addOrReplaceChild("antenna_r", CubeListBuilder.create().texOffs(14, 8).addBox(-0.25f, -0.25f, -6f, 0.5f, 0.5f, 6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1.5f, -2f, -3.5f, -0.6f, 0.4f, 0f)));
        p.put("seg0", p.get("").addOrReplaceChild("seg0", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -2.2f, 0f, 5f, 3.2f, 3.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 20.5f, -3.5f, 0f, 0f, 0f)));
        p.put("spine0", p.get("seg0").addOrReplaceChild("spine0", CubeListBuilder.create().texOffs(8, 15).addBox(-0.4f, -2.2f, -0.4f, 0.8f, 2.2f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -2.2f, 1.6f, -0.45f, 0f, 0f)));
        p.put("leg_l0", p.get("seg0").addOrReplaceChild("leg_l0", CubeListBuilder.create().texOffs(42, 15).addBox(-4f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-2.3f, 0.6f, 1.7f, 0f, 0f, -0.45f)));
        p.put("foot_l0", p.get("leg_l0").addOrReplaceChild("foot_l0", CubeListBuilder.create().texOffs(72, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4f, 0f, 0f, 0f, 0f, 0.9f)));
        p.put("leg_r0", p.get("seg0").addOrReplaceChild("leg_r0", CubeListBuilder.create().texOffs(52, 15).addBox(0f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(2.3f, 0.6f, 1.7f, 0f, 0f, 0.45f)));
        p.put("foot_r0", p.get("leg_r0").addOrReplaceChild("foot_r0", CubeListBuilder.create().texOffs(76, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4f, 0f, 0f, 0f, 0f, -0.9f)));
        p.put("seg1", p.get("seg0").addOrReplaceChild("seg1", CubeListBuilder.create().texOffs(18, 0).addBox(-2.5f, -2.2f, 0f, 5f, 3.2f, 3.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0.1f, 3.2f, 0f, 0f, 0f)));
        p.put("spine1", p.get("seg1").addOrReplaceChild("spine1", CubeListBuilder.create().texOffs(12, 15).addBox(-0.4f, -2.2f, -0.4f, 0.8f, 2.2f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -2.2f, 1.6f, -0.45f, 0f, 0f)));
        p.put("leg_l1", p.get("seg1").addOrReplaceChild("leg_l1", CubeListBuilder.create().texOffs(62, 15).addBox(-4f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-2.3f, 0.6f, 1.7f, 0f, 0f, -0.45f)));
        p.put("foot_l1", p.get("leg_l1").addOrReplaceChild("foot_l1", CubeListBuilder.create().texOffs(80, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4f, 0f, 0f, 0f, 0f, 0.9f)));
        p.put("leg_r1", p.get("seg1").addOrReplaceChild("leg_r1", CubeListBuilder.create().texOffs(72, 15).addBox(0f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(2.3f, 0.6f, 1.7f, 0f, 0f, 0.45f)));
        p.put("foot_r1", p.get("leg_r1").addOrReplaceChild("foot_r1", CubeListBuilder.create().texOffs(84, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4f, 0f, 0f, 0f, 0f, -0.9f)));
        p.put("pustule1", p.get("seg1").addOrReplaceChild("pustule1", CubeListBuilder.create().texOffs(120, 8).addBox(-1f, -1f, -1f, 2f, 1.6f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1.2f, -2.4f, 1.2f, 0f, 0f, 0f)));
        p.put("seg2", p.get("seg1").addOrReplaceChild("seg2", CubeListBuilder.create().texOffs(36, 0).addBox(-2.3f, -2.2f, 0f, 4.6f, 3.2f, 3.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0.1f, 3.2f, 0f, 0f, 0f)));
        p.put("spine2", p.get("seg2").addOrReplaceChild("spine2", CubeListBuilder.create().texOffs(16, 15).addBox(-0.4f, -2.2f, -0.4f, 0.8f, 2.2f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -2.2f, 1.6f, -0.45f, 0f, 0f)));
        p.put("leg_l2", p.get("seg2").addOrReplaceChild("leg_l2", CubeListBuilder.create().texOffs(82, 15).addBox(-4f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-2.1f, 0.6f, 1.7f, 0f, 0f, -0.45f)));
        p.put("foot_l2", p.get("leg_l2").addOrReplaceChild("foot_l2", CubeListBuilder.create().texOffs(88, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4f, 0f, 0f, 0f, 0f, 0.9f)));
        p.put("leg_r2", p.get("seg2").addOrReplaceChild("leg_r2", CubeListBuilder.create().texOffs(92, 15).addBox(0f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(2.1f, 0.6f, 1.7f, 0f, 0f, 0.45f)));
        p.put("foot_r2", p.get("leg_r2").addOrReplaceChild("foot_r2", CubeListBuilder.create().texOffs(92, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4f, 0f, 0f, 0f, 0f, -0.9f)));
        p.put("seg3", p.get("seg2").addOrReplaceChild("seg3", CubeListBuilder.create().texOffs(54, 0).addBox(-2.1f, -2.2f, 0f, 4.2f, 3.2f, 3.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0.1f, 3.2f, 0f, 0f, 0f)));
        p.put("spine3", p.get("seg3").addOrReplaceChild("spine3", CubeListBuilder.create().texOffs(20, 15).addBox(-0.4f, -2.2f, -0.4f, 0.8f, 2.2f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -2.2f, 1.6f, -0.45f, 0f, 0f)));
        p.put("leg_l3", p.get("seg3").addOrReplaceChild("leg_l3", CubeListBuilder.create().texOffs(102, 15).addBox(-4f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-1.9f, 0.6f, 1.7f, 0f, 0f, -0.45f)));
        p.put("foot_l3", p.get("leg_l3").addOrReplaceChild("foot_l3", CubeListBuilder.create().texOffs(96, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4f, 0f, 0f, 0f, 0f, 0.9f)));
        p.put("leg_r3", p.get("seg3").addOrReplaceChild("leg_r3", CubeListBuilder.create().texOffs(112, 15).addBox(0f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1.9f, 0.6f, 1.7f, 0f, 0f, 0.45f)));
        p.put("foot_r3", p.get("leg_r3").addOrReplaceChild("foot_r3", CubeListBuilder.create().texOffs(100, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4f, 0f, 0f, 0f, 0f, -0.9f)));
        p.put("pustule3", p.get("seg3").addOrReplaceChild("pustule3", CubeListBuilder.create().texOffs(0, 15).addBox(-1f, -1f, -1f, 2f, 1.6f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-1f, -2.4f, 1.2f, 0f, 0f, 0f)));
        p.put("seg4", p.get("seg3").addOrReplaceChild("seg4", CubeListBuilder.create().texOffs(72, 0).addBox(-1.8f, -2.2f, 0f, 3.6f, 3.2f, 3.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0.1f, 3.2f, 0f, 0f, 0f)));
        p.put("spine4", p.get("seg4").addOrReplaceChild("spine4", CubeListBuilder.create().texOffs(24, 15).addBox(-0.4f, -2.2f, -0.4f, 0.8f, 2.2f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -2.2f, 1.6f, -0.45f, 0f, 0f)));
        p.put("leg_l4", p.get("seg4").addOrReplaceChild("leg_l4", CubeListBuilder.create().texOffs(0, 19).addBox(-4f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-1.6f, 0.6f, 1.7f, 0f, 0f, -0.45f)));
        p.put("foot_l4", p.get("leg_l4").addOrReplaceChild("foot_l4", CubeListBuilder.create().texOffs(104, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4f, 0f, 0f, 0f, 0f, 0.9f)));
        p.put("leg_r4", p.get("seg4").addOrReplaceChild("leg_r4", CubeListBuilder.create().texOffs(10, 19).addBox(0f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1.6f, 0.6f, 1.7f, 0f, 0f, 0.45f)));
        p.put("foot_r4", p.get("leg_r4").addOrReplaceChild("foot_r4", CubeListBuilder.create().texOffs(108, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4f, 0f, 0f, 0f, 0f, -0.9f)));
        p.put("seg5", p.get("seg4").addOrReplaceChild("seg5", CubeListBuilder.create().texOffs(88, 0).addBox(-1.5f, -2.2f, 0f, 3f, 3.2f, 3.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0.1f, 3.2f, 0f, 0f, 0f)));
        p.put("spine5", p.get("seg5").addOrReplaceChild("spine5", CubeListBuilder.create().texOffs(28, 15).addBox(-0.4f, -2.2f, -0.4f, 0.8f, 2.2f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -2.2f, 1.6f, -0.45f, 0f, 0f)));
        p.put("leg_l5", p.get("seg5").addOrReplaceChild("leg_l5", CubeListBuilder.create().texOffs(20, 19).addBox(-4f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-1.3f, 0.6f, 1.7f, 0f, 0f, -0.45f)));
        p.put("foot_l5", p.get("leg_l5").addOrReplaceChild("foot_l5", CubeListBuilder.create().texOffs(112, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4f, 0f, 0f, 0f, 0f, 0.9f)));
        p.put("leg_r5", p.get("seg5").addOrReplaceChild("leg_r5", CubeListBuilder.create().texOffs(30, 19).addBox(0f, -0.4f, -0.4f, 4f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1.3f, 0.6f, 1.7f, 0f, 0f, 0.45f)));
        p.put("foot_r5", p.get("leg_r5").addOrReplaceChild("foot_r5", CubeListBuilder.create().texOffs(116, 8).addBox(-0.35f, 0f, -0.35f, 0.7f, 3.4f, 0.7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4f, 0f, 0f, 0f, 0f, -0.9f)));
        p.put("pincer_l", p.get("seg5").addOrReplaceChild("pincer_l", CubeListBuilder.create().texOffs(52, 8).addBox(-0.4f, -0.4f, 0f, 0.8f, 0.8f, 3.5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-1f, -0.6f, 3.2f, 0f, -0.4f, 0f)));
        p.put("pincer_r", p.get("seg5").addOrReplaceChild("pincer_r", CubeListBuilder.create().texOffs(62, 8).addBox(-0.4f, -0.4f, 0f, 0.8f, 0.8f, 3.5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1f, -0.6f, 3.2f, 0f, 0.4f, 0f)));
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    static ModelPart bruto() {
        var mesh = new MeshDefinition();
        java.util.Map<String, PartDefinition> p = new java.util.HashMap<>();
        p.put("", mesh.getRoot());
        p.put("body", p.get("").addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-7f, -14f, -5f, 14f, 14f, 10f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 10f, 0f, 0.3f, 0f, 0f)));
        p.put("cavity", p.get("body").addOrReplaceChild("cavity", CubeListBuilder.create().texOffs(100, 24).addBox(-4.5f, -11.5f, -5.4f, 9f, 7.5f, 0.6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f)));
        p.put("sternum", p.get("body").addOrReplaceChild("sternum", CubeListBuilder.create().texOffs(44, 42).addBox(-0.5f, -11.5f, -6.2f, 1f, 7.5f, 1f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f)));
        p.put("rib0", p.get("body").addOrReplaceChild("rib0", CubeListBuilder.create().texOffs(0, 51).addBox(-5f, -0.4f, -0.4f, 10f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -10.8f, -5.9f, 0f, 0f, 0f)));
        p.put("rib1", p.get("body").addOrReplaceChild("rib1", CubeListBuilder.create().texOffs(22, 51).addBox(-5f, -0.4f, -0.4f, 10f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -8.9f, -5.9f, 0f, 0f, 0f)));
        p.put("rib2", p.get("body").addOrReplaceChild("rib2", CubeListBuilder.create().texOffs(44, 51).addBox(-5f, -0.4f, -0.4f, 10f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -7f, -5.9f, 0f, 0f, 0f)));
        p.put("rib3", p.get("body").addOrReplaceChild("rib3", CubeListBuilder.create().texOffs(66, 51).addBox(-5f, -0.4f, -0.4f, 10f, 0.8f, 0.8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -5.1f, -5.9f, 0f, 0f, 0f)));
        p.put("head", p.get("body").addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 42).addBox(-3f, -3f, -3f, 6f, 4.5f, 3.5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -2.5f, -5.4f, 0f, 0f, 0f)));
        p.put("jaw", p.get("head").addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(100, 42).addBox(-2.6f, 0f, -2.6f, 5.2f, 2f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 1.5f, -0.6f, 0f, 0f, 0f)));
        p.put("stump", p.get("body").addOrReplaceChild("stump", CubeListBuilder.create().texOffs(64, 42).addBox(-2f, -2.5f, -2f, 4f, 2.5f, 4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -14f, -1f, 0f, 0f, 0f)));
        p.put("hump", p.get("body").addOrReplaceChild("hump", CubeListBuilder.create().texOffs(48, 24).addBox(-6f, -5f, -2f, 12f, 6f, 8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -15f, 2f, -0.3f, 0f, 0f)));
        p.put("spike0", p.get("hump").addOrReplaceChild("spike0", CubeListBuilder.create().texOffs(118, 42).addBox(-0.5f, -4f, -0.5f, 1f, 4f, 1f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-3f, -4.5f, 1f, -0.5f, 0f, -0.375f)));
        p.put("spike1", p.get("hump").addOrReplaceChild("spike1", CubeListBuilder.create().texOffs(92, 42).addBox(-0.5f, -5f, -0.5f, 1f, 5f, 1f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-1f, -4.5f, 3f, -0.3f, 0f, -0.125f)));
        p.put("spike2", p.get("hump").addOrReplaceChild("spike2", CubeListBuilder.create().texOffs(122, 42).addBox(-0.5f, -4f, -0.5f, 1f, 4f, 1f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1f, -4.5f, 1f, -0.5f, 0f, 0.125f)));
        p.put("spike3", p.get("hump").addOrReplaceChild("spike3", CubeListBuilder.create().texOffs(96, 42).addBox(-0.5f, -5f, -0.5f, 1f, 5f, 1f, new CubeDeformation(0f)), PartPose.offsetAndRotation(3f, -4.5f, 3f, -0.3f, 0f, 0.375f)));
        p.put("arm_r", p.get("").addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(48, 0).addBox(-8f, -2f, -4f, 8f, 13f, 8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-8.5f, 0f, -1f, 0f, 0f, 0f)));
        p.put("forearm", p.get("arm_r").addOrReplaceChild("forearm", CubeListBuilder.create().texOffs(80, 0).addBox(-4.5f, 0f, -4.5f, 9f, 9f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4f, 11f, 0f, 0f, 0f, 0f)));
        p.put("claw0", p.get("forearm").addOrReplaceChild("claw0", CubeListBuilder.create().texOffs(20, 42).addBox(-0.8f, 0f, -0.8f, 1.6f, 7f, 1.6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-3f, 8.5f, -2.5f, -0.35f, 0f, -0.15f)));
        p.put("claw1", p.get("forearm").addOrReplaceChild("claw1", CubeListBuilder.create().texOffs(28, 42).addBox(-0.8f, 0f, -0.8f, 1.6f, 7f, 1.6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 8.5f, -2.5f, -0.35f, 0f, 0f)));
        p.put("claw2", p.get("forearm").addOrReplaceChild("claw2", CubeListBuilder.create().texOffs(36, 42).addBox(-0.8f, 0f, -0.8f, 1.6f, 7f, 1.6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(3f, 8.5f, -2.5f, -0.35f, 0f, 0.15f)));
        p.put("arm_l", p.get("").addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(88, 24).addBox(0f, -1f, -1.5f, 3f, 11f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(7.5f, 1f, -1f, 0f, 0f, 0f)));
        p.put("hand_l", p.get("arm_l").addOrReplaceChild("hand_l", CubeListBuilder.create().texOffs(80, 42).addBox(-1.2f, 0f, -1.2f, 2.4f, 3f, 2.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1.5f, 10.5f, 0f, 0f, 0f, 0f)));
        p.put("leg_r", p.get("").addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(0, 24).addBox(-3f, 0f, -3f, 6f, 12f, 6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-3.5f, 12f, 1f, 0f, 0f, 0f)));
        p.put("leg_l", p.get("").addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(24, 24).addBox(-3f, 0f, -3f, 6f, 12f, 6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(3.5f, 12f, 1f, 0f, 0f, 0f)));
        p.put("tumor_leg", p.get("leg_l").addOrReplaceChild("tumor_leg", CubeListBuilder.create().texOffs(48, 42).addBox(-2f, -2f, -2f, 4f, 4f, 4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(2.5f, 4f, -1f, 0f, 0f, 0f)));
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    static ModelPart escupidor() {
        var mesh = new MeshDefinition();
        java.util.Map<String, PartDefinition> p = new java.util.HashMap<>();
        p.put("", mesh.getRoot());
        p.put("sac", p.get("").addOrReplaceChild("sac", CubeListBuilder.create().texOffs(0, 0).addBox(-6f, -10f, -6f, 12f, 10f, 12f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 14f, 2f, 0f, 0f, 0f)));
        p.put("pustule1", p.get("sac").addOrReplaceChild("pustule1", CubeListBuilder.create().texOffs(90, 22).addBox(-1.5f, -1.5f, -1.5f, 3f, 3f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-5f, -8f, 3f, 0f, 0f, 0f)));
        p.put("pustule2", p.get("sac").addOrReplaceChild("pustule2", CubeListBuilder.create().texOffs(102, 22).addBox(-1.5f, -1.5f, -1.5f, 3f, 3f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4.5f, -6f, 5f, 0f, 0f, 0f)));
        p.put("pustule3", p.get("sac").addOrReplaceChild("pustule3", CubeListBuilder.create().texOffs(0, 22).addBox(-2f, -2f, -2f, 4f, 4f, 4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1f, -10f, 0f, 0f, 0f, 0f)));
        p.put("neck", p.get("").addOrReplaceChild("neck", CubeListBuilder.create().texOffs(48, 0).addBox(-2f, -9f, -2f, 4f, 9f, 4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 8f, -3f, 0.35f, 0f, 0f)));
        p.put("head", p.get("neck").addOrReplaceChild("head", CubeListBuilder.create().texOffs(64, 0).addBox(-3f, -4f, -5f, 6f, 5f, 6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -9f, 0f, 0f, 0f, 0f)));
        p.put("lip_top", p.get("head").addOrReplaceChild("lip_top", CubeListBuilder.create().texOffs(0, 30).addBox(-2.5f, -1f, -3f, 5f, 1f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -0.5f, -5f, 0f, 0f, 0f)));
        p.put("lip_bottom", p.get("head").addOrReplaceChild("lip_bottom", CubeListBuilder.create().texOffs(16, 30).addBox(-2.5f, 0f, -3f, 5f, 1f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0.5f, -5f, 0f, 0f, 0f)));
        p.put("cheek_l", p.get("head").addOrReplaceChild("cheek_l", CubeListBuilder.create().texOffs(70, 22).addBox(-0.6f, -1.5f, -3.2f, 1f, 3f, 3.5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-3f, -1.5f, -4.5f, 0f, 0f, 0f)));
        p.put("cheek_r", p.get("head").addOrReplaceChild("cheek_r", CubeListBuilder.create().texOffs(80, 22).addBox(-0.4f, -1.5f, -3.2f, 1f, 3f, 3.5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(3f, -1.5f, -4.5f, 0f, 0f, 0f)));
        p.put("frill", p.get("head").addOrReplaceChild("frill", CubeListBuilder.create().texOffs(48, 22).addBox(-5f, -3f, 0f, 10f, 6f, 1f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -2f, 0.5f, -0.3f, 0f, 0f)));
        p.put("leg0", p.get("").addOrReplaceChild("leg0", CubeListBuilder.create().texOffs(16, 22).addBox(-1f, 0f, -1f, 2f, 6f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4f, 12f, -2f, 0f, 0f, 0.6f)));
        p.put("lower0", p.get("leg0").addOrReplaceChild("lower0", CubeListBuilder.create().texOffs(88, 0).addBox(-1f, 0f, -1f, 2f, 8f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 6f, 0f, 0f, 0f, -0.75f)));
        p.put("leg1", p.get("").addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(24, 22).addBox(-1f, 0f, -1f, 2f, 6f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4f, 12f, -2f, 0f, 0f, -0.6f)));
        p.put("lower1", p.get("leg1").addOrReplaceChild("lower1", CubeListBuilder.create().texOffs(96, 0).addBox(-1f, 0f, -1f, 2f, 8f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 6f, 0f, 0f, 0f, 0.75f)));
        p.put("leg2", p.get("").addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(32, 22).addBox(-1f, 0f, -1f, 2f, 6f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4f, 12f, 6f, 0f, 0f, 0.6f)));
        p.put("lower2", p.get("leg2").addOrReplaceChild("lower2", CubeListBuilder.create().texOffs(104, 0).addBox(-1f, 0f, -1f, 2f, 8f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 6f, 0f, 0f, 0f, -0.75f)));
        p.put("leg3", p.get("").addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(40, 22).addBox(-1f, 0f, -1f, 2f, 6f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4f, 12f, 6f, 0f, 0f, -0.6f)));
        p.put("lower3", p.get("leg3").addOrReplaceChild("lower3", CubeListBuilder.create().texOffs(112, 0).addBox(-1f, 0f, -1f, 2f, 8f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 6f, 0f, 0f, 0f, 0.75f)));
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    static ModelPart alado() {
        var mesh = new MeshDefinition();
        java.util.Map<String, PartDefinition> p = new java.util.HashMap<>();
        p.put("", mesh.getRoot());
        p.put("body", p.get("").addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3f, -2f, -6f, 6f, 4f, 12f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 16f, 0f, 0f, 0f, 0f)));
        p.put("head", p.get("body").addOrReplaceChild("head", CubeListBuilder.create().texOffs(22, 16).addBox(-2.5f, -2f, -5f, 5f, 4f, 5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, -6f, 0f, 0f, 0f)));
        p.put("jaw", p.get("head").addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(34, 26).addBox(-2f, 0f, -4.5f, 4f, 1.5f, 4.5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 1.5f, -0.5f, 0f, 0f, 0f)));
        p.put("tail", p.get("body").addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 16).addBox(-1.5f, -1f, 0f, 3f, 2f, 8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 6f, 0f, 0f, 0f)));
        p.put("stinger", p.get("tail").addOrReplaceChild("stinger", CubeListBuilder.create().texOffs(52, 26).addBox(-0.5f, -0.5f, 0f, 1f, 1f, 5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 8f, 0.4f, 0f, 0f)));
        p.put("wing_l", p.get("body").addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(0, 34).addBox(-12f, -0.5f, -0.5f, 12f, 1f, 1f, new CubeDeformation(0f)).texOffs(36, 0).addBox(-12f, 0f, 0f, 12f, 0.3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-3f, -1f, -2f, 0f, 0f, 0f)));
        p.put("tip_l", p.get("wing_l").addOrReplaceChild("tip_l", CubeListBuilder.create().texOffs(52, 34).addBox(-10f, -0.5f, -0.5f, 10f, 1f, 1f, new CubeDeformation(0f)).texOffs(78, 16).addBox(-10f, 0f, 0f, 10f, 0.3f, 7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-12f, 0f, 0f, 0f, 0f, 0f)));
        p.put("finger_l", p.get("wing_l").addOrReplaceChild("finger_l", CubeListBuilder.create().texOffs(42, 16).addBox(-0.3f, -0.3f, 0f, 0.6f, 0.6f, 8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-6f, 0f, 0f, 0f, -0.5f, 0f)));
        p.put("wing_r", p.get("body").addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(26, 34).addBox(0f, -0.5f, -0.5f, 12f, 1f, 1f, new CubeDeformation(0f)).texOffs(78, 0).addBox(0f, 0f, 0f, 12f, 0.3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(3f, -1f, -2f, 0f, 0f, 0f)));
        p.put("tip_r", p.get("wing_r").addOrReplaceChild("tip_r", CubeListBuilder.create().texOffs(74, 34).addBox(0f, -0.5f, -0.5f, 10f, 1f, 1f, new CubeDeformation(0f)).texOffs(0, 26).addBox(0f, 0f, 0f, 10f, 0.3f, 7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(12f, 0f, 0f, 0f, 0f, 0f)));
        p.put("finger_r", p.get("wing_r").addOrReplaceChild("finger_r", CubeListBuilder.create().texOffs(60, 16).addBox(-0.3f, -0.3f, 0f, 0.6f, 0.6f, 8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(6f, 0f, 0f, 0f, 0.5f, 0f)));
        p.put("gut0_0", p.get("body").addOrReplaceChild("gut0_0", CubeListBuilder.create().texOffs(64, 26).addBox(-0.6f, 0f, -0.6f, 1.2f, 3.5f, 1.2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-1.2f, 2f, 0f, 0f, 0f, 0f)));
        p.put("gut0_1", p.get("gut0_0").addOrReplaceChild("gut0_1", CubeListBuilder.create().texOffs(72, 26).addBox(-0.6f, 0f, -0.6f, 1.2f, 3.5f, 1.2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 3.5f, 0f, 0f, 0f, 0f)));
        p.put("gut0_2", p.get("gut0_1").addOrReplaceChild("gut0_2", CubeListBuilder.create().texOffs(80, 26).addBox(-0.6f, 0f, -0.6f, 1.2f, 3.5f, 1.2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 3.5f, 0f, 0f, 0f, 0f)));
        p.put("gut1_0", p.get("body").addOrReplaceChild("gut1_0", CubeListBuilder.create().texOffs(88, 26).addBox(-0.6f, 0f, -0.6f, 1.2f, 3.5f, 1.2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1.4f, 2f, 2.5f, 0f, 0f, 0f)));
        p.put("gut1_1", p.get("gut1_0").addOrReplaceChild("gut1_1", CubeListBuilder.create().texOffs(96, 26).addBox(-0.6f, 0f, -0.6f, 1.2f, 3.5f, 1.2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 3.5f, 0f, 0f, 0f, 0f)));
        p.put("gut1_2", p.get("gut1_1").addOrReplaceChild("gut1_2", CubeListBuilder.create().texOffs(104, 26).addBox(-0.6f, 0f, -0.6f, 1.2f, 3.5f, 1.2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 3.5f, 0f, 0f, 0f, 0f)));
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    static ModelPart reina() {
        var mesh = new MeshDefinition();
        java.util.Map<String, PartDefinition> p = new java.util.HashMap<>();
        p.put("", mesh.getRoot());
        p.put("abdomen", p.get("").addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -10f, 0f, 20f, 14f, 26f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 12f, 2f, 0f, 0f, 0f)));
        p.put("sac", p.get("abdomen").addOrReplaceChild("sac", CubeListBuilder.create().texOffs(188, 0).addBox(-7f, -7f, 0f, 14f, 12f, 10f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 24f, 0f, 0f, 0f)));
        p.put("egg0", p.get("abdomen").addOrReplaceChild("egg0", CubeListBuilder.create().texOffs(60, 68).addBox(-1.5f, -1.5f, -1.5f, 3f, 2.5f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-6f, -10.2f, 4f, 0f, 0f, 0f)));
        p.put("egg1", p.get("abdomen").addOrReplaceChild("egg1", CubeListBuilder.create().texOffs(72, 68).addBox(-1.5f, -1.5f, -1.5f, 3f, 2.5f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(3f, -10.4f, 7f, 0f, 0f, 0f)));
        p.put("egg2", p.get("abdomen").addOrReplaceChild("egg2", CubeListBuilder.create().texOffs(84, 68).addBox(-1.5f, -1.5f, -1.5f, 3f, 2.5f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-2f, -10.3f, 12f, 0f, 0f, 0f)));
        p.put("egg3", p.get("abdomen").addOrReplaceChild("egg3", CubeListBuilder.create().texOffs(96, 68).addBox(-1.5f, -1.5f, -1.5f, 3f, 2.5f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(6f, -10.1f, 15f, 0f, 0f, 0f)));
        p.put("egg4", p.get("abdomen").addOrReplaceChild("egg4", CubeListBuilder.create().texOffs(108, 68).addBox(-1.5f, -1.5f, -1.5f, 3f, 2.5f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-7f, -10.2f, 19f, 0f, 0f, 0f)));
        p.put("egg5", p.get("abdomen").addOrReplaceChild("egg5", CubeListBuilder.create().texOffs(120, 68).addBox(-1.5f, -1.5f, -1.5f, 3f, 2.5f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1f, -10.3f, 21f, 0f, 0f, 0f)));
        p.put("egg6", p.get("abdomen").addOrReplaceChild("egg6", CubeListBuilder.create().texOffs(132, 68).addBox(-1.5f, -1.5f, -1.5f, 3f, 2.5f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-9.6f, -4f, 9f, 0f, 0f, 0f)));
        p.put("egg7", p.get("abdomen").addOrReplaceChild("egg7", CubeListBuilder.create().texOffs(144, 68).addBox(-1.5f, -1.5f, -1.5f, 3f, 2.5f, 3f, new CubeDeformation(0f)), PartPose.offsetAndRotation(9.6f, -5f, 14f, 0f, 0f, 0f)));
        p.put("larva0", p.get("abdomen").addOrReplaceChild("larva0", CubeListBuilder.create().texOffs(156, 68).addBox(-0.8f, -0.8f, -2f, 1.6f, 1.2f, 4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -10.6f, 4f, 0f, 0f, 0f)));
        p.put("larva1", p.get("abdomen").addOrReplaceChild("larva1", CubeListBuilder.create().texOffs(168, 68).addBox(-0.8f, -0.8f, -2f, 1.6f, 1.2f, 4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -10.6f, 9f, 0f, 0f, 0f)));
        p.put("larva2", p.get("abdomen").addOrReplaceChild("larva2", CubeListBuilder.create().texOffs(180, 68).addBox(-0.8f, -0.8f, -2f, 1.6f, 1.2f, 4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -10.6f, 14f, 0f, 0f, 0f)));
        p.put("larva3", p.get("abdomen").addOrReplaceChild("larva3", CubeListBuilder.create().texOffs(192, 68).addBox(-0.8f, -0.8f, -2f, 1.6f, 1.2f, 4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -10.6f, 19f, 0f, 0f, 0f)));
        p.put("thorax", p.get("").addOrReplaceChild("thorax", CubeListBuilder.create().texOffs(92, 0).addBox(-8f, -16f, -6f, 16f, 18f, 12f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 10f, 0f, -0.25f, 0f, 0f)));
        p.put("head", p.get("thorax").addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 40).addBox(-6f, -10f, -8f, 12f, 10f, 10f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -16f, -2f, 0f, 0f, 0f)));
        p.put("crown", p.get("head").addOrReplaceChild("crown", CubeListBuilder.create().texOffs(0, 60).addBox(-7f, -6f, -2f, 14f, 6f, 2f, new CubeDeformation(0f)).texOffs(204, 68).addBox(-5f, -10f, -1f, 10f, 4f, 1f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -9f, 0f, -0.3f, 0f, 0f)));
        p.put("jaw", p.get("head").addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(168, 40).addBox(-5f, 0f, -8f, 10f, 3f, 8f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f)));
        p.put("mandible_l", p.get("head").addOrReplaceChild("mandible_l", CubeListBuilder.create().texOffs(32, 60).addBox(-1f, 0f, -6f, 2f, 2f, 6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-5f, 0f, -8f, 0f, 0.4f, 0f)));
        p.put("mandible_r", p.get("head").addOrReplaceChild("mandible_r", CubeListBuilder.create().texOffs(48, 60).addBox(-1f, 0f, -6f, 2f, 2f, 6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(5f, 0f, -8f, 0f, -0.4f, 0f)));
        p.put("head_l", p.get("thorax").addOrReplaceChild("head_l", CubeListBuilder.create().texOffs(204, 40).addBox(-3.5f, -5f, -5f, 7f, 5f, 6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-11.5f, -13f, -4f, 0f, 0.5f, -0.3f)));
        p.put("jaw_l", p.get("head_l").addOrReplaceChild("jaw_l", CubeListBuilder.create().texOffs(64, 60).addBox(-3f, 0f, -4.5f, 6f, 2f, 5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, -0.5f, 0f, 0f, 0f)));
        p.put("head_r", p.get("thorax").addOrReplaceChild("head_r", CubeListBuilder.create().texOffs(230, 40).addBox(-3.5f, -5f, -5f, 7f, 5f, 6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(11.5f, -13f, -4f, 0f, -0.5f, 0.3f)));
        p.put("jaw_r", p.get("head_r").addOrReplaceChild("jaw_r", CubeListBuilder.create().texOffs(86, 60).addBox(-3f, 0f, -4.5f, 6f, 2f, 5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, -0.5f, 0f, 0f, 0f)));
        p.put("arm_l", p.get("thorax").addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(148, 0).addBox(-3f, -2f, -3f, 5f, 22f, 5f, new CubeDeformation(0f)).texOffs(104, 40).addBox(-4f, 18f, -8f, 7f, 3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-10f, -12f, -2f, -0.4f, 0f, 0.2f)));
        p.put("arm_r", p.get("thorax").addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(168, 0).addBox(-2f, -2f, -3f, 5f, 22f, 5f, new CubeDeformation(0f)).texOffs(136, 40).addBox(-3f, 18f, -8f, 7f, 3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(10f, -12f, -2f, -0.4f, 0f, -0.2f)));
        p.put("leg_l0", p.get("").addOrReplaceChild("leg_l0", CubeListBuilder.create().texOffs(108, 60).addBox(-12f, -1.5f, -1.5f, 12f, 3f, 3f, new CubeDeformation(0f)).texOffs(44, 40).addBox(-14f, -1f, -1f, 3f, 14f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-10f, 13f, -2f, 0f, 0f, -0.35f)));
        p.put("leg_r0", p.get("").addOrReplaceChild("leg_r0", CubeListBuilder.create().texOffs(138, 60).addBox(0f, -1.5f, -1.5f, 12f, 3f, 3f, new CubeDeformation(0f)).texOffs(54, 40).addBox(11f, -1f, -1f, 3f, 14f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(10f, 13f, -2f, 0f, 0f, 0.35f)));
        p.put("leg_l1", p.get("").addOrReplaceChild("leg_l1", CubeListBuilder.create().texOffs(168, 60).addBox(-12f, -1.5f, -1.5f, 12f, 3f, 3f, new CubeDeformation(0f)).texOffs(64, 40).addBox(-14f, -1f, -1f, 3f, 14f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-10f, 13f, 7f, 0f, 0f, -0.35f)));
        p.put("leg_r1", p.get("").addOrReplaceChild("leg_r1", CubeListBuilder.create().texOffs(198, 60).addBox(0f, -1.5f, -1.5f, 12f, 3f, 3f, new CubeDeformation(0f)).texOffs(74, 40).addBox(11f, -1f, -1f, 3f, 14f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(10f, 13f, 7f, 0f, 0f, 0.35f)));
        p.put("leg_l2", p.get("").addOrReplaceChild("leg_l2", CubeListBuilder.create().texOffs(0, 68).addBox(-12f, -1.5f, -1.5f, 12f, 3f, 3f, new CubeDeformation(0f)).texOffs(84, 40).addBox(-14f, -1f, -1f, 3f, 14f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-10f, 13f, 16f, 0f, 0f, -0.35f)));
        p.put("leg_r2", p.get("").addOrReplaceChild("leg_r2", CubeListBuilder.create().texOffs(30, 68).addBox(0f, -1.5f, -1.5f, 12f, 3f, 3f, new CubeDeformation(0f)).texOffs(94, 40).addBox(11f, -1f, -1f, 3f, 14f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(10f, 13f, 16f, 0f, 0f, 0.35f)));
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    static ModelPart nodo() {
        var mesh = new MeshDefinition();
        java.util.Map<String, PartDefinition> p = new java.util.HashMap<>();
        p.put("", mesh.getRoot());
        p.put("core", p.get("").addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 0).addBox(-8f, -10f, -8f, 16f, 10f, 16f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 24f, 0f, 0f, 0f, 0f)));
        p.put("heart", p.get("core").addOrReplaceChild("heart", CubeListBuilder.create().texOffs(64, 0).addBox(-5f, -5f, -5f, 10f, 10f, 10f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -15f, 0f, 0f, 0f, 0f)));
        p.put("eye", p.get("heart").addOrReplaceChild("eye", CubeListBuilder.create().texOffs(66, 60).addBox(-3f, -3f, -6.2f, 6f, 6f, 2f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -0.5f, 0f, 0f, 0f, 0f)));
        p.put("pupil", p.get("eye").addOrReplaceChild("pupil", CubeListBuilder.create().texOffs(118, 60).addBox(-1f, -1.5f, -0.4f, 2f, 3f, 0.5f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, -6.3f, 0f, 0f, 0f)));
        p.put("artery0", p.get("heart").addOrReplaceChild("artery0", CubeListBuilder.create().texOffs(82, 60).addBox(-1.2f, -5f, -1.2f, 2.4f, 5f, 2.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-3f, -4.5f, 1f, -0.3f, 0f, 0.25f)));
        p.put("artery1", p.get("heart").addOrReplaceChild("artery1", CubeListBuilder.create().texOffs(94, 60).addBox(-1.2f, -5f, -1.2f, 2.4f, 5f, 2.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -4.5f, 0f, 0f, 0f, 0f)));
        p.put("artery2", p.get("heart").addOrReplaceChild("artery2", CubeListBuilder.create().texOffs(106, 60).addBox(-1.2f, -5f, -1.2f, 2.4f, 5f, 2.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(3f, -4.5f, -1f, 0.3f, 0f, -0.25f)));
        p.put("root0", p.get("core").addOrReplaceChild("root0", CubeListBuilder.create().texOffs(48, 26).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(7f, -1.5f, 0f, 0.25f, 1.5708f, 0f)));
        p.put("roottip0", p.get("root0").addOrReplaceChild("roottip0", CubeListBuilder.create().texOffs(0, 51).addBox(-1f, -1f, 0f, 2f, 2f, 7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 9f, 0.5f, 0f, 0f)));
        p.put("root1", p.get("core").addOrReplaceChild("root1", CubeListBuilder.create().texOffs(72, 26).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4.9497f, -1.5f, 4.9497f, 0.25f, 0.7854f, 0f)));
        p.put("roottip1", p.get("root1").addOrReplaceChild("roottip1", CubeListBuilder.create().texOffs(18, 51).addBox(-1f, -1f, 0f, 2f, 2f, 7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 9f, 0.5f, 0f, 0f)));
        p.put("root2", p.get("core").addOrReplaceChild("root2", CubeListBuilder.create().texOffs(96, 26).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -1.5f, 7f, 0.25f, 0f, 0f)));
        p.put("roottip2", p.get("root2").addOrReplaceChild("roottip2", CubeListBuilder.create().texOffs(36, 51).addBox(-1f, -1f, 0f, 2f, 2f, 7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 9f, 0.5f, 0f, 0f)));
        p.put("root3", p.get("core").addOrReplaceChild("root3", CubeListBuilder.create().texOffs(0, 39).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4.9497f, -1.5f, 4.9497f, 0.25f, -0.7854f, 0f)));
        p.put("roottip3", p.get("root3").addOrReplaceChild("roottip3", CubeListBuilder.create().texOffs(54, 51).addBox(-1f, -1f, 0f, 2f, 2f, 7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 9f, 0.5f, 0f, 0f)));
        p.put("root4", p.get("core").addOrReplaceChild("root4", CubeListBuilder.create().texOffs(24, 39).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-7f, -1.5f, 0f, 0.25f, -1.5708f, 0f)));
        p.put("roottip4", p.get("root4").addOrReplaceChild("roottip4", CubeListBuilder.create().texOffs(72, 51).addBox(-1f, -1f, 0f, 2f, 2f, 7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 9f, 0.5f, 0f, 0f)));
        p.put("root5", p.get("core").addOrReplaceChild("root5", CubeListBuilder.create().texOffs(48, 39).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4.9497f, -1.5f, -4.9497f, 0.25f, -2.3562f, 0f)));
        p.put("roottip5", p.get("root5").addOrReplaceChild("roottip5", CubeListBuilder.create().texOffs(90, 51).addBox(-1f, -1f, 0f, 2f, 2f, 7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 9f, 0.5f, 0f, 0f)));
        p.put("root6", p.get("core").addOrReplaceChild("root6", CubeListBuilder.create().texOffs(72, 39).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -1.5f, -7f, 0.25f, -3.1416f, 0f)));
        p.put("roottip6", p.get("root6").addOrReplaceChild("roottip6", CubeListBuilder.create().texOffs(108, 51).addBox(-1f, -1f, 0f, 2f, 2f, 7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 9f, 0.5f, 0f, 0f)));
        p.put("root7", p.get("core").addOrReplaceChild("root7", CubeListBuilder.create().texOffs(96, 39).addBox(-1.5f, -1.5f, 0f, 3f, 3f, 9f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4.9497f, -1.5f, -4.9497f, 0.25f, -3.927f, 0f)));
        p.put("roottip7", p.get("root7").addOrReplaceChild("roottip7", CubeListBuilder.create().texOffs(0, 60).addBox(-1f, -1f, 0f, 2f, 2f, 7f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, 0f, 9f, 0.5f, 0f, 0f)));
        p.put("tendril0", p.get("core").addOrReplaceChild("tendril0", CubeListBuilder.create().texOffs(104, 0).addBox(-1.2f, -10f, -1.2f, 2.4f, 10f, 2.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(5.732f, -9f, 1.7731f, 0.1478f, 0f, -0.4777f)));
        p.put("tip0", p.get("tendril0").addOrReplaceChild("tip0", CubeListBuilder.create().texOffs(18, 60).addBox(-0.8f, -7f, -0.8f, 1.6f, 7f, 1.6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -10f, 0f, 0.3f, 0f, 0f)));
        p.put("tendril1", p.get("core").addOrReplaceChild("tendril1", CubeListBuilder.create().texOffs(116, 0).addBox(-1.2f, -10f, -1.2f, 2.4f, 10f, 2.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(1.3304f, -9f, 5.8506f, 0.4876f, 0f, -0.1109f)));
        p.put("tip1", p.get("tendril1").addOrReplaceChild("tip1", CubeListBuilder.create().texOffs(26, 60).addBox(-0.8f, -7f, -0.8f, 1.6f, 7f, 1.6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -10f, 0f, 0.3f, 0f, 0f)));
        p.put("tendril2", p.get("core").addOrReplaceChild("tendril2", CubeListBuilder.create().texOffs(0, 26).addBox(-1.2f, -10f, -1.2f, 2.4f, 10f, 2.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-4.4016f, -9f, 4.0775f, 0.3398f, 0f, 0.3668f)));
        p.put("tip2", p.get("tendril2").addOrReplaceChild("tip2", CubeListBuilder.create().texOffs(34, 60).addBox(-0.8f, -7f, -0.8f, 1.6f, 7f, 1.6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -10f, 0f, 0.3f, 0f, 0f)));
        p.put("tendril3", p.get("core").addOrReplaceChild("tendril3", CubeListBuilder.create().texOffs(12, 26).addBox(-1.2f, -10f, -1.2f, 2.4f, 10f, 2.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-5.732f, -9f, -1.7731f, -0.1478f, 0f, 0.4777f)));
        p.put("tip3", p.get("tendril3").addOrReplaceChild("tip3", CubeListBuilder.create().texOffs(42, 60).addBox(-0.8f, -7f, -0.8f, 1.6f, 7f, 1.6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -10f, 0f, 0.3f, 0f, 0f)));
        p.put("tendril4", p.get("core").addOrReplaceChild("tendril4", CubeListBuilder.create().texOffs(24, 26).addBox(-1.2f, -10f, -1.2f, 2.4f, 10f, 2.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(-1.3304f, -9f, -5.8506f, -0.4876f, 0f, 0.1109f)));
        p.put("tip4", p.get("tendril4").addOrReplaceChild("tip4", CubeListBuilder.create().texOffs(50, 60).addBox(-0.8f, -7f, -0.8f, 1.6f, 7f, 1.6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -10f, 0f, 0.3f, 0f, 0f)));
        p.put("tendril5", p.get("core").addOrReplaceChild("tendril5", CubeListBuilder.create().texOffs(36, 26).addBox(-1.2f, -10f, -1.2f, 2.4f, 10f, 2.4f, new CubeDeformation(0f)), PartPose.offsetAndRotation(4.4016f, -9f, -4.0775f, -0.3398f, 0f, -0.3668f)));
        p.put("tip5", p.get("tendril5").addOrReplaceChild("tip5", CubeListBuilder.create().texOffs(58, 60).addBox(-0.8f, -7f, -0.8f, 1.6f, 7f, 1.6f, new CubeDeformation(0f)), PartPose.offsetAndRotation(0f, -10f, 0f, 0.3f, 0f, 0f)));
        return LayerDefinition.create(mesh, 128, 128).bakeRoot();
    }

    /** Pieza suelta (un cubo) para las deformaciones de los infectados vanilla. */
    static ModelPart piece(String name) {
        var mesh = new MeshDefinition();
        var b = switch (name) {
            case "tent_a" -> CubeListBuilder.create().texOffs(54, 0).addBox(-1f, -6f, -1f, 2f, 6f, 2f);
            case "tent_b" -> CubeListBuilder.create().texOffs(22, 11).addBox(-0.75f, -5f, -0.75f, 1.5f, 5f, 1.5f);
            case "tent_c" -> CubeListBuilder.create().texOffs(52, 11).addBox(-0.5f, -4f, -0.5f, 1f, 4f, 1f);
            case "tumor" -> CubeListBuilder.create().texOffs(38, 0).addBox(-2f, -2f, -2f, 4f, 4f, 4f);
            case "tumor_s" -> CubeListBuilder.create().texOffs(30, 11).addBox(-1.5f, -1.5f, -1.5f, 3f, 3f, 3f);
            case "jaw" -> CubeListBuilder.create().texOffs(0, 19).addBox(-2f, 0f, -3f, 4f, 1f, 3f);
            case "tooth" -> CubeListBuilder.create().texOffs(36, 19).addBox(-0.3f, 0f, -0.3f, 0.6f, 1.4f, 0.6f);
            case "eye" -> CubeListBuilder.create().texOffs(14, 19).addBox(-1f, -1f, -2f, 2f, 2f, 2f);
            case "spike" -> CubeListBuilder.create().texOffs(56, 11).addBox(-0.5f, -4f, -0.5f, 1f, 4f, 1f);
            case "rib" -> CubeListBuilder.create().texOffs(40, 19).addBox(-3f, -0.4f, -0.4f, 6f, 0.8f, 0.8f);
            case "petal" -> CubeListBuilder.create().texOffs(12, 11).addBox(-2f, -6f, -0.3f, 4f, 6f, 0.6f);
            case "bone_leg" -> CubeListBuilder.create().texOffs(8, 11).addBox(-0.4f, 0f, -0.4f, 0.8f, 7f, 0.8f);
            case "neck" -> CubeListBuilder.create().texOffs(0, 11).addBox(-1f, -6f, -1f, 2f, 6f, 2f);
            case "sheath" -> CubeListBuilder.create().texOffs(0, 0).addBox(-2.3f, 0f, -2.3f, 4.6f, 6f, 4.6f);
            case "fill" -> CubeListBuilder.create().texOffs(20, 0).addBox(-3f, -4f, -1.5f, 6f, 7f, 3f);
            case "belly" -> CubeListBuilder.create().texOffs(22, 19).addBox(-3f, -1f, -0.5f, 6f, 2f, 1f);
            case "cavity" -> CubeListBuilder.create().texOffs(42, 11).addBox(-2f, -2f, -0.2f, 4f, 4f, 0.4f);
            default -> throw new IllegalArgumentException(name);
        };
        mesh.getRoot().addOrReplaceChild("p", b, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("p");
    }

    private MeshesG() {}
}
