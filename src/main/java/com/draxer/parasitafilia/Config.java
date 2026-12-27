package com.draxer.parasitafilia;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Opciones del mod (config/parasitafilia-common.toml). */
public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue DISMEMBER = B
        .comment("Desmembramiento: espadas y hachas pueden cortar cabeza, brazos o piernas a zombis, esqueletos y aldeanos.")
        .define("desmembramiento.activado", true);
    public static final ModConfigSpec.BooleanValue DISMEMBER_NORMAL = B
        .comment("También a los mobs normales (si es false, solo a los infectados).")
        .define("desmembramiento.mobs_normales", true);
    public static final ModConfigSpec.DoubleValue DISMEMBER_CHANCE = B
        .comment("Multiplicador de la probabilidad de cortar (1.0 = normal).")
        .defineInRange("desmembramiento.probabilidad", 1.0, 0.0, 5.0);
    public static final ModConfigSpec.DoubleValue EVOLUTION_SPEED = B
        .comment("Multiplicador de los puntos de evolución que ganan los parásitos (1.0 = normal).")
        .defineInRange("evolucion.velocidad", 1.0, 0.0, 20.0);
    public static final ModConfigSpec.BooleanValue ZONES = B
        .comment("Evolución por zonas: cada región tiene su fase; las zonas fuertes absorben a las vecinas y buscan unirse a otras.",
            "Si es false, la evolución es global para todo el mundo.")
        .define("evolucion.por_zonas", true);
    public static final ModConfigSpec.IntValue ZONE_CHUNKS = B
        .comment("Tamaño de cada zona en chunks (16 = 256×256 bloques). Cambiarlo en un mundo existente reordena las zonas.")
        .defineInRange("evolucion.tamano_zona", 16, 4, 64);
    public static final ModConfigSpec.DoubleValue ZONE_SPREAD = B
        .comment("Fuerza con la que una zona fuerte presiona y absorbe a sus vecinas (1.0 = normal).")
        .defineInRange("evolucion.presion_entre_zonas", 1.0, 0.0, 10.0);
    public static final ModConfigSpec.BooleanValue RANDOM_EVENTS = B
        .comment("Eventos aleatorios: aldeas pidiendo ayuda, caravanas de refugiados contagiados, meteoritos de esporas.")
        .define("eventos.aleatorios", true);
    public static final ModConfigSpec.BooleanValue PLAYER_CONTAGION = B
        .comment("Los jugadores contagiados pueden contagiar a otros jugadores al golpearlos o al estar muy cerca.")
        .define("contagio.entre_jugadores", true);
    public static final ModConfigSpec.BooleanValue BLOOD_MOON = B
        .comment("Luna de sangre: cada cierta cantidad de noches, más parásitos, evolución doble y mente colmena en cualquier fase.")
        .define("eventos.luna_de_sangre", true);
    public static final ModConfigSpec.IntValue BLOOD_MOON_EVERY = B
        .comment("Cada cuántas noches hay luna de sangre.")
        .defineInRange("eventos.luna_de_sangre_cada", 8, 2, 100);
    public static final ModConfigSpec.BooleanValue ACID_RAIN = B
        .comment("Lluvia ácida en zonas de fase 4+: daña sin casco de quitina, desgasta armaduras y pudre cultivos.")
        .define("eventos.lluvia_acida", true);
    public static final ModConfigSpec.BooleanValue INFECTED_BIOMES = B
        .comment("Las zonas de fase 3+ cambian de bioma de verdad (pasto, hojas, agua, cielo y niebla) y crecen agujas de carne.")
        .define("mundo.biomas_infectados", true);
    public static final ModConfigSpec.BooleanValue FOCOS = B
        .comment("Focos subterráneos: la infección nace en cuevas, convierte piedra y tierra (no menas) en biomasa y abre un canal hacia la superficie.")
        .define("focos.activados", true);
    public static final ModConfigSpec.IntValue FOCO_FIRST_DAY = B
        .comment("Día del mundo a partir del cual pueden nacer focos.")
        .defineInRange("focos.primer_dia", 2, 0, 1000);
    public static final ModConfigSpec.IntValue FOCO_MAX = B
        .comment("Máximo de focos vivos a la vez por mundo.")
        .defineInRange("focos.maximo", 3, 0, 50);
    public static final ModConfigSpec.DoubleValue FOCO_SPEED = B
        .comment("Velocidad de crecimiento subterráneo y del canal (1.0 = normal).")
        .defineInRange("focos.velocidad", 1.0, 0.0, 10.0);
    public static final ModConfigSpec.IntValue CHANNEL_MAX_RADIUS = B
        .comment("Radio máximo del canal hacia la superficie (0 = 1x1; 8 = 17 bloques de ancho).")
        .defineInRange("focos.radio_canal_maximo", 8, 0, 24);
    public static final ModConfigSpec.BooleanValue SIEGES = B
        .comment("Asedios: en fase 4+ la colmena ataca la base del jugador (donde más bloques ha colocado).")
        .define("eventos.asedios", true);
    public static final ModConfigSpec.BooleanValue HORDES = B
        .comment("Hordas migratorias entre colmenas (visibles en el mapa de infección).")
        .define("eventos.hordas", true);
    public static final ModConfigSpec.BooleanValue SPECIES_EVOLUTION = B
        .comment("Los parásitos evolucionan individualmente: primitivo → adaptado → puro.")
        .define("colmena.evolucion_por_especie", true);
    public static final ModConfigSpec.DoubleValue SPAWN_CHANCE = B
        .comment("Probabilidad (0-1) de que un intento de aparición natural de parásito se acepte.")
        .defineInRange("aparicion.probabilidad", 1.0, 0.0, 1.0);
    public static final ModConfigSpec.IntValue MAX_NEARBY = B
        .comment("Máximo de parásitos en 48 bloques para permitir nuevas apariciones naturales (rendimiento).")
        .defineInRange("aparicion.max_cercanos", 30, 1, 500);
    public static final ModConfigSpec.BooleanValue MUTATIONS = B
        .comment("Los parásitos pueden nacer con mutaciones individuales (blindado, veloz, comandante...).")
        .define("colmena.mutaciones", true);
    public static final ModConfigSpec.BooleanValue STRUCTURES = B
        .comment("Generar estructuras del mod (colmenas subterráneas, laboratorios, puestos de cuarentena) en chunks nuevos.")
        .define("mundo.estructuras", true);
    public static final ModConfigSpec.BooleanValue BIOMASS = B
        .comment("La biomasa se extiende sola (desde la fase 2).")
        .define("biomasa.extender", true);
    public static final ModConfigSpec.DoubleValue BIOMASS_SPEED = B
        .comment("Multiplicador de la velocidad de expansión de la biomasa.")
        .defineInRange("biomasa.velocidad", 1.0, 0.0, 10.0);
    public static final ModConfigSpec.BooleanValue NODES = B
        .comment("Los parásitos echan raíces y forman nodos de colmena (fase 2+).")
        .define("colmena.nodos", true);
    public static final ModConfigSpec.BooleanValue ADAPTATION = B
        .comment("Los parásitos se adaptan al tipo de daño que más reciben.")
        .define("colmena.adaptacion", true);
    public static final ModConfigSpec.BooleanValue FUSION = B
        .comment("Varios infectados juntos pueden fusionarse (fase 3+).")
        .define("colmena.fusion", true);
    public static final ModConfigSpec.BooleanValue SPORE_EVENTS = B
        .comment("Al subir de fase cae una lluvia de esporas y llega una oleada.")
        .define("colmena.eventos_de_fase", true);
    public static final ModConfigSpec.BooleanValue PLAYER_STAGES = B
        .comment("El contagio en jugadores avanza por etapas visibles (náuseas, susurros...).")
        .define("contagio.etapas_jugador", true);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> NO_INFECT = B
        .comment("Mobs que nunca se convierten al morir contagiados (ids, p. ej. \"minecraft:ender_dragon\").")
        .defineListAllowEmpty("contagio.no_infectables", List.of(), () -> "minecraft:cow", o -> o instanceof String);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> NO_DIMENSIONS = B
        .comment("Dimensiones donde los parásitos no aparecen ni convierten (p. ej. \"minecraft:the_end\").")
        .defineListAllowEmpty("dimensiones.bloqueadas", List.of(), () -> "minecraft:the_end", o -> o instanceof String);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> EXTRA_DIMENSIONS = B
        .comment("La infección solo existe en el mundo normal, en la dimensión de la colmena y en el End (solo después de que un",
            "enderman infectado lo cruce). Agrega aquí otras dimensiones donde también deba existir (p. ej. \"minecraft:the_nether\").")
        .defineListAllowEmpty("dimensiones.extra_permitidas", List.of(), () -> "minecraft:the_nether", o -> o instanceof String);

    public static final ModConfigSpec SPEC = B.build();

    /** Lee una opción con valor por defecto si la config aún no cargó. */
    static <T> T get(ModConfigSpec.ConfigValue<T> value, T fallback) {
        try { return SPEC.isLoaded() ? value.get() : fallback; } catch (Throwable t) { return fallback; }
    }

    /**
     * ¿La infección está prohibida en esta dimensión? Solo se permite en el mundo normal, la dimensión colmena,
     * el End una vez que llegó la colmena, y las dimensiones extra de la config (y nunca en las bloqueadas).
     */
    public static boolean dimensionBlocked(net.minecraft.world.level.Level level) {
        var key = level.dimension();
        String id = key.identifier().toString();
        if (get(NO_DIMENSIONS, List.<String>of()).contains(id)) return true;
        if (key.equals(net.minecraft.world.level.Level.OVERWORLD) || key.equals(Colmena.DIMENSION)) return false;
        if (key.equals(net.minecraft.world.level.Level.END)) return !EndInfeccion.infected(level.getServer());
        return !get(EXTRA_DIMENSIONS, List.<String>of()).contains(id);
    }

    private Config() {}
}
