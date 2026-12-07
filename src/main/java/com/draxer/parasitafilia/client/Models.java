package com.draxer.parasitafilia.client;

import net.minecraft.client.model.geom.ModelPart;

/** Animaciones de cada parásito. */
final class Models {
    /** Ciempiés: patas en ola, mandíbulas que se abren y antenas que tantean. */
    static final class Rastrero extends ParasiteModel {
        Rastrero(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var head = root.getChild("head");
            head.yRot = rad(s.yRot) * 0.6f + Twitch.jerk(s, age) * 0.5f;
            head.xRot = rad(s.xRot) * 0.5f;
            float open = s.aggressive ? 0.3f + 0.4f * Math.abs(sin(age * 0.7f)) : 0.12f + 0.08f * sin(age * 0.25f);
            head.getChild("mandible_l").yRot = -open;
            head.getChild("mandible_r").yRot = open;
            head.getChild("antenna_l").xRot = -0.6f + sin(age * 0.3f) * 0.25f;
            head.getChild("antenna_r").xRot = -0.6f + sin(age * 0.3f + 1.7f) * 0.25f;
            ModelPart seg = root.getChild("seg0");
            for (int i = 0; i < 6; i++) {
                if (i > 0) seg = seg.getChild("seg" + i);
                seg.yRot = sin(walk * 0.9f - i * 0.8f) * 0.18f * speed + sin(age * 0.12f - i * 0.6f) * 0.05f;
                for (int side = 0; side < 2; side++) {
                    String k = (side == 0 ? "l" : "r") + i;
                    float sx = side == 0 ? -1 : 1;
                    float phase = walk * 2.2f + i * 1.05f + side * (float) Math.PI;
                    var leg = seg.getChild("leg_" + k);
                    leg.yRot = sin(phase) * 0.55f * speed;
                    leg.zRot = sx * (0.45f - Math.max(0, cos(phase)) * 0.35f * speed);
                }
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

    /** Escupidor: el saco se hincha mientras prepara el disparo y se vacía al escupir; las mejillas se rasgan hacia los lados. */
    static final class Escupidor extends ParasiteModel {
        Escupidor(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var sac = root.getChild("sac");
            float charge = s.aggressive ? (0.5f + 0.5f * sin(age * 0.12f)) : 0;
            float pulse = 1 + sin(age * 0.15f) * 0.04f + charge * 0.22f - s.attack * 0.25f;
            sac.xScale = sac.zScale = pulse;
            sac.yScale = 1 + (pulse - 1) * 0.7f;
            for (int i = 1; i <= 3; i++) {
                var pu = sac.getChild("pustule" + i);
                float b = 1 + Math.max(0, sin(age * 0.4f + i * 2)) * 0.25f;
                pu.xScale = pu.yScale = pu.zScale = b;
            }
            var neck = root.getChild("neck");
            neck.yRot = rad(s.yRot) * 0.7f + Twitch.jerk(s, age) * 0.4f;
            neck.xRot = 0.35f + rad(s.xRot) * 0.5f + sin(age * 0.08f) * 0.05f;
            var head = neck.getChild("head");
            float open = s.aggressive ? 0.3f + 0.5f * Math.max(0, sin(age * 0.4f)) + s.attack * 0.5f : 0.05f;
            head.getChild("lip_top").xRot = -open;
            head.getChild("lip_bottom").xRot = open;
            head.getChild("cheek_l").yRot = open * 1.2f;
            head.getChild("cheek_r").yRot = -open * 1.2f;
            head.getChild("frill").xRot = -0.3f - (s.aggressive ? 0.6f : 0);
            for (int i = 0; i < 4; i++) {
                var leg = root.getChild("leg" + i);
                float phase = walk * 1.1f + (i == 0 || i == 3 ? 0 : (float) Math.PI);
                leg.xRot = sin(phase) * 0.6f * speed;
            }
        }
    }

    /** Bruto: arrastra la garra gigante; la cabeza del pecho muerde; las costillas respiran. */
    static final class Bruto extends ParasiteModel {
        Bruto(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var body = root.getChild("body");
            body.xRot = 0.3f + sin(age * 0.06f) * 0.03f;
            body.yRot = sin(walk * 0.33f) * 0.12f * speed + Twitch.jerk(s, age) * 0.15f;
            body.zRot = -0.08f;
            var head = body.getChild("head");
            head.yRot = rad(s.yRot) * 0.3f;
            head.getChild("jaw").xRot = s.aggressive ? 0.35f + 0.35f * Math.abs(sin(age * 0.35f)) : 0.1f + 0.05f * sin(age * 0.1f);
            float breath = 1 + sin(age * 0.1f) * 0.06f;
            body.getChild("cavity").zScale = breath;
            for (int i = 0; i < 4; i++) body.getChild("rib" + i).z = -5.9f - (breath - 1) * 6;
            var hump = body.getChild("hump");
            hump.xScale = hump.zScale = 1 + Math.max(0, sin(age * 0.18f)) * 0.06f;
            float step = cos(walk * 0.6662f) * 1.0f * speed;
            root.getChild("leg_r").xRot = step;
            root.getChild("leg_l").xRot = -step;
            float swing = sin(s.attack * (float) Math.PI);
            var armR = root.getChild("arm_r");
            armR.xRot = -step * 0.3f - swing * 2.2f + 0.15f;
            armR.zRot = 0.2f;
            var fore = armR.getChild("forearm");
            fore.xRot = -0.3f - swing * 0.6f;
            for (int i = 0; i < 3; i++) fore.getChild("claw" + i).xRot = -0.35f - (s.aggressive ? 0.4f + 0.2f * sin(age * 0.5f + i) : 0);
            var armL = root.getChild("arm_l");
            armL.xRot = step * 0.6f + sin(age * 0.2f) * 0.15f;
            armL.zRot = -0.25f + sin(age * 0.33f) * 0.1f;
        }
    }

    /** Creeper infectado: un zancudo de cinco bloques; la cabeza se abre en cuatro mandíbulas y las 26 patas del torso no paran. */
    static final class CreeperMonstruo extends ParasiteModel {
        CreeperMonstruo(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var body = root.getChild("body");
            body.y = -57 + sin(walk * 0.6f) * 1.2f * speed + sin(age * 0.05f) * 0.6f;
            body.zRot = sin(walk * 0.3f) * 0.05f * speed + Twitch.jerk(s, age) * 0.06f;
            body.xRot = sin(age * 0.04f) * 0.03f;
            var head = body.getChild("head");
            head.yRot = Math.max(-0.7f, Math.min(0.7f, rad(s.yRot) * 0.6f));
            head.xRot = Math.max(-0.5f, Math.min(0.9f, rad(s.xRot) * 0.6f + 0.25f));
            float open = s.action == 1 ? 1.35f + sin(age * 0.9f) * 0.08f
                : s.aggressive ? 0.75f + 0.35f * Math.abs(sin(age * 0.18f))
                : 0.12f + 0.1f * (0.5f + 0.5f * sin(age * 0.06f));
            head.getChild("jaw_top").xRot = -open;
            head.getChild("jaw_bottom").xRot = open * 0.8f;
            head.getChild("jaw_l").yRot = open;
            head.getChild("jaw_r").yRot = -open;
            for (int i = 0; i < 3; i++) {
                var t = head.getChild("tongue" + i);
                t.yRot = sin(age * 0.2f + i * 2) * 0.4f * open;
                t.xRot = cos(age * 0.17f + i) * 0.3f * open;
                t.getChild("tonguetip" + i).yRot = sin(age * 0.3f + i) * 0.6f;
            }
            float[] thigh = {0.2f, 0.2f, -0.2f, -0.2f};
            for (int i = 0; i < 4; i++) {
                float phase = walk * 0.6f + (i == 0 || i == 3 ? 0 : (float) Math.PI);
                var leg = body.getChild("leg" + i);
                leg.xRot = -thigh[i] + sin(phase) * 0.35f * speed;
                leg.getChild("shin" + i).xRot = thigh[i] * 1.25f + Math.max(0, cos(phase)) * 0.3f * speed;
            }
            // Rasgos de lo devorado
            int tr = s.traits;
            boolean hum = (tr & 1) != 0, hue = (tr & 2) != 0, ara = (tr & 4) != 0, end = (tr & 8) != 0, bes = (tr & 16) != 0;
            boolean fue = (tr & 32) != 0, acu = (tr & 64) != 0, gel = (tr & 128) != 0, vol = (tr & 256) != 0, gol = (tr & 512) != 0;
            for (String side : new String[]{"l", "r"}) {
                float sx = side.equals("l") ? -1 : 1;
                for (int j = 0; j < 2; j++) {
                    var arm = body.getChild("harm_" + side + j);
                    arm.visible = hum;
                    if (hum) {   // manotean como si buscaran algo que agarrar
                        float g = sin(age * 0.17f + j * 1.7f + sx);
                        arm.xRot = -0.5f + g * 0.5f;
                        arm.getChild("harm_" + side + j + "f").xRot = -0.9f - Math.abs(g) * 0.6f;
                    }
                }
                for (int k = 0; k < 4; k++) body.getChild("rib_" + side + k).visible = hue;
                var fang = head.getChild("fang_" + side);
                fang.visible = ara;
                if (ara) fang.zRot = sx * (0.2f + 0.25f * Math.abs(sin(age * 0.3f)));
                var earm = body.getChild("earm_" + side);
                earm.visible = end;
                if (end) { earm.xRot = 0.15f + sin(age * 0.05f + sx) * 0.25f; earm.zRot = sx * (0.1f + sin(age * 0.07f) * 0.08f); }
                head.getChild("jaw_top").getChild("horn_" + side).visible = bes;
                for (int k = 0; k < 3; k++) body.getChild("gill_" + side + k).visible = acu;
                var wing = body.getChild("wing_" + side);
                wing.visible = vol;
                if (vol) wing.zRot = sx * (sin(age * 0.35f) * 0.45f - 0.15f);
                body.getChild("iplate_" + side).visible = gol;
            }
            body.getChild("skull").visible = hue;
            for (int k = 0; k < 8; k++) head.getChild("jaw_top").getChild("seye" + k).visible = ara;
            for (int k = 0; k < 3; k++) body.getChild("furp" + k).visible = bes;
            for (int k = 0; k < 6; k++) {
                var rod = body.getChild("brod" + k);
                rod.visible = fue;
                if (fue) {   // las varas orbitan alrededor del cuerpo
                    float a = age * 0.08f + k * (float) Math.PI / 3;
                    rod.x = (float) Math.cos(a) * 11;
                    rod.z = (float) Math.sin(a) * 14;
                    rod.y = sin(age * 0.1f + k) * 3 - 2;
                }
            }
            for (int k = 0; k < 8; k++) {
                var sp = body.getChild("gspike" + k);
                sp.visible = acu;
                if (acu) sp.yScale = 0.4f + 0.6f * Math.max(0, sin(age * 0.12f + k * 0.8f));
            }
            for (int k = 0; k < 3; k++) {
                var goo = body.getChild("goo" + k);
                goo.visible = gel;
                if (gel) { float w = 1 + sin(age * 0.2f + k * 2) * 0.12f; goo.xScale = goo.zScale = w; goo.yScale = 2 - w; }
            }
            body.getChild("iplate0").visible = gol;
            body.getChild("iplate1").visible = gol;
            // Etapas de reforma: Abominación (boca trasera y púas) y Coloso (bocas en los flancos y tumores)
            var head2 = body.getChild("head2");
            head2.visible = s.tier >= 1;
            if (head2.visible) {
                float o2 = 0.3f + 0.4f * Math.abs(sin(age * 0.11f + 1));
                head2.getChild("jaw2_top").xRot = -o2;
                head2.getChild("jaw2_bottom").xRot = o2 * 0.8f;
                head2.getChild("jaw2_l").yRot = o2;
                head2.getChild("jaw2_r").yRot = -o2;
            }
            for (int i = 0; i < 6; i++) body.getChild("dspike" + i).visible = s.tier >= 1;
            for (String side : new String[]{"l", "r"}) {
                var m = body.getChild("fmouth_" + side);
                m.visible = s.tier >= 2;
                float o3 = 0.2f + 0.5f * Math.abs(sin(age * 0.15f + (side.equals("l") ? 0 : 2)));
                m.getChild("fjaw_" + side + "_t").xRot = -o3;
                m.getChild("fjaw_" + side + "_b").xRot = o3;
            }
            for (int i = 0; i < 3; i++) {
                var t = body.getChild("tumor" + i);
                t.visible = s.tier >= 2;
                float b = 1 + Math.max(0, sin(age * 0.3f + i * 2)) * 0.15f;
                t.xScale = t.yScale = t.zScale = b;
            }
            // Patas extra: cada individuo tiene entre 2 y 6 por lado; una puede estar levantada como lanza
            int windup = s.action >= com.draxer.parasitafilia.InfectedMob.SPEAR_WINDUP && s.action < com.draxer.parasitafilia.InfectedMob.SPEAR_WINDUP + 12
                ? s.action - com.draxer.parasitafilia.InfectedMob.SPEAR_WINDUP : -1;
            int strike = s.action >= com.draxer.parasitafilia.InfectedMob.SPEAR_STRIKE && s.action < com.draxer.parasitafilia.InfectedMob.SPEAR_STRIKE + 12
                ? s.action - com.draxer.parasitafilia.InfectedMob.SPEAR_STRIKE : -1;
            for (int i = 0; i < 12; i++) {
                int k = i / 2;
                boolean shown = com.draxer.parasitafilia.InfectedMob.creeperLegShown(s.twitchSeed, i, s.tier);
                var l = body.getChild("xleg" + i);
                float sx = i % 2 == 0 ? -1 : 1;
                if (shown && (i == windup || i == strike)) {
                    l.visible = true;
                    var shin = l.getChild("xshin" + i);
                    shin.zRot = 0; shin.xRot = 0;       // la pata se endereza como una lanza
                    if (i == windup) {
                        // levantada sobre el lomo, temblando
                        l.zRot = -sx * 2.6f + sin(age * 2.5f) * 0.05f;
                        l.xRot = 0.5f + sin(age * 3.1f) * 0.06f;
                    } else {
                        // clavada hacia delante y abajo
                        l.zRot = -sx * 0.35f;
                        l.xRot = -1.45f;
                    }
                    continue;
                }
                l.visible = shown;
                if (!shown) continue;
                float phase = walk * 0.6f + k * 1.1f + (i % 2) * (float) Math.PI;
                l.xRot = sin(phase) * 0.22f * speed + sin(age * 0.2f + i) * 0.03f;
                l.getChild("xshin" + i).xRot = -Math.max(0, cos(phase)) * 0.2f * speed;
            }
        }
    }

    /** Nodo: late, las raíces se tensan y el ojo te sigue. */
    static final class Nodo extends ParasiteModel {
        Nodo(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var core = root.getChild("core");
            float pulse = 1 + sin(age * 0.12f) * 0.05f;
            core.xScale = core.zScale = pulse;
            core.yScale = 2 - pulse;
            var heart = core.getChild("heart");
            float beat = 1 + Math.max(0, sin(age * 0.35f)) * 0.15f + Math.max(0, sin(age * 0.35f - 0.7f)) * 0.08f;
            heart.xScale = heart.yScale = heart.zScale = beat;
            var eye = heart.getChild("eye");
            eye.yRot = Math.max(-1.2f, Math.min(1.2f, rad(s.lookYaw)));
            eye.xRot = Math.max(-0.8f, Math.min(0.8f, rad(s.lookPitch)));
            var pupil = eye.getChild("pupil");
            float blink = (age % 90) < 4 ? 0.1f : 1;
            pupil.yScale = blink;
            for (int i = 0; i < 8; i++) {
                var r = core.getChild("root" + i);
                r.xRot = 0.25f + Math.max(0, sin(age * 0.35f - i * 0.3f)) * 0.08f;
                r.getChild("roottip" + i).xRot = 0.5f + sin(age * 0.05f + i) * 0.1f;
            }
            for (int i = 0; i < 6; i++) {
                var t = core.getChild("tendril" + i);
                t.yRot = sin(age * 0.05f + i) * 0.3f;
                t.getChild("tip" + i).xRot = 0.3f + sin(age * 0.09f + i * 1.3f) * 0.5f;
            }
        }
    }

    /** Alado: alas rotas que baten, vísceras que cuelgan y se balancean. */
    static final class Alado extends ParasiteModel {
        Alado(ModelPart root) { super(root); }
        @Override void animate(ParasiteRenderState s, float walk, float speed, float age) {
            var body = root.getChild("body");
            body.y = 16 + sin(age * 0.2f) * 1.5f;
            body.xRot = rad(s.xRot) * 0.5f;
            float flap = sin(age * 0.7f) * 0.7f;
            var wl = body.getChild("wing_l");
            var wr = body.getChild("wing_r");
            wl.zRot = flap; wr.zRot = -flap;
            wl.getChild("tip_l").zRot = flap * 0.6f;
            wr.getChild("tip_r").zRot = -flap * 0.6f;
            var head = body.getChild("head");
            head.yRot = rad(s.yRot) * 0.5f + Twitch.jerk(s, age) * 0.6f;
            head.getChild("jaw").xRot = s.aggressive ? 0.4f + 0.3f * Math.abs(sin(age * 0.6f)) : 0.15f;
            var tail = body.getChild("tail");
            tail.xRot = sin(age * 0.15f) * 0.2f;
            tail.getChild("stinger").xRot = 0.4f + (s.aggressive ? 0.6f : 0);
            for (int g = 0; g < 2; g++) {
                ModelPart p = body.getChild("gut" + g + "_0");
                for (int k = 0; k < 3; k++) {
                    if (k > 0) p = p.getChild("gut" + g + "_" + k);
                    p.xRot = sin(age * 0.2f + g + k * 0.7f) * 0.3f - rad(s.xRot) * 0.3f;
                    p.zRot = cos(age * 0.17f + g * 2 + k) * 0.25f;
                }
            }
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

    /** Reina: el saco de huevos late, tres cabezas que muerden por su cuenta y larvas que reptan por el abdomen. */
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
            var hl = thorax.getChild("head_l");
            var hr = thorax.getChild("head_r");
            hl.yRot = 0.5f + sin(age * 0.07f) * 0.4f + Twitch.jerk(s, age) * 0.5f;
            hr.yRot = -0.5f + sin(age * 0.06f + 2) * 0.4f;
            hl.getChild("jaw_l").xRot = 0.2f + Math.abs(sin(age * 0.33f)) * 0.5f;
            hr.getChild("jaw_r").xRot = 0.2f + Math.abs(sin(age * 0.29f + 1)) * 0.5f;
            var abdomen = root.getChild("abdomen");
            abdomen.xRot = sin(age * 0.05f) * 0.05f;
            float swell = 1 + sin(age * 0.1f) * 0.04f;
            abdomen.xScale = abdomen.zScale = swell;
            var sac = abdomen.getChild("sac");
            float pulse = 1 + sin(age * 0.2f) * 0.1f;
            sac.xScale = sac.yScale = sac.zScale = pulse;
            for (int i = 0; i < 8; i++) {
                var egg = abdomen.getChild("egg" + i);
                float e = 1 + Math.max(0, sin(age * 0.25f + i * 1.3f)) * 0.3f;
                egg.xScale = egg.yScale = egg.zScale = e;
            }
            for (int i = 0; i < 4; i++) {
                var l = abdomen.getChild("larva" + i);
                float t = ((age * 0.05f + i * 0.25f) % 1f);
                l.z = 2 + t * 22;
                l.x = sin(age * 0.08f + i * 1.6f) * 6;
                l.yRot = cos(age * 0.08f + i * 1.6f) * 0.6f;
                l.zScale = 1 + sin(age * 0.6f + i) * 0.2f;
            }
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
