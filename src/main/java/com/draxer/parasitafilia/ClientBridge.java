package com.draxer.parasitafilia;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Estado recibido del servidor, leído por el código de cliente (sin clases de cliente aquí). */
public final class ClientBridge {
    public static volatile int phase, trend, size;
    public static volatile boolean bloodMoon, acidRain;
    /** La colmena llegó al End: el dragón se dibuja infectado. */
    public static volatile boolean dragonInfected;
    /** id de entidad → etapa visible de contagio (0 sano, 1-5, 9 simbionte). */
    public static final Map<Integer, Integer> STAGES = new ConcurrentHashMap<>();

    static void apply(Red.Estado e) {
        phase = e.phase(); trend = e.trend(); size = e.size(); bloodMoon = e.bloodMoon(); acidRain = e.acidRain();
    }

    private ClientBridge() {}
}
