package com.draxer.parasitafilia.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class ParasiteRenderState extends LivingEntityRenderState {
    public boolean aggressive;
    public float attack;
    public long seed;
    /** Temblor de la fusión (0..1) y valores extra para modelos especiales (capullo). */
    public float shake, pulse;
    public int mass;
    public java.util.List<net.minecraft.world.phys.Vec3> segments;
}
