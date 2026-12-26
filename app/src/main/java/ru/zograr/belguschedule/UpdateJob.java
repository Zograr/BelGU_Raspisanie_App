package ru.zograr.belguschedule;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** A single check or APK download. No Activity, dialog or UI callback is retained. */
final class UpdateJob<T> {
    interface Work<T> {
        T run(UpdateJob<T> request) throws Exception;
    }

    final Thread worker;
    volatile long downloaded;
    volatile long total = -1;
    volatile String status;
    volatile boolean done;
    private volatile boolean cancelled;
    private volatile HttpURLConnection connection;
    // Read on the UI thread only after done publishes the worker's result.
    T result;
    Exception error;
    File temporary;

    UpdateJob(Work<T> work) {
        worker = new Thread(() -> {
            try {
                T value = work.run(this);
                checkCancelled();
                result = value;
            } catch (Exception failure) {
                error = failure;
            } finally {
                connection = null;
                done = true;
                if (cancelled || error != null) discardTemporary();
            }
        }, "BelGU-update");
        worker.start();
    }

    HttpURLConnection connect(URL url) throws IOException {
        checkCancelled();
        HttpURLConnection next = (HttpURLConnection) url.openConnection();
        connection = next;
        checkCancelled();
        return next;
    }

    void copy(InputStream input, OutputStream output, long size) throws IOException {
        total = size;
        downloaded = 0;
        byte[] buffer = new byte[32 * 1024];
        int read;
        while ((read = input.read(buffer)) != -1) {
            checkCancelled();
            output.write(buffer, 0, read);
            downloaded += read;
        }
        checkCancelled();
        if (total >= 0 && total != downloaded) throw new IOException("APK скачан не полностью.");
    }

    void cancel() {
        cancelled = true;
        worker.interrupt();
        HttpURLConnection active = connection;
        if (active != null) new Thread(active::disconnect, "BelGU-disconnect").start();
        if (done) discardTemporary();
    }

    void checkCancelled() throws InterruptedIOException {
        if (cancelled) throw new InterruptedIOException();
    }

    private void discardTemporary() {
        if (temporary != null) temporary.delete();
    }
}
