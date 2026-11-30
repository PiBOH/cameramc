package net.mehvahdjukaar.vista.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Extracts the archives the FFmpeg download can return. */
public final class ArchiveUtils {

    private ArchiveUtils() {
    }

    /** The extension of a downloaded archive, without the dot ({@code zip}, {@code tar.gz}). */
    public static String detectExtension(Path file) {
        String name = file.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        if (name.endsWith(".tar.gz") || name.endsWith(".tgz")) return "tar.gz";
        if (name.endsWith(".tar.xz") || name.endsWith(".txz")) return "tar.xz";
        if (name.endsWith(".zip")) return "zip";
        return "";
    }

    /**
     * Extracts {@code archive} into {@code target}. Supports zip and tar.gz.
     *
     * <p>tar.xz is refused on purpose: decompressing xz would need a dependency,
     * and this mod ships with Fabric Loader only.
     */
    public static void extract(Path archive, Path target) throws IOException {
        String extension = detectExtension(archive);
        Files.createDirectories(target);
        switch (extension) {
            case "zip" -> extractZip(archive, target);
            case "tar.gz" -> {
                try (InputStream in = new GZIPInputStream(Files.newInputStream(archive))) {
                    extractTar(in, target);
                }
            }
            case "tar.xz" -> throw new IOException(
                    "xz archives are not supported without an extra dependency: " + archive.getFileName());
            default -> throw new IOException("Unknown archive type: " + archive.getFileName());
        }
    }

    private static void extractZip(Path archive, Path target) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                writeEntry(target, entry.getName(), zip);
                zip.closeEntry();
            }
        }
    }

    private static void extractTar(InputStream tar, Path target) throws IOException {
        byte[] header = new byte[512];
        while (true) {
            int read = tar.readNBytes(header, 0, 512);
            if (read < 512) return;
            if (isZeroBlock(header)) return;

            String name = readString(header, 0, 100);
            long size = readOctal(header, 124, 12);
            byte type = header[156];

            if (type == '0' || type == 0) {
                writeEntry(target, name, new LimitedInputStream(tar, size));
            } else {
                skipFully(tar, size);
            }
            // entries are padded to 512 byte boundaries
            long padding = (512 - (size % 512)) % 512;
            skipFully(tar, padding);
        }
    }

    private static void writeEntry(Path target, String name, InputStream content) throws IOException {
        Path resolved = target.resolve(name).normalize();
        if (!resolved.startsWith(target)) {
            throw new IOException("Archive entry escapes the target directory: " + name);
        }
        if (name.endsWith("/") || name.endsWith("\\")) {
            Files.createDirectories(resolved);
            return;
        }
        Files.createDirectories(resolved.getParent());
        Files.copy(content, resolved, StandardCopyOption.REPLACE_EXISTING);
    }

    private static boolean isZeroBlock(byte[] block) {
        for (byte b : block) {
            if (b != 0) return false;
        }
        return true;
    }

    private static String readString(byte[] buffer, int offset, int length) {
        int end = offset;
        while (end < offset + length && buffer[end] != 0) end++;
        return new String(buffer, offset, end - offset, java.nio.charset.StandardCharsets.UTF_8);
    }

    private static long readOctal(byte[] buffer, int offset, int length) {
        String value = readString(buffer, offset, length).trim();
        return value.isEmpty() ? 0 : Long.parseLong(value, 8);
    }

    private static void skipFully(InputStream in, long count) throws IOException {
        long remaining = count;
        while (remaining > 0) {
            long skipped = in.skip(remaining);
            if (skipped <= 0) {
                if (in.read() < 0) return;
                skipped = 1;
            }
            remaining -= skipped;
        }
    }

    /** Exposes exactly {@code limit} bytes of the underlying stream. */
    private static final class LimitedInputStream extends InputStream {
        private final InputStream delegate;
        private long remaining;

        LimitedInputStream(InputStream delegate, long limit) {
            this.delegate = delegate;
            this.remaining = limit;
        }

        @Override
        public int read() throws IOException {
            if (remaining <= 0) return -1;
            int value = delegate.read();
            if (value >= 0) remaining--;
            return value;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            if (remaining <= 0) return -1;
            int read = delegate.read(buffer, offset, (int) Math.min(length, remaining));
            if (read > 0) remaining -= read;
            return read;
        }
    }
}
