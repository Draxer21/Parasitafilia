package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.Parasitafilia;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Deformaciones grotescas para los infectados vanilla, ancladas a las piezas reales del modelo (cabeza, cuerpo, patas):
 * cada especie tiene su firma (flor de carne en la cabeza, costillas rellenas, boca en el vientre, patas de hueso...),
 * algunos individuos tienen una extremidad tomada por un tentáculo, y todo crece con la etapa evolutiva.
 * Cada pieza se envía con su propia matriz, así cada infectado anima sus crecimientos por separado.
 */
final class Deformaciones {
    static final Identifier TEXTURE = Parasitafilia.id("textures/entity/deformaciones.png");
    private static final Map<String, ModelPart> PIECES = new HashMap<>();
    private static Field childrenField, cubesField;

    enum Face { TOP, BOTTOM, FRONT, BACK, RIGHT, LEFT }

    /** Contexto de dibujo de un infectado. */
    record Ctx(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, ModelPart root,
               String source, int evo, int seed, float age, float lookYaw, float lookPitch) {}

    // ------------------------------------------------------------ piezas y anclaje

    private static ModelPart piece(String name) { return PIECES.computeIfAbsent(name, MeshesG::piece); }

    private static void draw(Ctx c, String piece) {
        c.collector.submitModelPart(piece(piece), c.pose, RenderTypes.entityCutout(TEXTURE), c.light, c.overlay, null);
    }

    @SuppressWarnings("unchecked")
    static Map<String, ModelPart> children(ModelPart p) {
        try {
            if (childrenField == null) { childrenField = ModelPart.class.getDeclaredField("children"); childrenField.setAccessible(true); }
            return (Map<String, ModelPart>) childrenField.get(p);
        } catch (Throwable t) { return Map.of(); }
    }

    /** Camino desde la raíz hasta la pieza con ese nombre (búsqueda en anchura), o null. */
    static List<ModelPart> path(ModelPart root, String name) {
        record Node(ModelPart part, List<ModelPart> path) {}
        var queue = new java.util.ArrayDeque<Node>();
        queue.add(new Node(root, List.of()));
        while (!queue.isEmpty()) {
            var n = queue.poll();
            for (var e : children(n.part).entrySet()) {
                var p = new ArrayList<>(n.path); p.add(e.getValue());
                if (e.getKey().equals(name)) return p;
                if (p.size() < 4) queue.add(new Node(e.getValue(), p));
            }
        }
        return null;
    }

    /** Caja (en píxeles, relativa al pivote) de los cubos de una pieza. */
    @SuppressWarnings("unchecked")
    static List<ModelPart.Cube> cubes(ModelPart part) {
        try {
            if (cubesField == null) { cubesField = ModelPart.class.getDeclaredField("cubes"); cubesField.setAccessible(true); }
            return (List<ModelPart.Cube>) cubesField.get(part);
        } catch (Throwable t) { return List.of(); }
    }

    static void stump(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, String piece) {
        collector.submitModelPart(piece(piece), pose, RenderTypes.entityCutout(TEXTURE), light, overlay, null);
    }

    static float[] bounds(ModelPart part) {
        float[] b = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        try {
            if (cubesField == null) { cubesField = ModelPart.class.getDeclaredField("cubes"); cubesField.setAccessible(true); }
            for (Object o : (List<?>) cubesField.get(part)) {
                var cube = (ModelPart.Cube) o;
                b[0] = Math.min(b[0], cube.minX); b[1] = Math.min(b[1], cube.minY); b[2] = Math.min(b[2], cube.minZ);
                b[3] = Math.max(b[3], cube.maxX); b[4] = Math.max(b[4], cube.maxY); b[5] = Math.max(b[5], cube.maxZ);
            }
        } catch (Throwable ignored) {}
        if (b[0] == Float.MAX_VALUE) return new float[]{-2, -2, -2, 2, 2, 2};
        return b;
    }

