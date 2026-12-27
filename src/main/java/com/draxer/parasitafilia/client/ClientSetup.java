package com.draxer.parasitafilia.client;

import com.draxer.parasitafilia.Parasite;
import com.draxer.parasitafilia.ParasiteEntities;
import com.draxer.parasitafilia.Parasitafilia;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.context.ContextKey;
import com.draxer.parasitafilia.InfectedRoster;

@EventBusSubscriber(modid = Parasitafilia.MODID, value = Dist.CLIENT)
public final class ClientSetup {
    /** Marca en el estado de render del doble vanilla de un infectado. */
    public static final ContextKey<Boolean> INFECTED = new ContextKey<>(Parasitafilia.id("infected"));
    /** Datos para las deformaciones: especie de origen, etapa evolutiva, semilla del individuo y hacia dónde mira el jugador. */
    public static final ContextKey<String> SOURCE = new ContextKey<>(Parasitafilia.id("source"));
    public static final ContextKey<Integer> EVO = new ContextKey<>(Parasitafilia.id("evo"));
    public static final ContextKey<Integer> SEED = new ContextKey<>(Parasitafilia.id("seed"));
    public static final ContextKey<float[]> LOOK = new ContextKey<>(Parasitafilia.id("look"));

    /** Ángulos (relativos al cuerpo) hacia el jugador local: {yaw, pitch}. */
    static float[] lookAt(net.minecraft.world.entity.LivingEntity mob, float partialTick) {
        var viewer = net.minecraft.client.Minecraft.getInstance().player;
        if (viewer == null) return new float[]{0, 0};
        var eye = viewer.getEyePosition(partialTick);
        double dx = eye.x - mob.getX(), dz = eye.z - mob.getZ(), dy = eye.y - mob.getY(0.8);
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
        return new float[]{net.minecraft.util.Mth.wrapDegrees(yaw - mob.yBodyRot), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))};
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        bind(event, ParasiteEntities.RASTRERO.get(), "rastrero", MeshesG.rastrero(), Models.Rastrero::new, 1.0f, 0.4f);
        event.registerEntityRenderer(ParasiteEntities.ASIMILADO_HUMANO.get(),
            ctx -> new AsimiladoRenderer(ctx, Parasitafilia.id("textures/entity/asimilado_humano.png")));
        bind(event, ParasiteEntities.ASIMILADO_BESTIA.get(), "asimilado_bestia", Meshes.asimiladoBestia(), Models.AsimiladoBestia::new, 1.0f, 0.6f);
        bind(event, ParasiteEntities.ESCUPIDOR.get(), "escupidor", MeshesG.escupidor(), Models.Escupidor::new, 1.0f, 0.6f);
        bind(event, ParasiteEntities.BRUTO.get(), "bruto", MeshesG.bruto(), Models.Bruto::new, 1.5f, 1.1f);
        bind(event, ParasiteEntities.NODO.get(), "nodo", MeshesG.nodo(), Models.Nodo::new, 1.0f, 1.0f);
        bind(event, ParasiteEntities.ALADO.get(), "alado", MeshesG.alado(), Models.Alado::new, 1.0f, 0.5f);
        bind(event, ParasiteEntities.EMBOSCADOR.get(), "emboscador", Meshes.emboscador(), Models.Emboscador::new, 1.0f, 0.6f);
        bind(event, ParasiteEntities.EXCAVADOR.get(), "excavador", Meshes.asimiladoBestia(), Models.AsimiladoBestia::new, 1.1f, 0.6f);
        bind(event, ParasiteEntities.CARRONERO.get(), "carronero", MeshesG.escupidor(), Models.Escupidor::new, 1.0f, 0.7f);
        bind(event, ParasiteEntities.RECOLECTOR.get(), "recolector", MeshesG.rastrero(), Models.Rastrero::new, 1.15f, 0.4f);
        bind(event, ParasiteEntities.FUSIONADO.get(), "fusionado", Meshes.fusionado(), Models.Fusionado::new, 1.3f, 1.2f);
        bind(event, ParasiteEntities.REINA.get(), "reina", MeshesG.reina(), Models.Reina::new, 1.6f, 2.0f);
        bind(event, ParasiteEntities.CAPULLO.get(), "capullo_fusion", Meshes.capullo(), Models.Capullo::new, 1.0f, 0.8f);
        bind(event, ParasiteEntities.REFORMA.get(), "reforma", Meshes.capullo(), Models.Capullo::new, 1.0f, 1.0f);
        bind(event, ParasiteEntities.LEVIATAN.get(), "leviatan", Meshes.leviatan(), Models.Leviatan::new, 1.6f, 2.0f);
        bind(event, ParasiteEntities.CORAZON.get(), "corazon_colmena", Meshes.corazon(), Models.Corazon::new, 1.6f, 3.0f);
        event.registerEntityRenderer(ParasiteEntities.GUSANO.get(), GusanoRenderer::new);
        event.registerEntityRenderer(ParasiteEntities.INFECTADO_EXTERNO.get(), ctx -> new InfectedRenderer(ctx, 0.5f));
        event.registerEntityRenderer(ParasiteEntities.ACIDO.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ParasiteEntities.ESFERA.get(), ctx -> new ThrownItemRenderer<>(ctx, 3.5f, true));
        DragonInfectadoRenderer.register(event);
        event.registerEntityRenderer(ParasiteEntities.MIEMBRO.get(), CortesCliente.Renderer::new);
        com.draxer.parasitafilia.ClientBridge.cut = CortesCliente::cut;
        com.draxer.parasitafilia.ClientBridge.chunks = Trozos::burst;
        com.draxer.parasitafilia.ClientBridge.openPanel = SimbionteScreen::open;
        com.draxer.parasitafilia.ClientBridge.refreshPanel = SimbionteScreen::refresh;
        com.draxer.parasitafilia.ClientBridge.openRegulador = ReguladorScreen::open;
        com.draxer.parasitafilia.ClientBridge.refreshRegulador = ReguladorScreen::refresh;
        event.registerEntityRenderer(ParasiteEntities.BOMBA.get(), ThrownItemRenderer::new);
        ParasiteEntities.INFECTED.forEach((id, holder) -> {
            if (id.equals("creeper")) {
                bind(event, holder.get(), "creeper_monstruo", MeshesG.creeper_monstruo(), Models.CreeperMonstruo::new, 1f, 1.4f);
                return;
            }
            float shadow = Math.min(4f, holder.get().getDimensions().width() * 0.5f);
            event.registerEntityRenderer(holder.get(), ctx -> new InfectedRenderer(ctx, shadow));
        });
    }

    /** Añade la capa de infección a los renderizadores vanilla de los mobs con versión infectada. */
    /** Lo que le falta a cada mob vanilla viaja en su estado de dibujo. */
    @SubscribeEvent
    public static void cuts(net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new com.google.common.reflect.TypeToken<LivingEntityRenderer<? extends net.minecraft.world.entity.LivingEntity, net.minecraft.client.renderer.entity.state.LivingEntityRenderState, ?>>() {},
            (entity, state) -> {
                int mask = com.draxer.parasitafilia.Cortes.mask(entity);
                if (mask != 0) state.setRenderData(CortesCliente.CUTS, mask);
            });
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers event) {
        for (EntityType<?> type : event.getEntityTypes()) {
            var key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            boolean mannequin = key.getNamespace().equals("minecraft") && key.getPath().equals("mannequin");
            if (!mannequin && (!key.getNamespace().equals("minecraft") || !InfectedRoster.MOBS.containsKey(key.getPath()))) continue;
            var renderer = event.getRenderer(type);
            if (renderer instanceof LivingEntityRenderer<?, ?, ?> living) attach(living);
        }
        // Los maniquíes (dobles de jugador de los Asimilados) usan los renderizadores de jugador por tipo de modelo
        for (var skin : event.getSkins()) {
            var renderer = event.getPlayerRenderer(skin);
            if (renderer instanceof LivingEntityRenderer<?, ?, ?> living) attach(living);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void attach(LivingEntityRenderer renderer) {
        renderer.addLayer(new InfectionLayer(renderer));
    }

    private static <T extends Parasite> void bind(EntityRenderersEvent.RegisterRenderers event, EntityType<T> type, String texture,
            ModelPart mesh, Function<ModelPart, ParasiteModel> model, float scale, float shadow) {
        Identifier skin = Parasitafilia.id("textures/entity/" + texture + ".png");
        event.registerEntityRenderer(type, ctx -> new Renderer<>(ctx, model.apply(mesh), skin, scale, shadow));
    }

    /** Visor de colmena: si el jugador local lo lleva puesto, los parásitos a 40 bloques se ven con contorno rojo a través de las paredes. */
    public static int visorOutline(net.minecraft.world.entity.Entity e) {
        var p = net.minecraft.client.Minecraft.getInstance().player;
        if (p == null || !p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(com.draxer.parasitafilia.Parasitafilia.VISOR.get())) return 0;
        return p.distanceToSqr(e) < 40 * 40 ? 0xFFE02030 : 0;
    }

    static class Renderer<T extends Parasite> extends MobRenderer<T, ParasiteRenderState, EntityModel<ParasiteRenderState>> {
        private final Identifier skin;
        private final float modelScale;
        Renderer(EntityRendererProvider.Context ctx, EntityModel<ParasiteRenderState> model, Identifier skin, float scale, float shadow) {
            super(ctx, model, shadow);
            this.skin = skin;
            this.modelScale = scale;
        }
        @Override public ParasiteRenderState createRenderState() { return new ParasiteRenderState(); }
        @Override public void extractRenderState(T mob, ParasiteRenderState state, float partialTick) {
            super.extractRenderState(mob, state, partialTick);
            int visor = visorOutline(mob);
            if (visor != 0) state.outlineColor = visor;
            state.aggressive = mob.isAggressive();
            state.twitchSeed = mob.getId();
            state.action = mob instanceof com.draxer.parasitafilia.InfectedMob im ? im.action() : 0;
            state.tier = mob instanceof com.draxer.parasitafilia.InfectedMob im2 ? im2.creeperTier() : 0;
            state.traits = mob instanceof com.draxer.parasitafilia.InfectedMob im3 ? im3.creeperTraits() : 0;
            var viewer = net.minecraft.client.Minecraft.getInstance().player;
            if (viewer != null) {
                var eye = viewer.getEyePosition(partialTick);
                double dx = eye.x - mob.getX(), dz = eye.z - mob.getZ(), dy = eye.y - mob.getY(0.8);
                float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
                state.lookYaw = net.minecraft.util.Mth.wrapDegrees(yaw - mob.yBodyRot);
                state.lookPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            }
            state.attack = mob.getAttackAnim(partialTick);
            state.seed = mob.getUUID().getLeastSignificantBits();
            state.scale *= modelScale;
            if (mob instanceof com.draxer.parasitafilia.Nodo nodo) state.scale *= 0.75f + 0.25f * nodo.nodeLevel();
            float fuse = mob.fuseProgress(partialTick), birth = mob.birthProgress(partialTick);
            state.shake = Math.max(fuse, birth * 0.6f);
            state.rise = mob.riseProgress(partialTick);
            state.bodyYaw = mob.yBodyRot;
            state.scale *= (1 - 0.65f * fuse) * (1 - 0.6f * birth);
            if (mob instanceof com.draxer.parasitafilia.Reforma r) {
                state.mass = 1 + r.mass() / 2;
                state.pulse = r.progress(partialTick);
                state.scale *= 0.8f + r.mass() * 0.12f;
            }
            if (mob instanceof com.draxer.parasitafilia.CapulloFusion c) {
                state.mass = c.mass();
                state.pulse = Math.min(1f, (c.age() + partialTick) / com.draxer.parasitafilia.CapulloFusion.HATCH_TICKS);
                state.scale *= 0.8f + Math.min(6, c.mass()) * 0.2f;
            }
        }
        @Override public Identifier getTextureLocation(ParasiteRenderState state) { return skin; }

        @Override public void submit(ParasiteRenderState state, com.mojang.blaze3d.vertex.PoseStack pose,
                net.minecraft.client.renderer.SubmitNodeCollector collector, net.minecraft.client.renderer.state.level.CameraRenderState camera) {
            if (state.shake <= 0 && state.rise <= 0) { super.submit(state, pose, collector, camera); return; }
            pose.pushPose();
            Shake.rise(pose, state.bodyYaw, state.rise);
            if (state.shake > 0) Shake.apply(pose, state.ageInTicks, state.shake);
            super.submit(state, pose, collector, camera);
            pose.popPose();
        }
    }

    private ClientSetup() {}
}
