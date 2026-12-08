package com.draxer.parasitafilia;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Estado recibido del servidor, leído por el código de cliente (sin clases de cliente aquí). */
public final class ClientBridge {
    public static volatile int phase, trend, size;
    public static volatile boolean bloodMoon, acidRain;
    /** La colmena llegó al End: el dragón se dibuja infectado. */
    public static volatile boolean dragonInfected;
    /** El dragón mutó en la Hydra de la Colmena del End. */
    public static volatile boolean hydra;
    /** Árbol del simbionte del jugador local. */
    public static volatile boolean symbiont;
    public static volatile int symEarned, symSpent, symMask, symActive = -1;
    /** Lo pone el lado cliente: abre (o refresca) el panel del simbionte. */
    public static Runnable openPanel = () -> {}, refreshPanel = () -> {};

    static void symbiont(Red.Simbionte s) {
        symbiont = s.symbiont(); symEarned = s.earned(); symSpent = s.spent(); symMask = s.mask(); symActive = s.active();
        if (s.open()) openPanel.run(); else refreshPanel.run();
    }
    /** id de entidad → etapa visible de contagio (0 sano, 1-5, 9 simbionte). */
    public static final Map<Integer, Integer> STAGES = new ConcurrentHashMap<>();

    static void apply(Red.Estado e) {
        phase = e.phase(); trend = e.trend(); size = e.size(); bloodMoon = e.bloodMoon(); acidRain = e.acidRain();
    }

    private ClientBridge() {}
}
