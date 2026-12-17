package dev.zyad.pingdisplay.gui;

import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.config.Settings;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** The whole settings screen: a few switches, the HUD editor, Done / Cancel. Changes show live; Done saves them. */
public class SettingsScreen extends Screen {
    private final Screen parent;
    private final Settings work;

    public SettingsScreen(Screen parent) {
        super(Text.literal("Ping Display"));
        this.parent = parent;
        this.work = ConfigManager.saved().copy();
        ConfigManager.setPreview(work);
    }

    @Override
    protected void init() {
        int cols = height < 230 ? 2 : 1;
        int gap = 4;
        int colW = cols == 1 ? Math.min(220, width - 16) : (Math.min(width - 16, 360) - gap) / 2;
        int x0 = (width - (cols * colW + (cols - 1) * gap)) / 2;
        int y0 = 34;
        int perCol = (6 + cols - 1) / cols;

        int i = 0;
        i = row(i, perCol, x0, y0, colW, gap, "Ping Display", "Turns everything on or off.", () -> work.enabled, v -> work.enabled = v);
        i = row(i, perCol, x0, y0, colW, gap, "Tab list", "Show ping next to names in the tab list.", () -> work.showTab, v -> work.showTab = v);
        i = row(i, perCol, x0, y0, colW, gap, "Name tags", "Show ping next to player names above their heads. Name tags Minecraft hides stay hidden.", () -> work.showTags, v -> work.showTags = v);
        i = row(i, perCol, x0, y0, colW, gap, "HUD", "Show your own ping in a small box on screen.", () -> work.showHud, v -> work.showHud = v);
        i = row(i, perCol, x0, y0, colW, gap, "Color by ping", "Green up to 60 ms, yellow up to 120, orange up to 200, red above. Off = white.", () -> work.colorByPing, v -> work.colorByPing = v);

        int col = i / perCol;
        int rowInCol = i % perCol;
        addDrawableChild(ButtonWidget.builder(Text.literal("Move / resize HUD..."), b -> client.setScreen(new HudEditScreen(this, work)))
                .dimensions(x0 + col * (colW + gap), y0 + rowInCol * 24, colW, 20)
                .tooltip(Tooltip.of(Text.literal("Drag the HUD where you want it and resize it, with a live preview."))).build());

        int bw = Math.min(110, (width - 16 - 4) / 2);
        int bx = (width - (bw * 2 + 4)) / 2;
        int by = height - 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> {
            ConfigManager.commit(work);
            leave();
        }).dimensions(bx, by, bw, 20).tooltip(Tooltip.of(Text.literal("Save and close."))).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), b -> leave())
                .dimensions(bx + bw + 4, by, bw, 20).tooltip(Tooltip.of(Text.literal("Close without saving."))).build());
    }

    private int row(int index, int perCol, int x0, int y0, int colW, int gap, String label, String tip,
                    BooleanSupplier get, Consumer<Boolean> set) {
        int col = index / perCol;
        int r = index % perCol;
        addDrawableChild(ButtonWidget.builder(text(label, get.getAsBoolean()), b -> {
            boolean nv = !get.getAsBoolean();
            set.accept(nv);
            b.setMessage(text(label, nv));
        }).dimensions(x0 + col * (colW + gap), y0 + r * 24, colW, 20).tooltip(Tooltip.of(Text.literal(tip))).build());
        return index + 1;
    }

    private static Text text(String label, boolean on) {
        return Text.literal(label + ": ").append(Text.literal(on ? "ON" : "OFF").formatted(on ? Formatting.GREEN : Formatting.RED));
    }

    private void leave() {
        ConfigManager.setPreview(null);
        client.setScreen(parent);
    }

    @Override
    public void close() {
        leave();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Ping Display").formatted(Formatting.BOLD), width / 2, 14, 0xFFFFFFFF);
    }
}
