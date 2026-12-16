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
import java.util.ArrayList;
import java.util.List;

/** Loads/saves the JSON config and holds the active (or previewed) settings. */
public final class ConfigManager {
    private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().create();
    private static final Gson COMPACT = new Gson();

    /** Incremented whenever the active settings change, so caches know to rebuild. */
    public static long rev = 0;

    private static Settings saved = new Settings();
    private static Settings preview;
    private static final List<Preset> PRESETS = new ArrayList<>();
    private static String activePreset = "";

    public static final class Preset {
        public String name;
        public Settings settings;
        public Preset() { }
        public Preset(String name, Settings settings) { this.name = name; this.settings = settings; }
    }

    private static final class FileData {
        int version = 1;
        Settings settings;
        List<Preset> presets;
        String activePreset;
    }

    private ConfigManager() { }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("pingdisplay.json");
    }

    /** Settings used for rendering: the unsaved preview while the settings screen is open, else the saved ones. */
    public static Settings active() { return preview != null ? preview : saved; }

    public static Settings saved() { return saved; }

    public static void setPreview(Settings s) {
        preview = s;
        rev++;
    }

    public static void touch() { rev++; }

    public static List<Preset> presets() { return PRESETS; }

    public static String activePreset() { return activePreset; }

    public static void load() {
        FileData data = null;
        Path f = file();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                data = PRETTY.fromJson(r, FileData.class);
            } catch (Exception e) {
                PingDisplayMod.LOGGER.warn("Could not read pingdisplay.json, using defaults (old file kept as .broken)", e);
                try {
                    Files.move(f, f.resolveSibling("pingdisplay.json.broken"), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) { }
            }
        }
        PRESETS.clear();
        if (data != null && data.settings != null) {
            saved = data.settings.sanitize();
            if (data.presets != null) {
                for (Preset p : data.presets) {
                    if (p != null && p.name != null && p.settings != null) {
                        p.settings.sanitize();
                        PRESETS.add(p);
                    }
                }
            } else {
                PRESETS.addAll(Presets.builtins());
            }
            activePreset = data.activePreset == null ? "" : data.activePreset;
        } else {
            saved = new Settings();
            PRESETS.addAll(Presets.builtins());
            activePreset = "";
            save();
        }
        rev++;
    }

    public static synchronized void save() {
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            FileData d = new FileData();
            d.settings = saved;
            d.presets = PRESETS;
            d.activePreset = activePreset;
            Path tmp = f.resolveSibling("pingdisplay.json.tmp");
            Files.writeString(tmp, PRETTY.toJson(d));
            try {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            PingDisplayMod.LOGGER.error("Could not save pingdisplay.json", e);
        }
    }

    /** Makes the given settings the saved ones and writes them to disk. */
    public static void commit(Settings s) {
        saved = s.copy();
        rev++;
        save();
    }

    public static void applyPreset(Preset p) {
        saved = p.settings.copy();
        activePreset = p.name;
        rev++;
        save();
    }

    public static boolean addPreset(String name, Settings s) {
        name = name == null ? "" : name.trim();
        if (name.isEmpty() || findPreset(name) != null) return false;
        PRESETS.add(new Preset(name, s.copy()));
        activePreset = name;
        save();
        return true;
    }

    public static boolean renamePreset(Preset p, String newName) {
        newName = newName == null ? "" : newName.trim();
        if (newName.isEmpty()) return false;
        Preset other = findPreset(newName);
        if (other != null && other != p) return false;
        if (p.name.equals(activePreset)) activePreset = newName;
        p.name = newName;
        save();
        return true;
    }

    public static void deletePreset(Preset p) {
        PRESETS.remove(p);
        if (p.name.equals(activePreset)) activePreset = "";
        save();
    }

    private static Preset findPreset(String name) {
        for (Preset p : PRESETS) {
            if (p.name.equalsIgnoreCase(name)) return p;
        }
        return null;
    }

    public static String exportString() {
        return COMPACT.toJson(saved);
    }

    /** Parses a settings JSON string (e.g. from the clipboard). Returns null if it is not valid settings JSON. */
    public static Settings parse(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            Settings s = COMPACT.fromJson(json.trim(), Settings.class);
            return s == null ? null : s.sanitize();
        } catch (Exception e) {
            return null;
        }
    }
}
