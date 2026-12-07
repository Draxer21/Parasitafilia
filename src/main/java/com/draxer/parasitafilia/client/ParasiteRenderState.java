package com.draxer.parasitafilia.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class ParasiteRenderState extends LivingEntityRenderState {
    public boolean aggressive;
    public float attack;
    public long seed;
    /** Temblor de la fusión (0..1) y valores extra para modelos especiales (capullo). */
    public float shake, pulse;
    public int mass;
    /** Levantándose tras la conversión (1 = en el suelo). */
    public float rise, bodyYaw;
    /** Hacia dónde está el jugador respecto al cuerpo (ojos que siguen). */
    public float lookYaw, lookPitch;
    public int twitchSeed;
    /** Acción especial de los infectados (1 = a punto de estallar). */
    public int action;
    /** Etapa del creeper monstruoso (0, 1 Abominación, 2 Coloso). */
    public int tier;
    /** Rasgos devorados (máscara de Rasgos). */
    public int traits;
    /** Estado del doble vanilla (Asimilado con skin de jugador). */
    public net.minecraft.client.renderer.entity.state.EntityRenderState inner;
    public java.util.List<net.minecraft.world.phys.Vec3> segments;
}
