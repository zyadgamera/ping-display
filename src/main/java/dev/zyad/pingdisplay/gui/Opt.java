package dev.zyad.pingdisplay.gui;

import dev.zyad.pingdisplay.config.Settings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/** Describes one setting: how to read/write it on a Settings object and how the screen should show it. */
public final class Opt {
    public enum Type { BOOL, INT, ENUM, COLOR, TEXT, ACTION }

    public enum Category {
        GENERAL("General"), TAB("Tab List"), NAME_TAGS("Name Tags"), HUD("HUD"), COLORS("Colors");
        public final String label;
        Category(String label) { this.label = label; }
    }

    public final String key;
    public final Category cat;
    public final String label;
    public final String tip;
    public final Type type;
    public Function<Settings, Object> get = s -> null;
    public BiConsumer<Settings, Object> set = (s, v) -> { };
    public int min;
    public int max;
    public int step = 1;
    public String suffix = "";
    public Object[] values;
    public int maxLen = 64;
    /** Hidden options are not listed in the settings screen (the HUD editor edits them), but still take part in undo/reset. */
    public boolean hidden;
    public Consumer<SettingsScreen> action;

    private Opt(String key, Category cat, String label, String tip, Type type) {
        this.key = key;
        this.cat = cat;
        this.label = label;
        this.tip = tip;
        this.type = type;
    }

    public Opt hid() { this.hidden = true; return this; }

    public Opt maxLen(int n) { this.maxLen = n; return this; }

    public Opt range(int min, int max, int step, String suffix) {
        this.min = min;
        this.max = max;
        this.step = step;
        this.suffix = suffix;
        return this;
    }

    /** Removes choices from the on-screen cycle (they stay valid in the config file). */
    public Opt without(Object... excluded) {
        List<Object> l = new ArrayList<>(Arrays.asList(values));
        l.removeAll(Arrays.asList(excluded));
        values = l.toArray();
        return this;
    }

    public static Opt bool(String key, Category c, String label, String tip,
                           Function<Settings, Boolean> g, BiConsumer<Settings, Boolean> st) {
        Opt o = new Opt(key, c, label, tip, Type.BOOL);
        o.get = g::apply;
        o.set = (s, v) -> st.accept(s, (Boolean) v);
        return o;
    }

    public static Opt intOpt(String key, Category c, String label, String tip,
                             Function<Settings, Integer> g, BiConsumer<Settings, Integer> st) {
        Opt o = new Opt(key, c, label, tip, Type.INT);
        o.get = g::apply;
        o.set = (s, v) -> st.accept(s, (Integer) v);
        return o;
    }

    public static <E extends Enum<E>> Opt enumOpt(String key, Category c, String label, String tip, Class<E> cls,
                                                  Function<Settings, E> g, BiConsumer<Settings, E> st) {
        Opt o = new Opt(key, c, label, tip, Type.ENUM);
        o.values = cls.getEnumConstants();
        o.get = g::apply;
        o.set = (s, v) -> st.accept(s, cls.cast(v));
        return o;
    }

    public static Opt color(String key, Category c, String label, String tip,
                            Function<Settings, String> g, BiConsumer<Settings, String> st) {
        Opt o = new Opt(key, c, label, tip, Type.COLOR);
        o.get = g::apply;
        o.set = (s, v) -> st.accept(s, (String) v);
        return o;
    }

    public static Opt text(String key, Category c, String label, String tip,
                           Function<Settings, String> g, BiConsumer<Settings, String> st) {
        Opt o = new Opt(key, c, label, tip, Type.TEXT);
        o.get = g::apply;
        o.set = (s, v) -> st.accept(s, (String) v);
        return o;
    }

    public static Opt action(String key, Category c, String label, String tip, Consumer<SettingsScreen> run) {
        Opt o = new Opt(key, c, label, tip, Type.ACTION);
        o.action = run;
        return o;
    }
}
