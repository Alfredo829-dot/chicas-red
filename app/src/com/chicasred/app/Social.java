package com.chicasred.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

/** Catálogos del juego: relaciones, regalos gratis, niveles de afinidad, estadísticas y veredicto de publicaciones. */
final class Social {
    /** Qué son dos chicas entre ellas. */
    static final String[] PAIR = {"mejores amigas", "hermanas", "primas", "roomies", "compañeras de trabajo", "amigas de la infancia",
            "rivales", "ex amigas (se pelearon)", "se caen mal", "frenemies (amigas pero se tiran)", "socias de negocio", "jefa y empleada",
            "vecinas", "compañeras del gym", "se conocieron en una fiesta", "comparten secretos"};
    /** Qué es cada chica para Alfredo. */
    static final String[] ME = {"amiga", "mejor amiga", "crush (le gustas)", "novia", "ex", "amiga con derechos", "fan #1",
            "rival (te tira carrilla)", "compa del barrio", "compañera de trabajo", "vecina", "admiradora secreta", "confidente", "hermana del alma"};

    static final class Gift { final String emoji, name; final int pts; Gift(String e, String n, int p) { emoji = e; name = n; pts = p; } }
    static final Gift[] GIFTS = {
            new Gift("🌹", "una rosa", 3), new Gift("💐", "un ramo de flores", 6), new Gift("☕", "un cafecito", 3), new Gift("🧋", "un boba", 4),
            new Gift("🌮", "unos tacos al pastor", 4), new Gift("🍫", "chocolates", 4), new Gift("🍕", "una pizza", 5), new Gift("🧸", "un peluche", 6),
            new Gift("🎧", "unos audífonos", 8), new Gift("💅", "una cita para uñas", 7), new Gift("💄", "un labial", 6), new Gift("🎵", "una canción dedicada", 7),
            new Gift("🎟️", "boletos para un concierto", 10), new Gift("🏍️", "una vuelta en moto", 8), new Gift("🌙", "un pedacito de luna", 12), new Gift("💍", "un anillo de juguete", 9)};

    static String level(int a) {
        if (a >= 90) return "💞 Inseparables"; if (a >= 70) return "❤️ Muy cercana"; if (a >= 50) return "💗 Cercana";
        if (a >= 30) return "😊 Buena onda"; if (a >= 15) return "🙂 Conocida"; return "👋 Recién conocida";
    }

    /** Estadísticas de una publicación de Alfredo y veredicto comparado con su promedio. */
    static void stats(Context c, JSONObject post) {
        try {
            int girls = post.optJSONArray("likes").length(), comments = post.optJSONArray("comments").length();
            int fol = Store.followers(c); java.util.Random r = new java.util.Random(post.optString("id").hashCode());
            boolean img = post.has("photo");
            double base = 40 + fol * 2.2 + girls * 35 + comments * 55 + (img ? 120 : 0);
            double luck = 0.45 + r.nextDouble() * 1.6;           // a veces pega, a veces no
            if (r.nextInt(9) == 0) luck *= 3.2;                    // golpe viral
            int reach = (int) (base * luck);
            int crowdLikes = (int) (reach * (0.04 + r.nextDouble() * 0.08));
            // promedio de alcance de las anteriores
            JSONArray a = Store.posts(c); int n = 0; long sum = 0;
            for (int i = 0; i < a.length(); i++) { JSONObject p = a.optJSONObject(i); if (p != post && "me".equals(p.optString("who")) && p.has("reach")) { sum += p.optInt("reach"); n++; } }
            double avg = n == 0 ? Math.max(200, base) : (double) sum / n, ratio = reach / avg;
            String v; int gained;
            if (ratio < 0.5) { v = "💀 Flop"; gained = -r.nextInt(3); }
            else if (ratio < 0.85) { v = "😐 Meh"; gained = r.nextInt(2); }
            else if (ratio < 1.25) { v = "👍 Normal"; gained = 1 + r.nextInt(3); }
            else if (ratio < 1.9) { v = "🔥 Pegó"; gained = 3 + r.nextInt(6); }
            else if (ratio < 3.0) { v = "🚀 Hit"; gained = 8 + r.nextInt(15); }
            else { v = "🌟 VIRAL"; gained = 25 + r.nextInt(60); }
            int old = post.optInt("gained", 0);
            post.put("reach", reach).put("crowdLikes", crowdLikes).put("verdict", v).put("gained", gained);
            Store.addCrowd(c, gained - old);
        } catch (Exception ignored) { }
    }
}
