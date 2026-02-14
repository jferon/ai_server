package org.ruoyi.chat.support;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.concurrent.*;

/**
 * 带超时控制的 BufferedReader
 * 用于防止 readLine() 阻塞导致线程挂起
 */
public class TimeoutBufferedReader extends BufferedReader {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final long timeoutMillis;

    public TimeoutBufferedReader(Reader in, long timeoutMillis) {
        super(in);
        this.timeoutMillis = timeoutMillis;
    }

    @Override
    public String readLine() throws IOException {
        Future<String> future = executor.submit(() -> {
            try {
                return super.readLine();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        try {
            return future.get(timeoutMillis, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new IOException("Read timeout after " + timeoutMillis + "ms");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Read interrupted", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof IOException) {
                throw (IOException) cause;
            }
            throw new IOException("Read failed", cause);
        }
    }

    @Override
    public void close() throws IOException {
        try {
            super.close();
        } finally {
            executor.shutdownNow();
        }
    }
}