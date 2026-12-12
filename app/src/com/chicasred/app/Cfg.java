package com.chicasred.app;

/** Config de build. build.sh cambia TEST para la versión de emulador. */
final class Cfg {
    static boolean TEST = false;
    static final String VER = "1.0.0";
    /** Generación automática: cada cuánto se permite (ahorra cuota gratis). */
    static final long AUTO_MIN_GAP = 30 * 60_000L;   // al abrir la app
    static final long MANUAL_MIN_GAP = 3 * 60_000L;  // botón 🔄
    static final int MAX_POSTS = 80;
}
