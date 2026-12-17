package dev.zyad.pingdisplay.gui;

import dev.zyad.pingdisplay.config.Settings;
import dev.zyad.pingdisplay.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Shared widgets so every screen (settings list, HUD editor) looks and behaves the same. */
final class Controls {
    /** Applies a new value for an option (the screen decides how: undo history, live preview, ...). */
    interface Edit {
        void apply(Opt o, Object value);
    }

    private Controls() { }

    static ButtonWidget toggle(Opt o, String label, Settings s, int x, int y, int w, Edit e) {
        return ButtonWidget.builder(boolText(label, (Boolean) o.get.apply(s)), b -> {
            boolean nv = !(Boolean) o.get.apply(s);
            e.apply(o, nv);
            b.setMessage(boolText(label, nv));
        }).dimensions(x, y, w, 20).tooltip(Tooltip.of(Text.literal(o.tip))).build();
    }

    static ButtonWidget cycle(Opt o, String label, Settings s, int x, int y, int w, Edit e) {
        return ButtonWidget.builder(enumText(label, o.get.apply(s)), b -> {
            Object cur = o.get.apply(s);
            int idx = -1;
            for (int i = 0; i < o.values.length; i++) {
                if (o.values[i] == cur) idx = i;
            }
            Object nv = o.values[(idx + 1) % o.values.length];
            e.apply(o, nv);
            b.setMessage(enumText(label, nv));
        }).dimensions(x, y, w, 20).tooltip(Tooltip.of(Text.literal(o.tip))).build();
    }

    static SliderWidget slider(Opt o, String label, Settings s, int x, int y, int w, Edit e) {
        IntSlider slider = new IntSlider(x, y, w, o, label, (Integer) o.get.apply(s), e);
        slider.setTooltip(Tooltip.of(Text.literal(o.tip)));
        return slider;
    }

    /** A button showing the color; pressing it opens the RGB picker, then returns to {@code screen} and calls {@code refresh}. */
    static ButtonWidget color(Opt o, String label, Settings s, int x, int y, int w, Screen screen, Edit e, Runnable refresh) {
        final String hex = (String) o.get.apply(s);
        return ButtonWidget.builder(colorText(label, hex), b ->
                MinecraftClient.getInstance().setScreen(new ColorPickerScreen(screen, hex, picked -> {
                    e.apply(o, picked);
                    refresh.run();
                }))).dimensions(x, y, w, 20).tooltip(Tooltip.of(Text.literal(o.tip))).build();
    }

    private static Text boolText(String label, boolean v) {
        return Text.literal(label + ": ").append(Text.literal(v ? "ON" : "OFF").formatted(v ? Formatting.GREEN : Formatting.RED));
    }

    private static Text enumText(String label, Object v) {
        return Text.literal(label + ": ").append(Text.literal(String.valueOf(v)).formatted(Formatting.YELLOW));
    }

    private static Text colorText(String label, String hex) {
        return Text.literal(label + ": ")
                .append(Text.literal("\u25A0 ").setStyle(Style.EMPTY.withColor(ColorUtil.parse(hex, 0xFFFFFF))))
                .append(Text.literal(hex).formatted(Formatting.GRAY));
    }

    private static final class IntSlider extends SliderWidget {
        private final Opt o;
        private final String label;
        private final Edit edit;
        private int cur;

        IntSlider(int x, int y, int w, Opt o, String label, int value, Edit edit) {
            super(x, y, w, 20, Text.empty(), (value - o.min) / (double) Math.max(1, o.max - o.min));
            this.o = o;
            this.label = label;
            this.edit = edit;
            this.cur = value;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            if (o == null) return;
            setMessage(Text.literal(label + ": " + cur + o.suffix));
        }

        @Override
        protected void applyValue() {
            int v = o.min + (int) Math.round(this.value * (o.max - o.min));
            v = o.min + Math.round((v - o.min) / (float) o.step) * o.step;
            v = Math.max(o.min, Math.min(o.max, v));
            this.value = (v - o.min) / (double) Math.max(1, o.max - o.min);
            if (v != cur) {
                cur = v;
                edit.apply(o, v);
            }
            updateMessage();
        }
    }
}
