package dev.zyad.pingdisplay.gui;

import dev.zyad.pingdisplay.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** RGB sliders + HEX field. Calls back with "#RRGGBB" when the user presses Done. */
public class ColorPickerScreen extends Screen {
    private final Screen parent;
    private final Consumer<String> onPick;
    private int r;
    private int g;
    private int b;
    private ChannelSlider sr;
    private ChannelSlider sg;
    private ChannelSlider sb;
    private TextFieldWidget hexField;
    private boolean syncing;
    private int panelX;
    private int panelY;

    public ColorPickerScreen(Screen parent, String hex, Consumer<String> onPick) {
        super(Text.literal("Pick a color"));
        this.parent = parent;
        this.onPick = onPick;
        int rgb = ColorUtil.parse(hex, 0xFFFFFF);
        this.r = (rgb >> 16) & 0xFF;
        this.g = (rgb >> 8) & 0xFF;
        this.b = rgb & 0xFF;
    }

    private int rgb() { return (r << 16) | (g << 8) | b; }

    @Override
    protected void init() {
        int w = Math.min(260, width - 16);
        panelX = (width - w) / 2;
        panelY = Math.max(4, (height - 160) / 2);

        hexField = new TextFieldWidget(textRenderer, panelX + 48, panelY + 14, 90, 20, Text.literal("Hex"));
        hexField.setMaxLength(7);
        hexField.setText(ColorUtil.hex(rgb()));
        hexField.setChangedListener(t -> {
            if (syncing || !ColorUtil.isHex(t)) return;
            int c = ColorUtil.parse(t, rgb());
            r = (c >> 16) & 0xFF;
            g = (c >> 8) & 0xFF;
            b = c & 0xFF;
            syncing = true;
            sr.setInt(r);
            sg.setInt(g);
            sb.setInt(b);
            syncing = false;
        });
        addDrawableChild(hexField);

        sr = addDrawableChild(new ChannelSlider(panelX, panelY + 46, w, "Red", r, v -> { r = v; syncHex(); }));
        sg = addDrawableChild(new ChannelSlider(panelX, panelY + 70, w, "Green", g, v -> { g = v; syncHex(); }));
        sb = addDrawableChild(new ChannelSlider(panelX, panelY + 94, w, "Blue", b, v -> { b = v; syncHex(); }));

        int bw = (w - 4) / 2;
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), btn -> {
            String hex = ColorUtil.hex(rgb());
            client.setScreen(parent);
            onPick.accept(hex);
        }).dimensions(panelX, panelY + 124, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), btn -> client.setScreen(parent))
                .dimensions(panelX + bw + 4, panelY + 124, bw, 20).build());
    }

    private void syncHex() {
        if (syncing) return;
        syncing = true;
        hexField.setText(ColorUtil.hex(rgb()));
        syncing = false;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.fill(panelX - 1, panelY + 9, panelX + 43, panelY + 41, 0xFFFFFFFF);
        ctx.fill(panelX, panelY + 10, panelX + 42, panelY + 40, 0xFF000000 | rgb());
        ctx.drawText(textRenderer, Text.literal("Hex"), panelX + 48, panelY + 3, 0xFFB0B0B0, false);
    }

    private static final class ChannelSlider extends SliderWidget {
        private final String name;
        private final IntConsumer callback;
        private int cur;

        ChannelSlider(int x, int y, int w, String name, int value, IntConsumer callback) {
            super(x, y, w, 20, Text.empty(), value / 255.0);
            this.name = name;
            this.callback = callback;
            this.cur = value;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            if (name == null) return;
            setMessage(Text.literal(name + ": " + cur));
        }

        @Override
        protected void applyValue() {
            cur = (int) Math.round(this.value * 255.0);
            callback.accept(cur);
            updateMessage();
        }

        void setInt(int v) {
            cur = v;
            this.value = v / 255.0;
            updateMessage();
        }
    }
}
