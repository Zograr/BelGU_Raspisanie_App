package ru.zograr.belguschedule;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.AtomicFile;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.FileNotFoundException;
import java.io.StreamCorruptedException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;

/** All file and Android Keystore access is serialized with sign-in on DekanatAccountStore.IO. */
final class GradesCache {
    private static final String ALIAS = "BelGUScheduleGradeArchiveKey";
    private static final String SCOPE = "grades_archive_scope";
    private static final String CIPHER = "AES/GCM/NoPadding";
    private final SharedPreferences prefs;
    private final DekanatAccountStore account;
    private final Context context;

    GradesCache(Context context) {
        this.context = context.getApplicationContext();
        prefs = ScheduleDataHelper.prefs(this.context);
        account = new DekanatAccountStore(prefs);
    }

    private AtomicFile file() {
        // Resolving the directory may touch the disk. Defer it to the account I/O queue.
        return new AtomicFile(new File(context.getNoBackupFilesDir(), "grades-v1.bin"));
    }

    boolean available() {
        return account.remembered() && prefs.contains(SCOPE);
    }

    long revision() {
        return account.sessionRevision();
    }

    void clear() {
        prefs.edit().remove(SCOPE).apply();
        file().delete();
    }

    GradesArchive load(long revision, boolean offline) {
        if (revision != revision() || !available() || (!offline && !account.canResume())) return new GradesArchive();
        try {
            GradesArchive archive = readStored();
            if (archive.prune(System.currentTimeMillis())) {
                if (archive.newestFirst().isEmpty()) clear();
                else write(archive);
            }
            if (revision == revision()) return archive;
        } catch (IOException | GeneralSecurityException | RuntimeException unavailable) {
            // A locked keystore is not a request to discard the saved report.
        }
        return new GradesArchive();
    }

    /** Notification and single-week reads only update a report the user has already requested. */
    void update(String term, GradesReport week) {
        long revision = revision();
        DekanatAccountStore.IO.execute(() -> {
            GradesArchive archive = load(revision, false);
            GradesArchive.Entry saved = archive.get(term);
            if (saved == null || revision != revision()) return;
            archive.put(GradesArchive.merge(saved, term, week, Collections.emptyList(), System.currentTimeMillis()));
            try {
                write(archive);
            } catch (IOException | GeneralSecurityException | RuntimeException unavailable) {
                // Keep the previous atomic file. The journal and notifications work without a cache.
            }
        });
    }

    boolean save(long revision, GradesArchive.Entry entry) {
        if (revision != revision() || !account.canResume()) return false;
        try {
            // Never replace other terms with an empty archive after a temporary keystore failure.
            GradesArchive archive = available() ? readStored() : new GradesArchive();
            if (revision != revision() || !account.canResume()) return false;
            archive.prune(System.currentTimeMillis());
            archive.put(entry);
            write(archive);
            return true;
        } catch (IOException | GeneralSecurityException | RuntimeException unavailable) {
            return false;
        }
    }

    private GradesArchive readStored() throws IOException, GeneralSecurityException {
        try {
            return read(prefs.getString(SCOPE, ""));
        } catch (FileNotFoundException | EOFException | StreamCorruptedException | BadPaddingException damaged) {
            // Missing or damaged files can be rebuilt from the journal on the next scan.
            clear();
            return new GradesArchive();
        }
    }

    private GradesArchive read(String scope) throws IOException, GeneralSecurityException {
        try (DataInputStream input = new DataInputStream(file().openRead())) {
            int length = input.readUnsignedByte();
            if (length != 12) throw new StreamCorruptedException("Invalid journal archive");
            byte[] iv = new byte[length];
            input.readFully(iv);
            int size = input.readInt();
            if (size < 16 || size > GradesArchive.MAX_BYTES + 16) throw new StreamCorruptedException("Invalid archive length");
            byte[] sealed = new byte[size];
            input.readFully(sealed);
            if (input.read() != -1) throw new StreamCorruptedException("Unexpected trailing data");
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, JournalKeys.get(ALIAS, false), new GCMParameterSpec(128, iv));
            cipher.updateAAD(scope.getBytes(StandardCharsets.UTF_8));
            byte[] clear = cipher.doFinal(sealed);
            try {
                return GradesArchive.decode(clear);
            } finally {
                Arrays.fill(clear, (byte) 0);
            }
        }
    }

    private void write(GradesArchive archive) throws IOException, GeneralSecurityException {
        String scope = prefs.getString(SCOPE, "");
        if (scope.isEmpty()) scope = UUID.randomUUID().toString();
        Cipher cipher = Cipher.getInstance(CIPHER);
        cipher.init(Cipher.ENCRYPT_MODE, JournalKeys.get(ALIAS, true));
        cipher.updateAAD(scope.getBytes(StandardCharsets.UTF_8));
        byte[] iv = cipher.getIV();
        byte[] plain = archive.encode();
        byte[] sealed;
        try {
            sealed = cipher.doFinal(plain);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
        AtomicFile file = file();
        FileOutputStream stream = file.startWrite();
        try {
            java.io.DataOutputStream output = new java.io.DataOutputStream(stream);
            output.writeByte(iv.length);
            output.write(iv);
            output.writeInt(sealed.length);
            output.write(sealed);
            output.flush();
            file.finishWrite(stream);
        } catch (IOException | RuntimeException failure) {
            file.failWrite(stream);
            throw failure;
        }
        prefs.edit().putString(SCOPE, scope).apply();
    }
}
