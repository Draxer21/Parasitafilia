package com.draxer.parasitafilia.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.jspecify.annotations.Nullable;

public final class InfectedRenderState extends EntityRenderState {
    /** Estado del doble vanilla, extraído por su propio renderizador. */
    public @Nullable EntityRenderState inner;
    public float bodyRot;
    public float shake;
    public float rise;
}
