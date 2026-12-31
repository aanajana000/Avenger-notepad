package com.cartooninc.avengersnotepad.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;

/**
 * Security helper for PIN hashing (salted PBKDF2WithHmacSHA256) and
 * AES/GCM/NoPadding encryption of locked note content using Android Keystore.
 * Never stores PINs or recovery answers in plain text.
 */
public class SecurityManager {
    private static final String PREFS_NAME = "avengers_security_prefs";
    private static final String KEY_PIN_HASH = "pin_hash";
    private static final String KEY_PIN_SALT = "pin_salt";
    private static final String KEY_APP_LOCK = "app_lock_enabled";
    private static final String KEY_BIOMETRIC = "biometric_enabled";
    private static final String KEY_RECOVERY_QUESTION = "recovery_question";
    private static final String KEY_RECOVERY_HASH = "recovery_hash";
    private static final String KEY_RECOVERY_SALT = "recovery_salt";
    private static final String KEY_LOCK_TIMEOUT_SEC = "lock_timeout_sec";

    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String NOTE_KEY_ALIAS = "avengers_notepad_note_aes_key";
    private static final int PBKDF2_ITERATIONS = 12000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private static boolean sessionUnlocked = false;
    private static long lastBackgroundAtMs = 0L;
    private final SharedPreferences prefs;

