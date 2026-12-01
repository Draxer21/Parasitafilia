package com.draxer.parasitafilia.client;

import com.mojang.blaze3d.vertex.PoseStack;

/** Temblor convulso de los parásitos que se fusionan o acaban de nacer. */
final class Shake {
    static void apply(PoseStack pose, float age, float amount) {
        float a = amount * 0.12f;
        pose.translate(Math.sin(age * 2.7) * a, Math.abs(Math.sin(age * 3.9)) * a * 0.5, Math.cos(age * 3.3) * a);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float) Math.sin(age * 4.1) * amount * 8));
    }

    private Shake() {}
}
