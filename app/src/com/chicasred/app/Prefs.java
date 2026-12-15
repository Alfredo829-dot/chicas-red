package com.chicasred.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Ajustes. Las llaves se cifran con AES-GCM con una clave del Android Keystore (igual que Kira 1.5.4). Nunca van en el APK. */
public final class Prefs {
    public static final int MAX_KEYS = 3;
    private static final String ALIAS = "chicasred_llaves_v1";
    private final SharedPreferences sp;

    public Prefs(Context c) { sp = c.getApplicationContext().getSharedPreferences("chicasred", Context.MODE_PRIVATE); }
    public SharedPreferences raw() { return sp; }

    private static SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore"); ks.load(null);
        if (ks.containsAlias(ALIAS)) return ((KeyStore.SecretKeyEntry) ks.getEntry(ALIAS, null)).getSecretKey();
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        kg.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
        return kg.generateKey();
    }
    static String enc(String plain) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, key());
        byte[] iv = c.getIV(), ct = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        byte[] all = new byte[iv.length + ct.length];
        System.arraycopy(iv, 0, all, 0, iv.length); System.arraycopy(ct, 0, all, iv.length, ct.length);
        return Base64.encodeToString(all, Base64.NO_WRAP);
    }
    static String dec(String b64) throws Exception {
        return new String(decBytes(Base64.decode(b64, Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }
    /** v2.7.1: mismo cifrado AES-GCM/Keystore para el estado completo (Store). IV de 12 bytes al frente. */
    static byte[] encBytes(byte[] plain) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, key());
        byte[] iv = c.getIV(), ct = c.doFinal(plain);
        byte[] all = new byte[iv.length + ct.length];
        System.arraycopy(iv, 0, all, 0, iv.length); System.arraycopy(ct, 0, all, iv.length, ct.length);
        return all;
    }
    static byte[] decBytes(byte[] all) throws Exception {
        if (all == null || all.length <= 12) throw new IllegalArgumentException("cifrado corto");
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, all, 0, 12));
        return c.doFinal(all, 12, all.length - 12);
    }
    public String secret(String name) {
        String v = sp.getString("sec_" + name, null);
        if (v == null || v.isEmpty()) return "";
        try { return dec(v); } catch (Exception e) { return ""; }
    }
    public boolean setSecret(String name, String value) {
        SharedPreferences.Editor e = sp.edit();
        if (value == null || value.trim().isEmpty()) e.remove("sec_" + name);
        else { try { e.putString("sec_" + name, enc(cleanKey(value))); } catch (Exception ex) { return false; } }
        return e.commit();
    }
    public static String mask(String k) {
        if (k == null || k.isEmpty()) return "";
        if (k.length() <= 8) return "••••";
        return k.substring(0, 4) + "••••••" + k.substring(k.length() - 4);
    }
    public static String cleanKey(String k) { return k == null ? "" : k.replaceAll("\\s+", "").replace("\"", "").replace("'", ""); }
    public static String keyName(String prov, int i) { return prov + i; }
    public List<String> keys(String prov) {
        List<String> l = new ArrayList<>();
        for (int i = 0; i < MAX_KEYS; i++) { String k = secret(keyName(prov, i)); if (!k.isEmpty()) l.add(k); }
        return l;
    }
    public boolean anyKey() { return !keys("groq").isEmpty() || !keys("gemini").isEmpty(); }

    public boolean adult() { return sp.getBoolean("adult", false); }
    public void put(String k, boolean v) { sp.edit().putBoolean(k, v).commit(); }
    public void put(String k, String v) { sp.edit().putString(k, v).commit(); }
    public void put(String k, long v) { sp.edit().putLong(k, v).commit(); }
    public String str(String k, String d) { return sp.getString(k, d); }
    public long lng(String k, long d) { return sp.getLong(k, d); }
    public boolean flag(String k, boolean d) { return sp.getBoolean(k, d); }
    public String me() { String n = sp.getString("me_name", "Alfredo"); return n == null || n.trim().isEmpty() ? "Alfredo" : n.trim(); }
}
