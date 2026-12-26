package ru.zograr.belguschedule;

import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class DekanatAccountStore {
    // Serialize reads and writes across Activity recreation. Never run AndroidKeyStore on the UI thread.
    static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final DekanatSession SESSION = new DekanatSession();
    private static final String LEGACY_LOGIN = "dekanat_login";
    private static final String REMEMBER = "dekanat_remember_password";
    private static final String BLOB = "dekanat_password_blob";
    private static final String SESSION_TIME = "dekanat_session_time";
    private static final String ALIAS = "BelGUScheduleDekanatPasswordKey";
    private static final String V2 = "v2.";
    private static final String CIPHER = "AES/GCM/NoPadding";
    private final SharedPreferences prefs;

    DekanatAccountStore(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    boolean remembered() {
        return prefs.getBoolean(REMEMBER, false) && !prefs.getString(BLOB, "").isEmpty();
    }

    boolean hasStoredData() {
        return prefs.contains(LEGACY_LOGIN) || prefs.contains(BLOB);
    }

    boolean canResume() {
        return DekanatLogin.canResume(remembered(), prefs.getLong(SESSION_TIME, 0), System.currentTimeMillis());
    }

    void endSession() {
        SESSION.end(() -> prefs.edit().remove(SESSION_TIME).apply());
    }

    long sessionRevision() {
        return SESSION.revision();
    }

    void journalOpened(long revision, boolean authenticatedOrResumed) {
        SESSION.journalOpened(revision, authenticatedOrResumed, () -> {
            if (remembered()) prefs.edit().putLong(SESSION_TIME, System.currentTimeMillis()).apply();
        });
    }

    void forget() {
        prefs.edit().remove(SESSION_TIME).remove(BLOB).remove(REMEMBER).remove(LEGACY_LOGIN).apply();
    }

    DekanatLogin read() throws IOException, GeneralSecurityException {
        if (!remembered()) return null;
        String payload = prefs.getString(BLOB, "");
        boolean legacy = !payload.startsWith(V2);
        String[] parts = (legacy ? payload : payload.substring(V2.length())).split("\\.", 2);
        if (parts.length != 2) throw new IOException("Missing journal data");
        byte[] iv = Base64.decode(parts[0], Base64.NO_WRAP);
        byte[] encrypted = Base64.decode(parts[1], Base64.NO_WRAP);
        Cipher cipher = Cipher.getInstance(CIPHER);
        cipher.init(Cipher.DECRYPT_MODE, key(false), new GCMParameterSpec(128, iv));
        byte[] plain = cipher.doFinal(encrypted);
        try {
            return DekanatLogin.decode(plain, legacy ? prefs.getString(LEGACY_LOGIN, "") : null);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    void save(DekanatLogin account) throws IOException, GeneralSecurityException {
        byte[] plain = account.encodeForStorage();
        String payload;
        try {
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.ENCRYPT_MODE, key(true));
            payload = V2 + Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP)
                    + "." + Base64.encodeToString(cipher.doFinal(plain), Base64.NO_WRAP);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
        prefs.edit().remove(LEGACY_LOGIN).putString(BLOB, payload).putBoolean(REMEMBER, true).apply();
    }

    private SecretKey key(boolean create) throws IOException, GeneralSecurityException {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        KeyStore.Entry entry = store.getEntry(ALIAS, null);
        if (entry instanceof KeyStore.SecretKeyEntry) return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        if (!create || entry != null) throw new GeneralSecurityException("Missing journal key");
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }
}