    public SecurityManager(@NonNull Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public int getLockTimeoutSeconds() {
        return prefs.getInt(KEY_LOCK_TIMEOUT_SEC, 60);
    }

    public void setLockTimeoutSeconds(int seconds) {
        prefs.edit().putInt(KEY_LOCK_TIMEOUT_SEC, Math.max(0, seconds)).apply();
    }

    public static void markAppBackgrounded() {
        lastBackgroundAtMs = System.currentTimeMillis();
    }

    public boolean shouldRequireRelock() {
        if (!isAppLockEnabled()) return false;
        if (!sessionUnlocked) return true;
        if (lastBackgroundAtMs <= 0L) return false;
        long elapsedMs = System.currentTimeMillis() - lastBackgroundAtMs;
        return elapsedMs >= (getLockTimeoutSeconds() * 1000L);
    }

    public static void clearBackgroundTimer() {
        lastBackgroundAtMs = 0L;
    }

    public boolean hasPin() {
        return prefs.contains(KEY_PIN_HASH) && prefs.contains(KEY_PIN_SALT);
    }

    public boolean isAppLockEnabled() {
        return hasPin() && prefs.getBoolean(KEY_APP_LOCK, false);
    }

    public void setAppLockEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_APP_LOCK, enabled).apply();
    }

    public boolean isBiometricEnabled() {
        return prefs.getBoolean(KEY_BIOMETRIC, true);
    }

    public void setBiometricEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_BIOMETRIC, enabled).apply();
    }

    public static boolean isSessionUnlocked() {
        return sessionUnlocked;
    }

    public static void setSessionUnlocked(boolean unlocked) {
        sessionUnlocked = unlocked;
    }

    public boolean canUseBiometric(@NonNull Context context) {
        BiometricManager bm = BiometricManager.from(context);
        int result = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG
                | BiometricManager.Authenticators.BIOMETRIC_WEAK);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public boolean setPin(String pin) {
        if (!ValidationUtil.isValidPin(pin)) return false;
        byte[] salt = generateSalt();
        String hash = hashSecret(pin, salt);
        if (hash == null) return false;
        prefs.edit()
                .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(KEY_PIN_HASH, hash)
                .apply();
        return true;
    }

    public boolean verifyPin(String pin) {
        if (pin == null || !hasPin()) return false;
        String storedSalt = prefs.getString(KEY_PIN_SALT, null);
        String storedHash = prefs.getString(KEY_PIN_HASH, null);
        if (storedSalt == null || storedHash == null) return false;
        byte[] salt = Base64.decode(storedSalt, Base64.NO_WRAP);
        return verifySecretConstantTime(pin, salt, storedHash);
    }

    public void setRecoveryQA(String question, String answer) {
        if (question == null || question.trim().isEmpty() || answer == null || answer.trim().isEmpty()) {
            return;
        }
        byte[] salt = generateSalt();
        String normalized = answer.trim().toLowerCase();
        String hash = hashSecret(normalized, salt);
        if (hash == null) return;
        prefs.edit()
                .putString(KEY_RECOVERY_QUESTION, question.trim())
                .putString(KEY_RECOVERY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(KEY_RECOVERY_HASH, hash)
                .apply();
    }

    public String getRecoveryQuestion() {
        return prefs.getString(KEY_RECOVERY_QUESTION, "");
    }

    public boolean hasRecoveryQA() {
        return !getRecoveryQuestion().isEmpty()
                && prefs.contains(KEY_RECOVERY_HASH)
                && prefs.contains(KEY_RECOVERY_SALT);
    }

    public boolean verifyRecoveryAnswer(String answer) {
        if (answer == null || !hasRecoveryQA()) return false;
        String storedSalt = prefs.getString(KEY_RECOVERY_SALT, null);
        String storedHash = prefs.getString(KEY_RECOVERY_HASH, null);
        if (storedSalt == null || storedHash == null) return false;
        byte[] salt = Base64.decode(storedSalt, Base64.NO_WRAP);
        return verifySecretConstantTime(answer.trim().toLowerCase(), salt, storedHash);
    }

    public void clearAllSecurity() {
        prefs.edit().clear().apply();
        sessionUnlocked = false;
    }

    // ---- Pure static PBKDF2 helpers (also unit-testable on JVM) ----

    public static byte[] generateSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return salt;
    }

    public static byte[] deriveKeyBytes(String secret, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS);
        SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        return skf.generateSecret(spec).getEncoded();
    }

    private static String hashSecret(String secret, byte[] salt) {
        try {
            byte[] derived = deriveKeyBytes(secret, salt);
            return Base64.encodeToString(derived, Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean verifySecretConstantTime(String candidate, byte[] salt, String expectedBase64) {
        try {
            byte[] candidateBytes = deriveKeyBytes(candidate, salt);
            byte[] expectedBytes = Base64.decode(expectedBase64, Base64.NO_WRAP);
            return MessageDigest.isEqual(candidateBytes, expectedBytes);
        } catch (Exception e) {
            return false;
        }
    }

    // ---- Android Keystore AES-256-GCM encryption for locked notes ----

    private SecretKey getOrCreateNoteKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(KEYSTORE_PROVIDER);
        ks.load(null);
        if (ks.containsAlias(NOTE_KEY_ALIAS)) {
            return ((KeyStore.SecretKeyEntry) ks.getEntry(NOTE_KEY_ALIAS, null)).getSecretKey();
        }
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                NOTE_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build();
        kg.init(spec);
        return kg.generateKey();
    }

    public String encryptText(String plaintext) {
        if (plaintext == null) return "";
        if (plaintext.isEmpty()) return "";
        try {
            SecretKey key = getOrCreateNoteKey();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] iv = cipher.getIV();
            byte[] cipherBytes = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + cipherBytes.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(cipherBytes, 0, combined, iv.length, cipherBytes.length);
            return "ENC1:" + Base64.encodeToString(combined, Base64.NO_WRAP);
        } catch (Exception e) {
            return plaintext;
        }
    }

    public String decryptText(String stored) {
        if (stored == null || stored.isEmpty()) return "";
        if (!stored.startsWith("ENC1:")) return stored;
        try {
            byte[] combined = Base64.decode(stored.substring(5), Base64.NO_WRAP);
            if (combined.length <= GCM_IV_LENGTH) return "";
            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] cipherBytes = new byte[combined.length - GCM_IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH);
            System.arraycopy(combined, GCM_IV_LENGTH, cipherBytes, 0, cipherBytes.length);
            SecretKey key = getOrCreateNoteKey();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);
            byte[] plain = cipher.doFinal(cipherBytes);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    public boolean isEncryptedPayload(String value) {
        return value != null && value.startsWith("ENC1:");
    }
}
