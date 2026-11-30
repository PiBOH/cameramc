package net.mehvahdjukaar.vista.util;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;

/**
 * Downloads a file over HTTPS with an optional progress callback and retries.
 * Nothing is written into place until the download completes: the caller gets a
 * partial file and moves it when it is happy.
 */
public final class FileDownloadUtils {

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    private static final int MAX_ATTEMPTS = 3;

    private FileDownloadUtils() {
    }

    @FunctionalInterface
    public interface ProgressCallback {
        void onProgress(long downloaded, long total);
    }

    @FunctionalInterface
    public interface RetryCallback {
        void onRetry(int attempt, @Nullable Exception cause);
    }

    /** Raised when the server answers with a non-2xx status. */
    public static class HttpStatusException extends IOException {
        private final int code;
        private final String url;

        public HttpStatusException(int code, String url) {
            super("HTTP " + code + " for " + url);
            this.code = code;
            this.url = url;
        }

        public int code() {
            return code;
        }

        public String url() {
            return url;
        }
    }

    public static void download(String url, Path destination, @Nullable String userAgent,
                                @Nullable ProgressCallback progress,
                                @Nullable RetryCallback retry) throws IOException, InterruptedException {
        Exception last = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                downloadOnce(url, destination, userAgent, progress);
                return;
            } catch (HttpStatusException e) {
                // a 4xx will not fix itself: do not retry, the caller reports it
                if (e.code() >= 400 && e.code() < 500) throw e;
                last = e;
            } catch (IOException e) {
                last = e;
            }
            if (retry != null) retry.onRetry(attempt, last);
        }
        throw new IOException("Download failed after " + MAX_ATTEMPTS + " attempts: " + url, last);
    }

    private static void downloadOnce(String url, Path destination, @Nullable String userAgent,
                                     @Nullable ProgressCallback progress)
            throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMinutes(10))
                .GET();
        if (userAgent != null) {
            request.header("User-Agent", userAgent);
        }

        HttpResponse<InputStream> response = CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() / 100 != 2) {
            response.body().close();
            throw new HttpStatusException(response.statusCode(), url);
        }

        long total = response.headers().firstValueAsLong("Content-Length").orElse(-1);
        Files.createDirectories(destination.getParent());

        try (InputStream in = response.body();
             OutputStream out = Files.newOutputStream(destination,
                     StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            byte[] buffer = new byte[64 * 1024];
            long downloaded = 0;
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
                downloaded += read;
                if (progress != null) progress.onProgress(downloaded, total);
            }
        }
    }
}
