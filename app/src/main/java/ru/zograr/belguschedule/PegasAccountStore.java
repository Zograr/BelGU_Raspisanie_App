package ru.zograr.belguschedule;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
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

/** Separate from the journal. Both fields are encrypted, never backed up or logged. */
final class PegasAccountStore {
    static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final String ALIAS = "ru.zograr.belguschedule.pegas.v1";
    private static final String CIPHER = "AES/GCM/NoPadding";
    private final AtomicFile file;

    static final class Account {
        final String username;
        final String password;

        Account(String username, String password) {
            this.username = username;
            this.password = password;
        }
    }

    PegasAccountStore(Context context) {
        file = new AtomicFile(new File(context.getNoBackupFilesDir(), "pegas-account.bin"));
    }

    boolean saved() {
        return file.getBaseFile().isFile();
    }

    private KeyStore keyStore() throws GeneralSecurityException, IOException {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        return store;
    }

    private SecretKey key(boolean create) throws GeneralSecurityException, IOException {
        SecretKey existing = (SecretKey) keyStore().getKey(ALIAS, null);
        if (existing != null) return existing;
        if (!create) throw new GeneralSecurityException("Missing device key");
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }

    Account read() throws IOException, GeneralSecurityException {
        byte[] record;
        try {
            record = file.readFully();
        } catch (FileNotFoundException missing) {
            return null;
        }
        if (record.length < 29 || record[0] != 1) throw new IOException("Unknown account format");
        Cipher cipher = Cipher.getInstance(CIPHER);
        cipher.init(Cipher.DECRYPT_MODE, key(false), new GCMParameterSpec(128, record, 1, 12));
        byte[] plain = cipher.doFinal(record, 13, record.length - 13);
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(plain))) {
            return new Account(input.readUTF(), input.readUTF());
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    void write(Account account) throws IOException, GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(CIPHER);
        cipher.init(Cipher.ENCRYPT_MODE, key(true));
        byte[] nonce = cipher.getIV();
        if (nonce.length != 12) throw new GeneralSecurityException("Unexpected IV size");
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (DataOutputStream input = new DataOutputStream(buffer)) {
            input.writeUTF(account.username);
            input.writeUTF(account.password);
        }
        byte[] plain = buffer.toByteArray();
        byte[] payload;
        try {
            payload = cipher.doFinal(plain);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
        FileOutputStream output = file.startWrite();
        try {
            output.write(1);
            output.write(nonce);
            output.write(payload);
            file.finishWrite(output);
        } catch (IOException failure) {
            file.failWrite(output);
            throw failure;
        }
    }

    void clear() throws GeneralSecurityException, IOException {
        file.delete();
        KeyStore store = keyStore();
        if (store.containsAlias(ALIAS)) store.deleteEntry(ALIAS);
    }
}