    /** Lleva la pose a un punto de la superficie de la pieza, con el eje "hacia arriba" de las piezas (-y) apuntando hacia fuera. */
    private static boolean anchor(Ctx c, String partName, Face face, float u, float v) {
        var p = path(c.root, partName);
        if (p == null) return false;
        for (var part : p) if (!part.visible) return false;   // miembro cortado: sus deformaciones se van con él
        c.root.translateAndRotate(c.pose);
        for (var part : p) part.translateAndRotate(c.pose);
        float[] b = bounds(p.get(p.size() - 1));
        float x, y, z;
        float in = 0.4f;
        switch (face) {
            case TOP -> { x = lerp(b[0], b[3], u); y = b[1] + in; z = lerp(b[2], b[5], v); }
            case BOTTOM -> { x = lerp(b[0], b[3], u); y = b[4] - in; z = lerp(b[2], b[5], v); }
            case FRONT -> { x = lerp(b[0], b[3], u); y = lerp(b[1], b[4], v); z = b[2] + in; }
            case BACK -> { x = lerp(b[0], b[3], u); y = lerp(b[1], b[4], v); z = b[5] - in; }
            case RIGHT -> { x = b[0] + in; y = lerp(b[1], b[4], v); z = lerp(b[2], b[5], u); }
            default -> { x = b[3] - in; y = lerp(b[1], b[4], v); z = lerp(b[2], b[5], u); }
        }
        c.pose.translate(x / 16f, y / 16f, z / 16f);
        switch (face) {
            case BOTTOM -> c.pose.mulPose(Axis.XP.rotationDegrees(180));
            case FRONT -> c.pose.mulPose(Axis.XP.rotationDegrees(90));
            case BACK -> c.pose.mulPose(Axis.XP.rotationDegrees(-90));
            case RIGHT -> c.pose.mulPose(Axis.ZP.rotationDegrees(-90));
            case LEFT -> c.pose.mulPose(Axis.ZP.rotationDegrees(90));
            default -> {}
        }
        return true;
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    private static float sin(float x) { return (float) Math.sin(x); }

    private static boolean has(Ctx c, String part) { return path(c.root, part) != null; }

    // ------------------------------------------------------------ crecimientos animados

    private static void tumor(Ctx c, String part, Face f, float u, float v, float size, int i) {
        c.pose.pushPose();
        if (anchor(c, part, f, u, v)) {
            float s = size * (1 + 0.16f * Math.max(0, sin(c.age * 0.3f + i * 1.7f)));
            c.pose.scale(s, s, s);
            draw(c, i % 2 == 0 ? "tumor" : "tumor_s");
        }
        c.pose.popPose();
    }

    private static void tentacle(Ctx c, String part, Face f, float u, float v, float size, int i, int segments) {
        c.pose.pushPose();
        if (anchor(c, part, f, u, v)) {
            c.pose.scale(size, size, size);
            String[] seg = {"tent_a", "tent_b", "tent_c"};
            float[] len = {6, 5, 4};
            for (int k = 0; k < Math.min(3, segments); k++) {
                c.pose.mulPose(Axis.ZP.rotation(sin(c.age * 0.12f + i * 2.1f + k * 0.9f) * 0.35f));
                c.pose.mulPose(Axis.XP.rotation(0.25f + sin(c.age * 0.15f + i + k * 1.3f) * 0.3f));
                draw(c, seg[k]);
                c.pose.translate(0, -len[k] / 16f, 0);
            }
        }
        c.pose.popPose();
    }

    private static void spikes(Ctx c, String part, Face f, int n, float size, Random r) {
        for (int i = 0; i < n; i++) {
            c.pose.pushPose();
            if (anchor(c, part, f, 0.2f + 0.6f * r.nextFloat(), 0.2f + 0.6f * r.nextFloat())) {
                c.pose.mulPose(Axis.XP.rotation((r.nextFloat() - 0.5f) * 0.8f));
                c.pose.mulPose(Axis.ZP.rotation((r.nextFloat() - 0.5f) * 0.8f));
                float s = size * (0.7f + r.nextFloat() * 0.6f);
                c.pose.scale(s, s, s);
                draw(c, "spike");
            }
            c.pose.popPose();
        }
    }

    /** Racimo de ojos que gira hacia el jugador. */
    private static void eyes(Ctx c, String part, Face f, float u, float v, float size) {
        for (int i = 0; i < 3; i++) {
            c.pose.pushPose();
            if (anchor(c, part, f, u + (i - 1) * 0.12f, v + (i == 1 ? -0.1f : 0.05f))) {
                c.pose.mulPose(Axis.XP.rotationDegrees(-90));   // mirar hacia fuera de la cara
                c.pose.mulPose(Axis.YP.rotationDegrees(Math.max(-60, Math.min(60, -c.lookYaw))));
                c.pose.mulPose(Axis.XP.rotationDegrees(Math.max(-40, Math.min(40, c.lookPitch))));
                float s = size * (i == 1 ? 1.2f : 0.8f);
                c.pose.scale(s, s, s);
                draw(c, "eye");
            }
            c.pose.popPose();
        }
    }

    /** Flor de carne: la cabeza se abre en pétalos que respiran, con tentáculos dentro. */
    private static void flower(Ctx c, String part, int petals, float size) {
        float open = 0.35f + 0.45f * (0.5f + 0.5f * sin(c.age * 0.07f));
        for (int i = 0; i < petals; i++) {
            c.pose.pushPose();
            if (anchor(c, part, Face.TOP, 0.5f, 0.5f)) {
                c.pose.mulPose(Axis.YP.rotationDegrees(i * 360f / petals));
                c.pose.translate(0, 0, -2.2f / 16f * size);
                c.pose.mulPose(Axis.XP.rotation(-open));
                c.pose.scale(size, size, size);
                draw(c, "petal");
            }
            c.pose.popPose();
        }
        tentacle(c, part, Face.TOP, 0.5f, 0.5f, size * 0.6f, 7, 2);
        tentacle(c, part, Face.TOP, 0.4f, 0.6f, size * 0.5f, 8, 2);
    }

    /** Boca dentada que se abre (en la cara indicada). */
    private static void mouth(Ctx c, String part, Face f, float u, float v, float size) {
        float open = 0.2f + 0.45f * Math.abs(sin(c.age * 0.13f));
        c.pose.pushPose();
        if (anchor(c, part, f, u, v)) {
            c.pose.scale(size, size, size);
            draw(c, "cavity");
            c.pose.pushPose(); c.pose.mulPose(Axis.XP.rotation(-open)); draw(c, "jaw"); c.pose.popPose();
            c.pose.pushPose(); c.pose.mulPose(Axis.ZP.rotationDegrees(180)); c.pose.mulPose(Axis.XP.rotation(-open)); draw(c, "jaw"); c.pose.popPose();
        }
        c.pose.popPose();
    }

    /** Costillas con carne latiendo dentro. */
    private static void ribcage(Ctx c, String part, float size) {
        c.pose.pushPose();
        if (anchor(c, part, Face.FRONT, 0.5f, 0.45f)) {
            float s = size * (1 + 0.08f * sin(c.age * 0.2f));
            c.pose.pushPose(); c.pose.scale(s, s, s); draw(c, "fill"); c.pose.popPose();
            for (int i = 0; i < 4; i++) {
                c.pose.pushPose();
                c.pose.translate(0, (-3 + i * 1.8f) / 16f * size, 0.3f / 16f);
                c.pose.scale(size, size, size);
                draw(c, "rib");
                c.pose.popPose();
            }
        }
        c.pose.popPose();
    }

    /** Patas extra de hueso que se mueven solas. */
    private static void boneLegs(Ctx c, String part, int n, float size) {
        for (int i = 0; i < n; i++) {
            Face f = i % 2 == 0 ? Face.RIGHT : Face.LEFT;
            c.pose.pushPose();
            if (anchor(c, part, f, 0.25f + 0.5f * (i / 2) / Math.max(1, n / 2 - 1), 0.5f)) {
                c.pose.mulPose(Axis.XP.rotation(sin(c.age * 0.4f + i * 1.3f) * 0.5f));
                c.pose.mulPose(Axis.ZP.rotationDegrees(180 - 35));
                c.pose.scale(size, size, size);
                draw(c, "bone_leg");
                c.pose.translate(0, 7 / 16f, 0);
                c.pose.mulPose(Axis.ZP.rotationDegrees(-70));
                draw(c, "bone_leg");
            }
            c.pose.popPose();
        }
    }

    /** Cuello estirado que se balancea, con ojos en la punta. */
    private static void neck(Ctx c, String part, float size) {
        c.pose.pushPose();
        if (anchor(c, part, Face.TOP, 0.5f, 0.5f)) {
            c.pose.scale(size, size, size);
            for (int k = 0; k < 3; k++) {
                c.pose.mulPose(Axis.ZP.rotation(sin(c.age * 0.1f + k) * 0.25f));
                draw(c, "neck");
                c.pose.translate(0, -6 / 16f, 0);
            }
            c.pose.mulPose(Axis.XP.rotationDegrees(-90));
            draw(c, "eye");
        }
        c.pose.popPose();
    }

    /** Extremidad tomada: vaina de carne y un tentáculo que sale por la punta. */
    private static void takenLimb(Ctx c, String limb, float size, int i) {
        c.pose.pushPose();
        if (anchor(c, limb, Face.BOTTOM, 0.5f, 0.5f)) {
            // La vaina cubre los últimos píxeles de la extremidad y asoma un poco por la punta
            c.pose.translate(0, 5 / 16f * size, 0);
            float pulse = 1 + 0.05f * sin(c.age * 0.25f + i);
            c.pose.scale(size * pulse, size, size * pulse);
            draw(c, "sheath");
        }
        c.pose.popPose();
        tentacle(c, limb, Face.BOTTOM, 0.5f, 0.5f, size * 1.1f, 20 + i, 3);
    }

    // ------------------------------------------------------------ firmas por especie

    private static final String[] LIMBS = {"right_arm", "left_arm", "right_leg", "left_leg",
        "right_front_leg", "left_front_leg", "right_hind_leg", "left_hind_leg"};

    static void submit(Ctx c) {
        var r = new Random(c.seed * 31L + 7);
        String head = has(c, "head") ? "head" : null;
        String body = has(c, "body") ? "body" : has(c, "body0") ? "body0" : has(c, "upper_body") ? "upper_body" : null;
        if (body == null && head == null) return;
        String main = body != null ? body : head;
        float scale = 1f;

        // Etapa 0 (primitivo): uno o dos tumores
        tumor(c, main, Face.TOP, 0.3f + r.nextFloat() * 0.4f, 0.3f + r.nextFloat() * 0.4f, 0.8f * scale, 0);
        if (r.nextBoolean()) tumor(c, main, r.nextBoolean() ? Face.LEFT : Face.RIGHT, 0.5f, 0.4f, 0.6f, 1);

        // Firma de la especie (siempre; se vuelve más marcada con la etapa)
        float sig = 0.8f + c.evo * 0.25f;
        String s = c.source;
        switch (s) {
            case "villager", "zombie_villager", "pillager", "vindicator", "evoker", "illusioner", "witch", "wandering_trader" -> {
                if (head != null) flower(c, head, 5, sig);
            }
            case "creeper" -> { if (head != null) flower(c, head, 4, sig * 1.2f); }
            case "skeleton", "stray", "bogged", "wither_skeleton", "parched" -> {
                if (body != null) ribcage(c, body, sig * 0.9f);
                if (head != null) tentacle(c, head, Face.TOP, 0.5f, 0.5f, 0.6f * sig, 3, 2);
            }
            case "spider", "cave_spider" -> {
                boneLegs(c, has(c, "body1") ? "body1" : main, 4, sig);
                if (head != null) eyes(c, head, Face.FRONT, 0.5f, 0.3f, 0.7f);
            }
            case "cow", "mooshroom", "pig", "sheep", "goat", "llama", "trader_llama", "horse", "donkey", "mule", "camel", "hoglin", "zoglin", "sniffer" -> {
                if (body != null) mouth(c, body, Face.BOTTOM, 0.5f, 0.5f, sig);
            }
            case "chicken", "parrot" -> { if (head != null) neck(c, head, 0.6f * sig); }
            case "wolf", "fox", "cat", "ocelot", "panda", "polar_bear" -> {
                if (head != null) mouth(c, head, Face.FRONT, 0.5f, 0.8f, 0.7f * sig);
                if (body != null) spikes(c, body, Face.TOP, 3, 0.9f, r);
            }
            case "asimilado" -> {
                if (body != null) ribcage(c, body, 0.8f);
                if (head != null) { mouth(c, head, Face.FRONT, 0.7f, 0.75f, 0.6f); eyes(c, head, Face.FRONT, 0.3f, 0.35f, 0.5f); }
                takenLimb(c, "left_arm", 1.0f, 1);
            }
            default -> {
                if (head != null && has(c, "right_arm")) tentacle(c, head, Face.TOP, 0.5f, 0.5f, 0.8f * sig, 2, 3);
                else if (body != null) spikes(c, body, Face.TOP, 3, sig, r);
            }
        }

        // Extremidad tomada por un tentáculo (uno de cada tres individuos; nunca a los asimilados, que ya la tienen)
        if (!s.equals("asimilado") && Math.floorMod(c.seed, 3) == 0) {
            List<String> limbs = new ArrayList<>();
            for (String l : LIMBS) if (has(c, l)) limbs.add(l);
            if (!limbs.isEmpty()) takenLimb(c, limbs.get(Math.floorMod(c.seed / 3, limbs.size())), 0.9f, 0);
        }

        // Etapa 1 (adaptado): ojos que siguen y más protuberancias
        if (c.evo >= 1) {
            eyes(c, main, Face.LEFT, 0.5f, 0.35f, 0.6f);
            tumor(c, main, Face.BACK, 0.5f, 0.5f, 0.9f, 2);
            if (body != null) spikes(c, body, Face.TOP, 2, 0.8f, r);
        }
        // Etapa 2 (puro): irreconocible, lleno de tentáculos, púas y bocas
        if (c.evo >= 2) {
            for (int i = 0; i < 3; i++) tentacle(c, main, Face.TOP, 0.25f + i * 0.25f, 0.6f, 1.0f, 10 + i, 3);
            if (body != null) spikes(c, body, Face.BACK, 4, 1.1f, r);
            mouth(c, main, Face.RIGHT, 0.5f, 0.5f, 0.6f);
            tumor(c, main, Face.FRONT, 0.4f, 0.3f, 1.1f, 3);
        }
    }

    /** Fallback para el doble del asimilado y jugadores: arma un contexto y dibuja. */
    static void submit(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, Model<?> model,
                       String source, int evo, int seed, float age, float lookYaw, float lookPitch) {
        submit(new Ctx(pose, collector, light, overlay, model.root(), source, evo, seed, age, lookYaw, lookPitch));
    }

    private Deformaciones() {}
}
