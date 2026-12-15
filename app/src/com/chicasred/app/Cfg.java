package com.chicasred.app;

/** Config de build. build.sh cambia TEST para la versión de emulador. */
final class Cfg {
    static boolean TEST = false;
    static final String VER = "2.7.3";
    static final long AUTO_MIN_GAP = 30 * 60_000L;   // al abrir la app
    static final long MANUAL_MIN_GAP = 3 * 60_000L;  // botón 🔄
    static final int MAX_POSTS = 120;
    static final int DAILY_AUTO_CALLS = 120;         // tope de llamadas automáticas al día (las tuyas en chat no cuentan)
    static final long AI_DEADLINE_MS = 35_000L;      // tope total por respuesta (todos los proveedores)
    static final long AI_VISION_DEADLINE_MS = 75_000L;
    static final int AI_MAX_ATTEMPTS = 8;            // no probar 15 combinaciones llave×modelo
    static final long AI_MIN_ATTEMPT_MS = 4_000L;    // si queda menos, ya no se intenta otro proveedor
    static final int MEM_EVERY = 8;                  // resumen de memoria cada ~8 mensajes nuevos
    static final int POPCORN_TURNS = 8;              // 🍿 mensajes por cada vez que lo prendes
}
