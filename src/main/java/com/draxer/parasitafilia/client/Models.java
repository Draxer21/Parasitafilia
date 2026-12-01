package com.draxer.parasitafilia.client;

import net.minecraft.client.model.geom.ModelPart;

/** Animaciones de cada parásito. */
final class Models {
    static final class Rastrero extends ParasiteModel {
        Rastrero(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var head = root.getChild("head");
            head.yRot = rad(s.yRot) * 0.6f;
            head.xRot = rad(s.xRot) * 0.5f;
            float open = s.aggressive ? 0.25f + 0.35f * Math.abs(sin(age * 0.6f)) : 0.1f * sin(age * 0.2f);
            head.getChild("mandible_l").yRot = -open;
            head.getChild("mandible_r").yRot = open;
            var s1 = root.getChild("seg1");
            float wave = sin(walk * 1.2f) * 0.35f * speed + sin(age * 0.15f) * 0.05f;
            s1.yRot = wave * 0.4f;
            var s2 = s1.getChild("seg2");
            s2.yRot = -wave;
            s2.getChild("seg3").yRot = -wave * 1.3f;
            for (int i = 0; i < 3; i++) {
                float phase = walk * 1.6f + i * 2.1f;
                root.getChild("leg_l" + i).yRot = sin(phase) * 0.6f * speed;
                root.getChild("leg_r" + i).yRot = -sin(phase) * 0.6f * speed;
                root.getChild("leg_l" + i).zRot = -0.55f + Math.max(0, cos(phase)) * 0.4f * speed;
                root.getChild("leg_r" + i).zRot = 0.55f - Math.max(0, -cos(phase)) * 0.4f * speed;
            }
        }
    }

    static final class AsimiladoHumano extends ParasiteModel {
        AsimiladoHumano(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var head = root.getChild("head");
            head.yRot = rad(s.yRot);
            head.xRot = rad(s.xRot);
            head.zRot = sin(age * 0.07f) * 0.15f;
            head.getChild("jaw").xRot = s.aggressive ? 0.3f + 0.3f * Math.abs(sin(age * 0.5f)) : 0.15f;
            float step = cos(walk * 0.6662f) * 1.3f * speed;
            root.getChild("leg_r").xRot = step;
            root.getChild("leg_l").xRot = -step;
            var armR = root.getChild("arm_r");
            var armL = root.getChild("arm_l");
            float reach = s.aggressive ? -1.45f : -0.3f;
            float swing = sin(s.attack * (float) Math.PI);
            armR.xRot = reach - swing * 0.9f + sin(age * 0.09f) * 0.08f;
            armL.xRot = reach - swing * 1.3f + cos(age * 0.09f) * 0.08f;
            armR.zRot = 0.1f + cos(age * 0.09f) * 0.05f;
            armL.zRot = -0.15f;
            var body = root.getChild("body");
            body.zRot = sin(walk * 0.3f) * 0.06f * speed;
            var t1 = body.getChild("tentacle1");
            t1.yRot = -0.3f + sin(age * 0.12f) * 0.4f;
            var t2 = t1.getChild("tentacle2");
            t2.xRot = -0.5f + sin(age * 0.12f + 1) * 0.4f;
            t2.getChild("tentacle3").xRot = -0.5f + sin(age * 0.12f + 2) * 0.5f;
        }
    }

    static final class AsimiladoBestia extends ParasiteModel {
        AsimiladoBestia(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var head = root.getChild("head");
            head.yRot = rad(s.yRot);
            head.xRot = rad(s.xRot);
            head.getChild("jaw").xRot = s.aggressive ? 0.4f + 0.3f * Math.abs(sin(age * 0.7f)) : 0.1f;
            float open = s.aggressive ? 0.6f : 0.4f;
            head.getChild("mandible_l").yRot = open + sin(age * 0.5f) * 0.1f;
            head.getChild("mandible_r").yRot = -open - sin(age * 0.5f) * 0.1f;
            float step = cos(walk * 0.6662f) * 1.4f * speed;
            root.getChild("leg_fl").xRot = step;
            root.getChild("leg_br").xRot = step;
            root.getChild("leg_fr").xRot = -step;
            root.getChild("leg_bl").xRot = -step;
            var tail = root.getChild("tail");
            tail.yRot = sin(age * 0.2f) * 0.4f;
            tail.getChild("tail2").yRot = sin(age * 0.2f + 1) * 0.5f;
        }
    }

