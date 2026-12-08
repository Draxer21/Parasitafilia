package com.draxer.parasitafilia.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Cabezas laterales y alas extra de la Hydra; se dibujan con la misma pose del cuerpo del dragón vanilla. */
final class HydraModel extends EntityModel<EntityRenderState> {
    private final ModelPart root;
    /** Aleteo del dragón vanilla (0..1 por ciclo), si se pudo leer de su estado; si no, se usa la edad. */
    static float flap = -1;

    HydraModel(ModelPart root) { super(root); this.root = root; }

    private static float sin(float x) { return (float) Math.sin(x); }

    @Override public void setupAnim(EntityRenderState s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float f = flap >= 0 ? flap * (float) Math.PI * 2 : age * 0.2f;
        // El pecho late: de ahí salen los tres cuellos
        var chest = root.getChild("chest");
        float beat = 1 + Math.max(0, sin(age * 0.25f)) * 0.04f;
        chest.xScale = chest.yScale = chest.zScale = beat;
        for (String side : new String[]{"l", "r"}) {
            float sx = side.equals("l") ? 1 : -1;
            // Cuellos de serpiente: cada segmento ondula un poco desfasado
            var collar = root.getChild("chest").getChild("collar_" + side);
            for (int i = 0; i < 5; i++) {
                var n = collar.getChild("neck_" + side + "0");
                for (int k = 1; k <= i; k++) n = n.getChild("neck_" + side + k);
                n.xRot += sin(age * 0.09f + i * 0.7f + sx) * 0.07f;
                n.yRot += sin(age * 0.06f + i * 0.5f + sx * 2) * 0.06f;
            }
            var head = collar.getChild("neck_" + side + "0").getChild("neck_" + side + "1").getChild("neck_" + side + "2")
                .getChild("neck_" + side + "3").getChild("neck_" + side + "4").getChild("head_" + side);
            head.getChild("jaw_" + side).xRot = 0.15f + Math.max(0, sin(age * 0.13f + sx * 1.5f)) * 0.55f;
            // Alas extra: aletean con las originales, un poco atrasadas y con menos amplitud
            for (int k = 0; k < 2; k++) {
                var w = root.getChild("wing" + k + "_" + side);
                float lag = (k + 1) * 0.5f;
                w.zRot = -sx * (sin(f - lag) * (0.9f - k * 0.15f) + 0.25f);
                w.xRot = 0.1f * sin(f - lag);
            }
        }
    }
}
