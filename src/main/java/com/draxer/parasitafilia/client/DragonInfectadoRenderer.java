package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.ClientBridge;
import com.draxer.parasitafilia.Parasitafilia;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Envuelve el renderizador vanilla del Ender Dragon: lo dibuja igual y, si la colmena llegó al End,
 * vuelve a enviar el modelo del dragón con una capa de biomasa, venas y pústulas encima.
 * La segunda pasada se engancha interceptando el envío del modelo (así no hay que copiar las
 * transformaciones de vuelo del dragón).
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class DragonInfectadoRenderer extends EntityRenderer {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static final Identifier SKIN = Parasitafilia.id("textures/entity/dragon_infectado.png");
    private static final Identifier VEINS = Parasitafilia.id("textures/entity/dragon_infectado_venas.png");
    private static boolean reported;
    /** Lo activa el renderizador de los infectados mientras dibuja el dragón de su jefe Dragón del End infectado. */
    public static boolean force;
    private final EntityRenderer vanilla;
    private static final Identifier HYDRA_SKIN = Parasitafilia.id("textures/entity/hydra.png");
    private static final Identifier HYDRA_OVERLAY = Parasitafilia.id("textures/entity/hydra_capa.png");
    private static HydraModel hydraModel;
    private static Identifier lastBody;
    /** Texturas vanilla del dragón recoloreadas en tiempo de ejecución (morado y rojo; ojos dorados). */
    private static final Map<Identifier, Identifier> RECOLORED = new java.util.HashMap<>();

    private DragonInfectadoRenderer(EntityRendererProvider.Context ctx, EntityRenderer vanilla) {
        super(ctx);
        this.vanilla = vanilla;
        this.shadowRadius = 0;
    }

    /** Registra el envoltorio sobre el proveedor vanilla del dragón. */
    private static EntityRendererProvider<?> firstOriginal;

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        EntityRendererProvider<?> original = firstOriginal;
        if (original == null) try {
            for (var f : EntityRenderers.class.getDeclaredFields())
                if (Map.class.isAssignableFrom(f.getType()) && java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    f.setAccessible(true);
                    Object v = ((Map) f.get(null)).get(net.minecraft.world.entity.EntityTypes.ENDER_DRAGON);
                    if (v instanceof EntityRendererProvider<?> p) { original = p; break; }
                }
        } catch (Throwable t) { LOG.warn("[Parasitafilia render] no pude leer el renderizador del dragón", t); }
        if (original == null) { LOG.warn("[Parasitafilia render] sin renderizador vanilla del dragón: se dibuja sin infección"); return; }
        firstOriginal = original;   // si el evento se repite, no envolvemos dos veces
        final EntityRendererProvider<?> base = original;
        event.registerEntityRenderer(net.minecraft.world.entity.EntityTypes.ENDER_DRAGON, ctx -> (EntityRenderer) new DragonInfectadoRenderer(ctx, base.create(ctx)));
        LOG.info("[Parasitafilia render] renderizador del Dragón Infectado registrado");
    }

    @Override public EntityRenderState createRenderState() { return (EntityRenderState) vanilla.createRenderState(); }

    @Override public void extractRenderState(Entity entity, EntityRenderState state, float partialTick) {
        vanilla.extractRenderState(entity, state, partialTick);
    }

    @Override public boolean shouldRender(Entity entity, Frustum frustum, double x, double y, double z) {
        return vanilla.shouldRender(entity, frustum, x, y, z);
    }

    private static int traced;
    private static final java.util.List<String> CALLS = new java.util.ArrayList<>();

    @Override public void submit(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!ClientBridge.dragonInfected && !force) {
            if (traced == 0) { traced = -1; LOG.info("[Parasitafilia render] dragon sin infeccion (bandera del servidor aun en falso)"); }
            vanilla.submit(state, pose, collector, camera);
            return;
        }
        boolean hydra = ClientBridge.hydra && !force;
        if (hydra) readFlap(state);
        int[] models = {0};
        float pulse = 0.55f + 0.45f * (float) Math.abs(Math.sin(state.ageInTicks * 0.08));
        vanilla.submit(state, pose, (SubmitNodeCollector) wrap(collector, SubmitNodeCollector.class, models, pulse, hydra), camera);
        if (traced >= 0 && traced++ == 20) LOG.info("[Parasitafilia render] dragon infectado: modelos {} llamadas {}", models[0], CALLS);
    }

    /** Proxy que reenvía todo y repite el primer modelo (el cuerpo del dragón) con nuestras capas. */
    private static Object wrap(Object real, Class<?> iface, int[] models, float pulse, boolean hydra) {
        InvocationHandler h = (proxy, m, args) -> {
            if (traced >= 0 && traced < 21 && CALLS.size() < 30) CALLS.add(m.getName() + (args == null ? 0 : args.length));
            boolean model = m.getName().startsWith("submitModel") && args != null;
            // La Hydra: el cuerpo y los ojos vanilla se dibujan con sus texturas recoloreadas
            if (model && hydra && args.length == 8 && args[3] instanceof Identifier tex) {
                try { lastBody = tex; args = args.clone(); args[3] = recolored(tex); }
                catch (Throwable t) { if (!reported) { reported = true; LOG.warn("[Parasitafilia render] recolor de la Hydra falló", t); } }
            } else if (model && hydra && args.length == 8 && args[3] != null && args[3].getClass().getName().contains("RenderType") && lastBody != null) {
                // Segunda pasada del dragón: los ojos brillantes. Los cambiamos por la versión dorada.
                try {
                    var eyes = Identifier.fromNamespaceAndPath(lastBody.getNamespace(), lastBody.getPath().replace(".png", "_eyes.png"));
                    args = args.clone();
                    args[3] = RenderTypes.eyes(recolored(eyes));
                } catch (Throwable t) { if (!reported) { reported = true; LOG.warn("[Parasitafilia render] ojos dorados fallaron", t); } }
            }
            Object out = invoke(real, m, args);
            if (model && models[0]++ == 0) {
                try {
                    if (hydra) {
                        overlay(real, m, args, RenderTypes.entityTranslucent(HYDRA_OVERLAY), 0xFFFFFFFF);
                        overlay(real, m, args, RenderTypes.entityTranslucent(VEINS), ((int) (pulse * 255) << 24) | 0xFFFFFF);
                        submitHydra(real, m, args);
                    } else {
                        overlay(real, m, args, RenderTypes.entityTranslucent(SKIN), 0xFFFFFFFF);
                        overlay(real, m, args, RenderTypes.entityTranslucent(VEINS), ((int) (pulse * 255) << 24) | 0xFFFFFF);
                    }
                } catch (Throwable t) {
                    if (!reported) { reported = true; LOG.warn("[Parasitafilia render] capa del dragón infectado falló", t); }
                }
            }
            if (out != null && m.getReturnType().isInterface() && m.getReturnType().isInstance(out) && m.getReturnType().getName().contains("SubmitNodeCollector"))
                return wrap(out, m.getReturnType(), models, pulse, hydra);
            return out;
        };
        return Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[]{iface}, h);
    }

    private static Method full;

    /** El dragón vanilla se envía con su textura (forma de 8 argumentos); lo repetimos con la forma de 10 y nuestra capa. */
    private static void overlay(Object real, Method m, Object[] args, Object renderType, int tint) throws Throwable {
        if (full == null) for (Method c : SubmitNodeCollector.class.getMethods())
            if (c.getName().equals("submitModel") && c.getParameterCount() == 10 && c.getParameterTypes()[3].getName().endsWith("RenderType")) { full = c; break; }
        if (full == null || args.length != 8) { if (CALLS.size() < 30) CALLS.add("sin-forma-10"); return; }
        Object[] call = {args[0], args[1], args[2], renderType, args[4], args[5], tint, null, args[6], args[7]};
        invoke(real, full, call);
    }

    /** Cabezas laterales y alas extra, con la misma pose y estado que el cuerpo del dragón. */
    private static void submitHydra(Object real, Method m, Object[] args) throws Throwable {
        if (hydraModel == null) hydraModel = new HydraModel(MeshesG.hydra());
        Object[] call = {hydraModel, args[1], args[2], HYDRA_SKIN, args[4], args[5], args[6], args[7]};
        invoke(real, m, call);
    }

    private static void readFlap(EntityRenderState state) {
        try {
            for (var f : state.getClass().getFields())
                if (f.getType() == float.class && f.getName().toLowerCase().contains("flap")) { HydraModel.flap = f.getFloat(state); return; }
        } catch (Throwable ignored) {}
        HydraModel.flap = -1;
    }

    /** Lee la textura vanilla, la pasa a morado/rojo intensos (o los ojos a dorado) y la registra como textura dinámica. */
    private static Identifier recolored(Identifier original) throws Throwable {
        var done = RECOLORED.get(original);
        if (done != null) return done;
        var mc = net.minecraft.client.Minecraft.getInstance();
        boolean eyes = original.getPath().contains("eyes");
        var target = Parasitafilia.id("dynamic/hydra_" + original.getPath().replace('/', '_').replace(".png", ""));
        var res = mc.getResourceManager().getResource(original);
        if (res.isEmpty()) { RECOLORED.put(original, original); return original; }
        com.mojang.blaze3d.platform.NativeImage img;
        try (var in = res.get().open()) { img = com.mojang.blaze3d.platform.NativeImage.read(in); }
        for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
            int c = img.getPixel(x, y);
            int a = c >>> 24;
            if (a == 0) continue;
            int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
            float l = (r * 0.3f + g * 0.59f + b * 0.11f) / 255f;
            int nr, ng, nb;
            if (eyes) { nr = 255; ng = (int) (170 + 70 * l); nb = (int) (30 * l); }
            else if (l > 0.42f) { float k = 0.55f + l * 0.6f; nr = (int) Math.min(255, 235 * k); ng = (int) (18 * k); nb = (int) (40 * k); }
            else { float k = 0.45f + l * 1.6f; nr = (int) Math.min(255, 120 * k); ng = (int) (14 * k); nb = (int) Math.min(255, 200 * k); }
            img.setPixel(x, y, (a << 24) | (nr << 16) | (ng << 8) | nb);
        }
        mc.getTextureManager().register(target, new net.minecraft.client.renderer.texture.DynamicTexture(() -> "parasitafilia hydra", img));
        RECOLORED.put(original, target);
        LOG.info("[Parasitafilia render] textura de la Hydra creada desde {}", original);
        return target;
    }

    private static Object invoke(Object target, Method m, Object[] args) throws Throwable {
        try { return m.invoke(target, args); }
        catch (InvocationTargetException e) { throw e.getCause(); }
    }
}
