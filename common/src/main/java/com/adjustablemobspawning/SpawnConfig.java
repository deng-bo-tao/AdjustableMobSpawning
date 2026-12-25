package com.adjustablemobspawning;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * JSON config shared by all four loader/version builds.
 *
 * <p>The file is read from {@code config/adjustablemobspawning.json}. Saving a
 * new instance replaces the volatile current instance; the mixins read
 * {@link #get()} on every spawn decision, so changes made in the mod-menu
 * screen take effect without restarting.</p>
 */
public final class SpawnConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("AdjustableMobSpawning");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final String FILE_NAME = "adjustablemobspawning.json";

    private static volatile SpawnConfig current = new SpawnConfig();
    private static volatile Path configFile;

    public boolean enabled = true;

    /** Multiplier for natural spawn attempts (0..5). 1 = vanilla. */
    public double spawnRate = 1.0;

    /**
     * Multiplier for the number of mobs in one natural-spawn batch (0..5).
     * 1 = vanilla. Applies to the candidate's min/max group size and the
     * mob's max spawn cluster size.
     */
    public double spawnCountMultiplier = 1.0;

    /**
     * Base per-player monster cap for MobCategory.MONSTER (0..10000).
     * Vanilla uses 70. Vanilla's SpawnState turns this into
     * maxInstancesPerChunk * spawnableChunkCount / 289, so the effective cap
     * grows with the number of players (and their spawnable chunks).
     */
    public int maxMonstersPerPlayer = 70;

    /** Maximum horizontal distance from a player at which natural spawning may run (24..128). */
    public int spawnRangeBlocks = 128;

    /** Entity type ids whose natural spawn candidates are removed. */
    public List<String> disabledMobs = new ArrayList<>();

    /** Entity type ids appended to natural spawn candidates (with the weight/count below). */
    public List<String> extraMobs = new ArrayList<>();

    public int extraMobWeight = 10;
    public int extraMobMinCount = 1;
    public int extraMobMaxCount = 1;

    public static synchronized void init(Path configDir) {
        configFile = configDir.resolve(FILE_NAME);
        load();
    }

    public static SpawnConfig get() {
        return current;
    }

    public static Path getConfigFile() {
        return configFile;
    }

    public static synchronized void load() {
        if (configFile == null) {
            SpawnConfig fresh = new SpawnConfig();
            fresh.normalize();
            current = fresh;
            return;
        }

        if (!Files.exists(configFile)) {
            SpawnConfig fresh = new SpawnConfig();
            fresh.normalize();
            current = fresh;
            try {
                write(configFile, fresh);
            } catch (IOException e) {
                LOGGER.warn("[AdjustableMobSpawning] Could not write default config {}", configFile, e);
            }
            return;
        }

        try {
            SpawnConfig loaded = GSON.fromJson(Files.readString(configFile, StandardCharsets.UTF_8), SpawnConfig.class);
            if (loaded == null) {
                loaded = new SpawnConfig();
            }
            loaded.normalize();
            current = loaded;
        } catch (Exception e) {
            LOGGER.warn("[AdjustableMobSpawning] Could not read {}; using defaults", configFile, e);
            SpawnConfig fallback = new SpawnConfig();
            fallback.normalize();
            current = fallback;
        }
    }

    public static synchronized void save(SpawnConfig cfg) {
        if (cfg == null) {
            return;
        }
        cfg.normalize();
        current = cfg;
        if (configFile == null) {
            return;
        }
        try {
            write(configFile, cfg);
        } catch (IOException e) {
            LOGGER.warn("[AdjustableMobSpawning] Could not save {}", configFile, e);
        }
    }

    private static void write(Path file, SpawnConfig cfg) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, GSON.toJson(cfg), StandardCharsets.UTF_8);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    public SpawnConfig copy() {
        SpawnConfig out = new SpawnConfig();
        out.enabled = this.enabled;
        out.spawnRate = this.spawnRate;
        out.spawnCountMultiplier = this.spawnCountMultiplier;
        out.maxMonstersPerPlayer = this.maxMonstersPerPlayer;
        out.spawnRangeBlocks = this.spawnRangeBlocks;
        out.disabledMobs = new ArrayList<>(this.disabledMobs == null ? List.of() : this.disabledMobs);
        out.extraMobs = new ArrayList<>(this.extraMobs == null ? List.of() : this.extraMobs);
        out.extraMobWeight = this.extraMobWeight;
        out.extraMobMinCount = this.extraMobMinCount;
        out.extraMobMaxCount = this.extraMobMaxCount;
        out.normalize();
        return out;
    }

    public void normalize() {
        if (!Double.isFinite(spawnRate)) spawnRate = 1.0;
        if (!Double.isFinite(spawnCountMultiplier)) spawnCountMultiplier = 1.0;
        spawnRate = clamp(spawnRate, 0.0, 5.0);
        spawnCountMultiplier = clamp(spawnCountMultiplier, 0.0, 5.0);
        maxMonstersPerPlayer = Math.max(0, Math.min(10000, maxMonstersPerPlayer));
        spawnRangeBlocks = Math.max(24, Math.min(128, spawnRangeBlocks));
        extraMobWeight = Math.max(1, Math.min(1000, extraMobWeight));
        extraMobMinCount = Math.max(1, Math.min(16, extraMobMinCount));
        extraMobMaxCount = Math.max(1, Math.min(16, extraMobMaxCount));
        if (extraMobMaxCount < extraMobMinCount) {
            extraMobMaxCount = extraMobMinCount;
        }
        disabledMobs = normalizeIds(disabledMobs);
        extraMobs = normalizeIds(extraMobs);
    }

    private static List<String> normalizeIds(List<String> input) {
        if (input == null) {
            return new ArrayList<>();
        }
        LinkedHashSet<String> out = new LinkedHashSet<>();
        for (String raw : input) {
            if (raw == null) continue;
            for (String part : raw.split("[,\\n\\r]+")) {
                String id = part.trim().toLowerCase(Locale.ROOT);
                if (!id.isEmpty()) {
                    out.add(id);
                }
            }
        }
        return new ArrayList<>(out);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
