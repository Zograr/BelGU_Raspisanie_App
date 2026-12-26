package ru.zograr.belguschedule;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** One native form submission. An existing web session alone cannot confirm these credentials. */
final class DekanatLogin {
    static final long SESSION_MAX_MS = 12L * 60L * 60L * 1000L;
    final String login;
    final String password;
    final boolean remember;
    private boolean submitted;
    private boolean confirmed;

    DekanatLogin(String login, String password, boolean remember) {
        this.login = login == null ? "" : login.trim();
        this.password = password == null ? "" : password;
        this.remember = remember;
    }

    static boolean canResume(boolean remembered, long lastSession, long now) {
        return remembered && lastSession > 0 && now >= lastSession && now - lastSession < SESSION_MAX_MS;
    }

    void submitted() {
        submitted = true;
    }

    boolean confirmJournal() {
        confirmed = submitted && !login.isEmpty() && !password.isEmpty();
        return confirmed;
    }

    byte[] encodeForStorage() throws IOException {
        if (!remember || !confirmed) throw new IOException("Unconfirmed journal login");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream data = new DataOutputStream(bytes)) {
            data.writeUTF(login);
            data.writeUTF(password);
        }
        return bytes.toByteArray();
    }

    static DekanatLogin decode(byte[] plain, String legacyLogin) throws IOException {
        DekanatLogin account;
        if (legacyLogin != null) {
            account = new DekanatLogin(legacyLogin, new String(plain, StandardCharsets.UTF_8), true);
        } else {
            try (DataInputStream data = new DataInputStream(new ByteArrayInputStream(plain))) {
                account = new DekanatLogin(data.readUTF(), data.readUTF(), true);
                if (data.available() != 0) throw new IOException("Invalid journal account");
            }
        }
        if (account.login.isEmpty() || account.password.isEmpty()) throw new IOException("Empty journal account");
        return account;
    }
}
