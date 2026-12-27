package com.draxer.parasitafilia.mixin;

import com.draxer.parasitafilia.client.CortesCliente;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Todos los mobs de un tipo comparten modelo y el juego lo vuelve a posar para cada uno justo antes de dibujarlo:
 * aquí se ocultan las piezas que a ESTE mob le faltan. Alcanza también a la armadura y la ropa, que usan los mismos nombres.
 */
@Mixin(Model.class)
public abstract class ModelMixin {
    @Shadow public abstract ModelPart root();
    @Unique private int parasitafilia$hidden;

    @Inject(method = "setupAnim", at = @At("TAIL"))
    private void parasitafilia$cuts(Object state, CallbackInfo ci) {
        if (!(state instanceof EntityRenderState s)) return;
        Integer data = s.getRenderData(CortesCliente.CUTS);
        int mask = data == null ? 0 : data;
        if (mask == parasitafilia$hidden) return;
        CortesCliente.apply(root(), parasitafilia$hidden, mask);
        parasitafilia$hidden = mask;
    }
}
