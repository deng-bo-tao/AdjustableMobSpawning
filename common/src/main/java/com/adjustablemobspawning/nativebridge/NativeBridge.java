package com.adjustablemobspawning.nativebridge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Loads the bundled Rust cdylib and exposes its decision functions to the
 * Java mixins. If the native library cannot be loaded, equivalent Java
 * mirrors are used so the mod stays functional on non-Windows platforms.
 */
public final class NativeBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("AdjustableMobSpawning");
    public static final int ABI_VERSION = 10000;

    private static final String RESOURCE = "/native/windows-x86_64/adjustable_mob_spawning_core.dll";
    private static final String DLL_VERSION = "1.2.2";

    private static boolean attempted;
    private static volatile boolean loaded;
    private static String error = "not attempted";

    private NativeBridge() {
    }

    public static synchronized boolean init(Path configDir) {
        if (attempted) {
            return loaded;
        }
        attempted = true;
        try {
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
            if (!os.contains("win") || !(arch.equals("amd64") || arch.equals("x86_64"))) {
                error = "unsupported platform: " + os + " / " + arch;
                LOGGER.warn("[AdjustableMobSpawning] Rust core unavailable ({}); using Java fallback", error);
                return false;
            }

            Path dir = configDir.resolve("adjustablemobspawning").resolve("native");
            Files.createDirectories(dir);
            Path dll = dir.resolve("adjustable_mob_spawning_core-" + DLL_VERSION + ".dll");

            try (InputStream in = NativeBridge.class.getResourceAsStream(RESOURCE)) {
                if (in == null) {
                    throw new IllegalStateException("missing bundled native library " + RESOURCE);
                }
                byte[] bytes = in.readAllBytes();
                if (!Files.exists(dll) || Files.size(dll) != bytes.length) {
                    Files.write(dll, bytes);
                }
            }

            System.load(dll.toAbsolutePath().toString());
            int abi = nativeInit();
            if (abi != ABI_VERSION) {
                error = "ABI mismatch: got " + abi + ", expected " + ABI_VERSION;
                LOGGER.warn("[AdjustableMobSpawning] Rust core failed ABI check: {}", error);
                return false;
            }
            loaded = true;
            error = "loaded";
            return true;
        } catch (Throwable t) {
            error = t.getClass().getSimpleName() + ": " + t.getMessage();
            LOGGER.warn("[AdjustableMobSpawning] Rust core failed to load ({}); using Java fallback", error);
            return false;
        }
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static String loadError() {
        return error;
    }

    public static int spawnAttempts(double rate, double roll) {
        if (loaded) {
            try {
                return nativeSpawnAttempts(rate, roll);
            } catch (Throwable t) {
                fail(t);
            }
        }
        return fallbackSpawnAttempts(rate, roll);
    }

    public static int scaleSpawnCount(int baseCount, double multiplier) {
        if (loaded) {
            try {
                return nativeScaleSpawnCount(baseCount, multiplier);
            } catch (Throwable t) {
                fail(t);
            }
        }
        return fallbackScaleSpawnCount(baseCount, multiplier);
    }

    public static boolean inRange(double distanceSquared, int rangeBlocks) {
        if (loaded) {
            try {
                return nativeInRange(distanceSquared, rangeBlocks);
            } catch (Throwable t) {
                fail(t);
            }
        }
        return fallbackInRange(distanceSquared, rangeBlocks);
    }

    private static void fail(Throwable t) {
        loaded = false;
        error = t.getClass().getSimpleName() + ": " + t.getMessage();
        LOGGER.warn("[AdjustableMobSpawning] Rust core call failed ({}); switching to Java fallback", error);
    }

    static int fallbackSpawnAttempts(double rate, double roll) {
        if (!Double.isFinite(rate) || rate <= 0.0) {
            return 0;
        }
        int whole = (int) Math.floor(rate);
        double fraction = rate - whole;
        return Math.max(0, Math.min(100, whole + (roll < fraction ? 1 : 0)));
    }

    static int fallbackScaleSpawnCount(int baseCount, double multiplier) {
        if (!Double.isFinite(multiplier) || multiplier <= 0.0 || baseCount <= 0) {
            return 0;
        }
        if (multiplier == 1.0) {
            return baseCount;
        }
        long scaled = Math.round(baseCount * multiplier);
        return (int) Math.max(1L, Math.min(100_000L, scaled));
    }

    static boolean fallbackInRange(double distanceSquared, int rangeBlocks) {
        return distanceSquared < (double) rangeBlocks * (double) rangeBlocks;
    }

    private static native int nativeInit();

    private static native int nativeSpawnAttempts(double rate, double roll);

    private static native int nativeScaleSpawnCount(int baseCount, double multiplier);

    private static native boolean nativeInRange(double distanceSquared, int rangeBlocks);
}
