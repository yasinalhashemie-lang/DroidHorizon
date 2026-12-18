package dev.droidhorizon;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class DroidHorizonConfig {
    public boolean enabled = true;
    public int maxFakeRenderDistance = 48;   // chunks, 2..64
    public boolean disableHorizonFog = true;
    public int maxCachedChunks = 4096;       // cached (fake) chunks kept in RAM
    public boolean debugHud = true;          // small status line top-left

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile DroidHorizonConfig instance;

    public static DroidHorizonConfig get() {
        DroidHorizonConfig c = instance;
        if (c == null) {
            synchronized (DroidHorizonConfig.class) {
                if (instance == null) instance = load();
                c = instance;
            }
        }
        return c;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("droidhorizon.json");
    }

    private static DroidHorizonConfig load() {
        Path path = path();
        DroidHorizonConfig cfg = null;
        if (Files.exists(path)) {
            try (Reader r = Files.newBufferedReader(path)) {
                cfg = GSON.fromJson(r, DroidHorizonConfig.class);
            } catch (Exception e) {
                DroidHorizonClient.LOGGER.warn("Could not read droidhorizon.json, using defaults", e);
            }
        }
        if (cfg == null) cfg = new DroidHorizonConfig();
        cfg.sanitize();
        cfg.save();
        return cfg;
    }

    public void sanitize() {
        maxFakeRenderDistance = Math.max(2, Math.min(64, maxFakeRenderDistance));
        maxCachedChunks = Math.max(64, Math.min(16384, maxCachedChunks));
    }

    public void save() {
        sanitize();
        Path path = path();
        try {
            Files.createDirectories(path.getParent());
            try (Writer w = Files.newBufferedWriter(path)) {
                GSON.toJson(this, w);
            }
        } catch (Exception e) {
            DroidHorizonClient.LOGGER.warn("Could not write droidhorizon.json", e);
        }
    }
}
