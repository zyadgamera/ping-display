package dev.zyad.pingdisplay.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.zyad.pingdisplay.PingDisplayMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Loads/saves config/pingdisplay.json and holds the active settings (or the unsaved preview while the settings screen is open). */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Settings saved = new Settings();
    private static Settings preview;

    private static final class FileData {
        int version = 2;
        Settings settings;
    }

    private ConfigManager() { }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("pingdisplay.json");
    }

    public static Settings active() { return preview != null ? preview : saved; }

    public static Settings saved() { return saved; }

    public static void setPreview(Settings s) { preview = s; }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) {
            saved = new Settings();
            save();
            return;
        }
        try (Reader r = Files.newBufferedReader(f)) {
            FileData d = GSON.fromJson(r, FileData.class);
            saved = (d != null && d.settings != null) ? d.settings.sanitize() : new Settings();
        } catch (Exception e) {
            PingDisplayMod.LOGGER.warn("Could not read pingdisplay.json, using defaults (old file kept as .broken)", e);
            try {
                Files.move(f, f.resolveSibling("pingdisplay.json.broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) { }
            saved = new Settings();
        }
        save(); // rewrites older config files in the current, smaller format
    }

    public static synchronized void save() {
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            FileData d = new FileData();
            d.settings = saved;
            Path tmp = f.resolveSibling("pingdisplay.json.tmp");
            Files.writeString(tmp, GSON.toJson(d));
            try {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            PingDisplayMod.LOGGER.error("Could not save pingdisplay.json", e);
        }
    }

    public static void commit(Settings s) {
        saved = s.copy().sanitize();
        save();
    }
}
