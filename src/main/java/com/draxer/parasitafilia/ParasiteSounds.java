package com.draxer.parasitafilia;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/** Sonidos propios de Parasitafilia (generados en tools/gen_sounds.py). */
public final class ParasiteSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Parasitafilia.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> CHIRRIDO = sound("parasito.chirrido");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRUNIDO = sound("parasito.grunido");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOLOR = sound("parasito.dolor");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUERTE = sound("parasito.muerte");
    public static final DeferredHolder<SoundEvent, SoundEvent> ESCUPITAJO = sound("parasito.escupitajo");
    public static final DeferredHolder<SoundEvent, SoundEvent> ESTALLIDO = sound("parasito.estallido");
    public static final DeferredHolder<SoundEvent, SoundEvent> LATIDO = sound("colmena.latido");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUSURRO = sound("colmena.susurro");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENTE = sound("colmena.ambiente");
    public static final DeferredHolder<SoundEvent, SoundEvent> RUGIDO_REINA = sound("reina.rugido");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSICA_CALMA = sound("musica.calma");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSICA_TENSION = sound("musica.tension");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSICA_COMBATE = sound("musica.combate");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSICA_LUNA = sound("musica.luna_sangre");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Parasitafilia.id(name)));
    }

    /** Sonido vanilla del mob original ("entity.<id>.<kind>"), o null si no existe. */
    public static @Nullable SoundEvent vanilla(String mobId, String kind) {
        var key = Identifier.withDefaultNamespace("entity." + mobId + "." + kind);
        return BuiltInRegistries.SOUND_EVENT.getOptional(key).orElse(null);
    }

    static void register(IEventBus bus) { SOUNDS.register(bus); }

    private ParasiteSounds() {}
}
