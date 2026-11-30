package net.mehvahdjukaar.vista.util;

import java.util.Locale;

/** The operating system and CPU family the game is running on. */
public enum OsType {
    WINDOWS("windows"),
    MACOS("macos"),
    LINUX("linux"),
    UNKNOWN("unknown");

    private final String key;

    OsType(String key) {
        this.key = key;
    }

    public static OsType current() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) return WINDOWS;
        if (os.contains("mac") || os.contains("darwin")) return MACOS;
        if (os.contains("linux") || os.contains("unix")) return LINUX;
        return UNKNOWN;
    }

    public static boolean isArm() {
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        return arch.contains("aarch64") || arch.contains("arm");
    }

    /** Key used by the FFmpeg source table: {@code windows}, {@code macos-arm64}, ... */
    public String sourceKey() {
        return isArm() && this != UNKNOWN ? key + "-arm64" : key;
    }

    public boolean isWindows() {
        return this == WINDOWS;
    }

    public String executableName(String base) {
        return isWindows() ? base + ".exe" : base;
    }
}
