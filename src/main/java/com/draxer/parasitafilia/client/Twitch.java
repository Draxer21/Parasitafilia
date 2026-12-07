package com.draxer.parasitafilia.client;

/** Movimiento antinatural: de vez en cuando un tirón brusco, distinto para cada individuo. */
final class Twitch {
    /** -1..1 durante unos pocos ticks cada cierto tiempo; 0 el resto. */
    static float jerk(ParasiteRenderState s, float age) { return jerk(s.twitchSeed, age); }

    static float jerk(int seed, float age) {
        float period = 70 + Math.floorMod(seed * 37, 90);
        float t = (age + Math.floorMod(seed * 13, 200)) % period;
        if (t > 6) return 0;
        return (float) Math.sin(t * 3.1f) * (Math.floorMod(seed, 2) == 0 ? 1 : -1);
    }

    private Twitch() {}
}
