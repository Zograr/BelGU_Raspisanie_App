package ru.zograr.belguschedule;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class UpdateJobTest {
    @Test public void acceptsStreamsWithoutLengthAndReportsBytes() throws Exception {
        byte[] source = new byte[65537];
        source[65536] = 123;
        UpdateJob<byte[]> job = new UpdateJob<>(request -> {
            ByteArrayOutputStream target = new ByteArrayOutputStream();
            request.copy(new ByteArrayInputStream(source), target, -1);
            return target.toByteArray();
        });
        job.worker.join(3000);
        assertTrue(job.done);
        assertNull(job.error);
        assertEquals(source.length, job.downloaded);
        assertArrayEquals(source, job.result);
    }

    @Test public void copyingACompletedSystemDownloadResetsProgress() throws Exception {
        UpdateJob<Long> job = new UpdateJob<>(request -> {
            request.downloaded = 32;
            request.total = 32;
            request.copy(new ByteArrayInputStream(new byte[32]), new ByteArrayOutputStream(), 32);
            return request.downloaded;
        });
        job.worker.join(3000);
        assertTrue(job.done);
        assertNull(job.error);
        assertEquals(Long.valueOf(32), job.result);
    }

    @Test public void cancellationWhileCheckingAnExistingApkPreservesIt() throws Exception {
        File cached = File.createTempFile("existing", ".apk");
        try {
            UpdateJob<File> job = new UpdateJob<>(request -> cached);
            job.worker.join(3000);
            assertTrue(job.done);
            job.cancel();
            assertTrue(cached.isFile());
        } finally {
            cached.delete();
        }
    }

    @Test public void incompleteContentIsRejectedAndRemoved() throws Exception {
        File partial = File.createTempFile("update", ".apk");
        UpdateJob<File> job = new UpdateJob<>(request -> {
            request.temporary = partial;
            request.copy(new ByteArrayInputStream(new byte[5]), new ByteArrayOutputStream(), 6);
            return partial;
        });
        job.worker.join(3000);
        assertTrue(job.done);
        assertTrue(job.error instanceof IOException);
        assertNull(job.result);
        assertFalse(partial.exists());
    }

    @Test public void lateResponseCannotReplaceANewDownloadAfterCancellation() throws Exception {
        File partial = File.createTempFile("update", ".apk");
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        UpdateJob<File> old = new UpdateJob<>(request -> {
            request.temporary = partial;
            started.countDown();
            try {
                finish.await(3, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                // Simulate a network operation returning a response after being cancelled.
            }
            return partial;
        });
        assertTrue(started.await(3, TimeUnit.SECONDS));
        old.cancel();
        finish.countDown();
        old.worker.join(3000);
        assertTrue(old.done);
        assertNull(old.result);
        assertFalse(partial.exists());
    }

    @Test public void cancellationAfterNetworkCompletionDiscardsOnlyUnpublishedFile() throws Exception {
        File partial = File.createTempFile("update", ".apk");
        UpdateJob<File> job = new UpdateJob<>(request -> {
            request.temporary = partial;
            return partial;
        });
        job.worker.join(3000);
        assertTrue(job.done);
        assertEquals(partial, job.result);
        job.cancel();
        assertFalse(partial.exists());
    }
}