    static final class Escupidor extends ParasiteModel {
        Escupidor(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var sac = root.getChild("sac");
            float pulse = 1 + sin(age * 0.15f) * 0.04f + (s.aggressive ? Math.abs(sin(age * 0.3f)) * 0.06f : 0);
            sac.xScale = sac.yScale = sac.zScale = pulse;
            var neck = root.getChild("neck");
            neck.yRot = rad(s.yRot) * 0.7f;
            neck.xRot = 0.35f + rad(s.xRot) * 0.5f + sin(age * 0.08f) * 0.05f;
            var head = neck.getChild("head");
            float open = s.aggressive ? 0.3f + 0.4f * Math.max(0, sin(age * 0.4f)) : 0.05f;
            head.getChild("lip_top").xRot = -open;
            head.getChild("lip_bottom").xRot = open;
            head.getChild("frill").xRot = -0.3f - (s.aggressive ? 0.6f : 0);
            for (int i = 0; i < 4; i++) {
                var leg = root.getChild("leg" + i);
                float phase = walk * 1.1f + (i == 0 || i == 3 ? 0 : (float) Math.PI);
                leg.xRot = sin(phase) * 0.6f * speed;
            }
        }
    }

    static final class Bruto extends ParasiteModel {
        Bruto(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var body = root.getChild("body");
            body.xRot = 0.35f + sin(age * 0.06f) * 0.03f;
            body.yRot = sin(walk * 0.33f) * 0.12f * speed;
            var head = body.getChild("head");
            head.yRot = rad(s.yRot) * 0.6f;
            head.xRot = -0.35f + rad(s.xRot) * 0.5f;
            head.getChild("jaw").xRot = s.aggressive ? 0.35f + 0.2f * Math.abs(sin(age * 0.3f)) : 0.1f;
            float step = cos(walk * 0.6662f) * 1.0f * speed;
            root.getChild("leg_r").xRot = step;
            root.getChild("leg_l").xRot = -step;
            float swing = sin(s.attack * (float) Math.PI);
            var armR = root.getChild("arm_r");
            var armL = root.getChild("arm_l");
            armR.xRot = -step * 0.6f - swing * 2.0f;
            armL.xRot = step * 0.6f - swing * 2.0f;
            armR.zRot = 0.15f;
            armL.zRot = -0.15f;
        }
    }

    static final class Nodo extends ParasiteModel {
        Nodo(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var core = root.getChild("core");
            float pulse = 1 + sin(age * 0.12f) * 0.05f;
            core.xScale = core.zScale = pulse;
            core.yScale = 2 - pulse;
            var heart = core.getChild("heart");
            float beat = 1 + Math.max(0, sin(age * 0.35f)) * 0.15f;
            heart.xScale = heart.yScale = heart.zScale = beat;
            for (int i = 0; i < 6; i++) {
                var t = core.getChild("tendril" + i);
                t.yRot = sin(age * 0.05f + i) * 0.3f;
                t.getChild("tip").xRot = 0.3f + sin(age * 0.09f + i * 1.3f) * 0.5f;
            }
        }
    }

    static final class Alado extends ParasiteModel {
        Alado(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var body = root.getChild("body");
            body.y = 18 + sin(age * 0.2f) * 1.5f;
            body.xRot = rad(s.xRot) * 0.5f;
            float flap = sin(age * 0.7f) * 0.7f;
            body.getChild("wing_l").zRot = flap;
            body.getChild("wing_r").zRot = -flap;
            body.getChild("wing_l").getChild("tip").zRot = flap * 0.6f;
            body.getChild("wing_r").getChild("tip").zRot = -flap * 0.6f;
            var tail = body.getChild("tail");
            tail.xRot = sin(age * 0.15f) * 0.2f;
            tail.getChild("stinger").xRot = 0.4f + (s.aggressive ? 0.6f : 0);
        }
    }

    static final class Emboscador extends ParasiteModel {
        Emboscador(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var body = root.getChild("body");
            body.yRot = rad(s.yRot) * 0.3f;
            float open = s.aggressive ? 0.35f + 0.45f * Math.abs(sin(age * 0.5f)) : 0.08f + sin(age * 0.1f) * 0.05f;
            body.getChild("jaw_top").xRot = -open;
            body.getChild("jaw_bottom").xRot = open * 0.5f;
            for (int i = 0; i < 4; i++) {
                float phase = walk * 1.5f + i * 1.7f;
                root.getChild("leg_l" + i).yRot = sin(phase) * 0.5f * speed;
                root.getChild("leg_r" + i).yRot = -sin(phase) * 0.5f * speed;
            }
        }
    }

    static final class Fusionado extends ParasiteModel {
        Fusionado(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var body = root.getChild("body");
            body.zRot = sin(walk * 0.4f) * 0.1f * speed;
            body.getChild("head1").yRot = 0.3f + sin(age * 0.05f) * 0.3f;
            body.getChild("head2").yRot = -0.4f + sin(age * 0.07f + 1) * 0.4f;
            body.getChild("head3").xRot = -1.2f + sin(age * 0.06f) * 0.2f;
            float step = cos(walk * 0.6662f) * speed;
            root.getChild("leg_r").xRot = step;
            root.getChild("leg_l").xRot = -step;
            root.getChild("leg_extra").xRot = step * 0.5f;
            float swing = sin(s.attack * (float) Math.PI);
            root.getChild("arm_r").xRot = -step * 0.5f - swing * 1.8f;
            root.getChild("arm_l").xRot = step * 0.5f - swing * 1.8f;
            root.getChild("arm_extra").xRot = 0.6f + sin(age * 0.2f) * 0.4f;
        }
    }

