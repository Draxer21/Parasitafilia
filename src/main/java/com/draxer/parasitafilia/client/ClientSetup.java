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

@EventBusSubscriber(modid = Parasitafilia.MODID, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        bind(event, ParasiteEntities.RASTRERO.get(), "rastrero", Meshes.rastrero(), Models.Rastrero::new, 1.0f, 0.4f);
        bind(event, ParasiteEntities.ASIMILADO_HUMANO.get(), "asimilado_humano", Meshes.asimiladoHumano(), Models.AsimiladoHumano::new, 1.0f, 0.5f);
        bind(event, ParasiteEntities.ASIMILADO_BESTIA.get(), "asimilado_bestia", Meshes.asimiladoBestia(), Models.AsimiladoBestia::new, 1.0f, 0.6f);
        bind(event, ParasiteEntities.ESCUPIDOR.get(), "escupidor", Meshes.escupidor(), Models.Escupidor::new, 1.0f, 0.6f);
        bind(event, ParasiteEntities.BRUTO.get(), "bruto", Meshes.bruto(), Models.Bruto::new, 1.5f, 1.1f);
        event.registerEntityRenderer(ParasiteEntities.ACIDO.get(), ThrownItemRenderer::new);
    }

    private static <T extends Parasite> void bind(EntityRenderersEvent.RegisterRenderers event, EntityType<T> type, String texture,
            ModelPart mesh, Function<ModelPart, ParasiteModel> model, float scale, float shadow) {
        Identifier skin = Parasitafilia.id("textures/entity/" + texture + ".png");
        event.registerEntityRenderer(type, ctx -> new Renderer<>(ctx, model.apply(mesh), skin, scale, shadow));
    }

    static final class Renderer<T extends Parasite> extends MobRenderer<T, ParasiteRenderState, EntityModel<ParasiteRenderState>> {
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
            state.aggressive = mob.isAggressive();
            state.attack = mob.getAttackAnim(partialTick);
            state.seed = mob.getUUID().getLeastSignificantBits();
            state.scale *= modelScale;
        }
        @Override public Identifier getTextureLocation(ParasiteRenderState state) { return skin; }
    }

    private ClientSetup() {}
}
