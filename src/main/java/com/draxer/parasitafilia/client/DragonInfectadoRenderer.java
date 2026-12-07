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
        int[] models = {0};
        float pulse = 0.55f + 0.45f * (float) Math.abs(Math.sin(state.ageInTicks * 0.08));
        vanilla.submit(state, pose, (SubmitNodeCollector) wrap(collector, SubmitNodeCollector.class, models, pulse), camera);
        if (traced >= 0 && traced++ == 20) LOG.info("[Parasitafilia render] dragon infectado: modelos {} llamadas {}", models[0], CALLS);
    }

    /** Proxy que reenvía todo y repite el primer modelo (el cuerpo del dragón) con nuestras capas. */
    private static Object wrap(Object real, Class<?> iface, int[] models, float pulse) {
        InvocationHandler h = (proxy, m, args) -> {
            if (traced >= 0 && traced < 21 && CALLS.size() < 30) CALLS.add(m.getName() + (args == null ? 0 : args.length));
            Object out = invoke(real, m, args);
            if (m.getName().startsWith("submitModel") && args != null && models[0]++ == 0) {
                try {
                    overlay(real, m, args, RenderTypes.entityTranslucent(SKIN), 0xFFFFFFFF);
                    overlay(real, m, args, RenderTypes.entityTranslucent(VEINS), ((int) (pulse * 255) << 24) | 0xFFFFFF);
                } catch (Throwable t) {
                    if (!reported) { reported = true; LOG.warn("[Parasitafilia render] capa del dragón infectado falló", t); }
                }
            }
            if (out != null && m.getReturnType().isInterface() && m.getReturnType().isInstance(out) && m.getReturnType().getName().contains("SubmitNodeCollector"))
                return wrap(out, m.getReturnType(), models, pulse);
            return out;
        };
        return Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[]{iface}, h);
    }

    private static void overlay(Object real, Method m, Object[] args, Object renderType, int tint) throws Throwable {
        Object[] copy = args.clone();
        Class<?>[] types = m.getParameterTypes();
        boolean replaced = false;
        int ints = 0;
        for (int i = 0; i < copy.length; i++) {
            if (!replaced && types[i].getName().endsWith("RenderType") && types[i].isInstance(renderType)) { copy[i] = renderType; replaced = true; }
            else if (types[i] == int.class) {
                ints++;
                if (ints == 3 && copy.length >= 10) copy[i] = tint;   // luz, overlay, tinte, ...
            }
        }
        if (replaced) invoke(real, m, copy);
        else if (traced >= 0 && CALLS.size() < 30) CALLS.add("sin-rendertype:" + java.util.Arrays.toString(types));
    }

    private static Object invoke(Object target, Method m, Object[] args) throws Throwable {
        try { return m.invoke(target, args); }
        catch (InvocationTargetException e) { throw e.getCause(); }
    }
}
