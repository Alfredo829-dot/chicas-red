package com.chicasred.app;

/** Config de build. build.sh cambia TEST para la versión de emulador. */
final class Cfg {
    static boolean TEST = false;
    static final String VER = "2.7.0";
    static final long AUTO_MIN_GAP = 30 * 60_000L;   // al abrir la app
    static final long MANUAL_MIN_GAP = 3 * 60_000L;  // botón 🔄
    static final int MAX_POSTS = 120;
    static final int DAILY_AUTO_CALLS = 120;         // tope de llamadas automáticas al día (las tuyas en chat no cuentan)
    static final int DM_FIRST_PER_DAY = 4;           // cuántas veces al día te escriben primero
    static final long DM_FIRST_GAP = 2 * 3600_000L;  // mínimo entre una y otra
    static final int MEM_EVERY = 8;                  // resumen de memoria cada ~8 mensajes nuevos
    static final int POPCORN_TURNS = 8;              // 🍿 mensajes por cada vez que lo prendes
}
