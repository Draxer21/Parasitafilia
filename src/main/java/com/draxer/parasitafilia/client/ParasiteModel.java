package com.draxer.parasitafilia.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

/** Base de modelos: utilidades trigonométricas y acceso seguro a piezas. */
abstract class ParasiteModel extends EntityModel<ParasiteRenderState> {
    protected final ModelPart root;
    ParasiteModel(ModelPart root) { super(root); this.root = root; }
    static float sin(float x) { return (float) Math.sin(x); }
    static float cos(float x) { return (float) Math.cos(x); }
    static float rad(float deg) { return deg * (float) Math.PI / 180f; }

    @Override public final void setupAnim(ParasiteRenderState state) {
        super.setupAnim(state);
        animate(state, state.walkAnimationPos, Math.min(1f, state.walkAnimationSpeed), state.ageInTicks);
    }
    abstract void animate(ParasiteRenderState s, float walk, float speed, float age);
}