    static final class Reina extends ParasiteModel {
        Reina(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var thorax = root.getChild("thorax");
            var head = thorax.getChild("head");
            head.yRot = rad(s.yRot) * 0.7f;
            head.xRot = rad(s.xRot) * 0.5f;
            float open = s.aggressive ? 0.3f + 0.3f * Math.abs(sin(age * 0.3f)) : 0.1f;
            head.getChild("jaw").xRot = open;
            head.getChild("mandible_l").yRot = 0.4f + open;
            head.getChild("mandible_r").yRot = -0.4f - open;
            var abdomen = root.getChild("abdomen");
            abdomen.xRot = sin(age * 0.05f) * 0.05f;
            var sac = abdomen.getChild("sac");
            float pulse = 1 + sin(age * 0.2f) * 0.08f;
            sac.xScale = sac.yScale = sac.zScale = pulse;
            float swing = sin(s.attack * (float) Math.PI);
            thorax.getChild("arm_l").xRot = -0.4f - swing * 1.5f + sin(age * 0.08f) * 0.1f;
            thorax.getChild("arm_r").xRot = -0.4f - swing * 1.5f + cos(age * 0.08f) * 0.1f;
            for (int i = 0; i < 3; i++) {
                float phase = walk * 1.2f + i * 2.1f;
                root.getChild("leg_l" + i).yRot = sin(phase) * 0.4f * speed;
                root.getChild("leg_r" + i).yRot = -sin(phase) * 0.4f * speed;
            }
        }
    }

    static final class GusanoCabeza extends ParasiteModel {
        GusanoCabeza(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var head = root.getChild("head");
            head.xRot = rad(s.xRot);
            for (int i = 0; i < 4; i++) head.getChild("fang" + i).xRot = (s.aggressive ? 0.5f : 0.2f) + sin(age * 0.4f + i) * 0.2f;
        }
    }

    static final class Leviatan extends ParasiteModel {
        Leviatan(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var body = root.getChild("body");
            body.xRot = rad(s.xRot) * 0.6f;
            var head = body.getChild("head");
            head.getChild("jaw").xRot = s.aggressive ? 0.3f + 0.3f * Math.abs(sin(age * 0.3f)) : 0.1f;
            float wave = sin(age * 0.15f) * 0.25f;
            var t1 = body.getChild("tail1");
            t1.yRot = wave;
            t1.getChild("tail2").yRot = wave * 1.4f;
            body.getChild("fin_l").zRot = 0.3f + sin(age * 0.2f) * 0.2f;
            body.getChild("fin_r").zRot = -0.3f - sin(age * 0.2f) * 0.2f;
        }
    }

    static final class Corazon extends ParasiteModel {
        Corazon(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var heart = root.getChild("heart");
            float beat = 1 + Math.max(0, sin(age * 0.2f)) * 0.08f + Math.max(0, sin(age * 0.2f - 0.6f)) * 0.05f;
            heart.xScale = heart.yScale = heart.zScale = beat;
            for (int i = 0; i < 8; i++) {
                var t = root.getChild("tentacle" + i);
                t.xRot = -0.3f + sin(age * 0.07f + i) * 0.35f;
                t.getChild("tip").xRot = 0.4f + sin(age * 0.1f + i * 1.7f) * 0.6f;
            }
        }
    }

    /** Capullo: late cada vez más rápido y fuerte a medida que se acerca la eclosión; las extremidades de dentro empujan. */
    static final class Capullo extends ParasiteModel {
        Capullo(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var core = root.getChild("core");
            float rate = 0.15f + s.pulse * 0.6f;
            float beat = Math.max(0, sin(age * rate)) * (0.05f + s.pulse * 0.12f);
            core.xScale = core.zScale = 1 + beat;
            core.yScale = 1 + beat * 0.6f;
            var shell = core.getChild("shell");
            shell.visible = s.pulse > 0.05f;
            for (int i = 0; i < 6; i++) {
                core.getChild("vein" + i).yScale = 1 + beat * 2;
                var limb = core.getChild("limb" + i);
                // Algo empuja desde dentro: las extremidades asoman y se retraen
                float push = Math.max(0, sin(age * 0.3f + i * 1.9f)) * s.pulse;
                limb.z = (float) Math.sin(i * Math.PI / 3) * (9 + push * 3);
                limb.x = (float) Math.cos(i * Math.PI / 3) * (9 + push * 3);
                limb.xRot = 0.4f + push * 0.8f;
                limb.visible = s.mass > i % 3 || s.pulse > 0.5f;
            }
        }
    }

    private Models() {}
}
