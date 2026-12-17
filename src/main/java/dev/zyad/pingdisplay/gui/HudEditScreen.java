package dev.zyad.pingdisplay.gui;

import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.config.Settings;
import dev.zyad.pingdisplay.core.HudRenderer;
import dev.zyad.pingdisplay.core.PingService;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;

/** Drag-to-move / corner-handle-to-resize editor with a live preview of the ping HUD. */
public class HudEditScreen extends Screen {
    private static final int ACCENT = 0xFF4FA3FF;

    private final SettingsScreen parent;
    private final Settings s;
    private final int origX;
    private final int origY;
    private final int origScale;

    private HudRenderer.Rect rect = new HudRenderer.Rect(0, 0, 0, 0);
    private boolean dragging;
    private boolean resizing;
    private boolean sample = true;
    private int grabX;
    private int grabY;
    private TextFieldWidget xField;
    private TextFieldWidget yField;
    private boolean syncing;
    private int rowY;

    public HudEditScreen(SettingsScreen parent, Settings work) {
        super(Text.literal("Edit HUD"));
        this.parent = parent;
        this.s = work;
        this.origX = work.hudX;
        this.origY = work.hudY;
        this.origScale = work.hudScalePct;
    }

    @Override
    protected void init() {
        rowY = height - 52;
        int y2 = height - 28;

        xField = new TextFieldWidget(textRenderer, 20, rowY, 48, 18, Text.literal("X"));
        xField.setTextPredicate(t -> t.matches("\\d{0,5}"));
        xField.setText(String.valueOf(s.hudX));
        xField.setChangedListener(t -> {
            if (syncing || t.isEmpty()) return;
            s.hudX = Settings.clamp(Integer.parseInt(t), 0, 10000);
            ConfigManager.touch();
        });
        addDrawableChild(xField);

        yField = new TextFieldWidget(textRenderer, 88, rowY, 48, 18, Text.literal("Y"));
        yField.setTextPredicate(t -> t.matches("\\d{0,5}"));
        yField.setText(String.valueOf(s.hudY));
        yField.setChangedListener(t -> {
            if (syncing || t.isEmpty()) return;
            s.hudY = Settings.clamp(Integer.parseInt(t), 0, 10000);
            ConfigManager.touch();
        });
        addDrawableChild(yField);

        int rw = Math.max(60, Math.min(120, width - 148 - 8));
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset position"), b -> {
            s.hudX = OptionRegistry.DEFAULTS.hudX;
            s.hudY = OptionRegistry.DEFAULTS.hudY;
            ConfigManager.touch();
            syncFields(s.hudX, s.hudY);
        }).dimensions(144, rowY - 1, rw, 20).build());

        int bw = Math.min(110, (width - 20) / 2);
        int x0 = (width - (bw * 2 + 4)) / 2;
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> {
            parent.finishHudEdit(origX, origY, origScale);
            client.setScreen(parent);
        }).dimensions(x0, y2, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), b -> cancel())
                .dimensions(x0 + bw + 4, y2, bw, 20).build());
    }

    private void cancel() {
        s.hudX = origX;
        s.hudY = origY;
        s.hudScalePct = origScale;
        ConfigManager.touch();
        client.setScreen(parent);
    }

    @Override
    public void close() {
        cancel();
    }

    private void syncFields(int x, int y) {
        syncing = true;
        xField.setText(String.valueOf(x));
        yField.setText(String.valueOf(y));
        syncing = false;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int ping = 54;
        sample = true;
        if (client.getNetworkHandler() != null && client.player != null) {
            PlayerListEntry e = PingService.hudEntry(client, s);
            if (e != null) {
                int p = PingService.ping(e);
                if (p > 0) {
                    ping = p;
                    sample = false;
                }
            }
        }
        rect = HudRenderer.draw(ctx, s, ping);

        int x1 = rect.x() - 1;
        int y1 = rect.y() - 1;
        int x2 = rect.x() + rect.w() + 1;
        int y2 = rect.y() + rect.h() + 1;
        ctx.fill(x1, y1, x2, y1 + 1, ACCENT);
        ctx.fill(x1, y2 - 1, x2, y2, ACCENT);
        ctx.fill(x1, y1, x1 + 1, y2, ACCENT);
        ctx.fill(x2 - 1, y1, x2, y2, ACCENT);
        ctx.fill(x2 - 3, y2 - 3, x2 + 3, y2 + 3, ACCENT);

        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Drag the HUD to move it. Drag the corner handle to resize."), width / 2, 8, 0xFFFFFFFF);
        if (sample) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Preview uses a sample value (no ping available here)."), width / 2, 20, 0xFFFFAA00);
        }
        ctx.drawText(textRenderer, Text.literal("X"), 8, rowY + 5, 0xFFE0E0E0, false);
        ctx.drawText(textRenderer, Text.literal("Y"), 76, rowY + 5, 0xFFE0E0E0, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        int hx = rect.x() + rect.w();
        int hy = rect.y() + rect.h();
        if (mx >= hx - 8 && mx <= hx + 6 && my >= hy - 8 && my <= hy + 6) {
            resizing = true;
            return true;
        }
        if (rect.contains(mx, my)) {
            dragging = true;
            grabX = (int) (mx - rect.x());
            grabY = (int) (my - rect.y());
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging) {
            int nx = Settings.clamp((int) click.x() - grabX, 0, Math.max(0, width - rect.w()));
            int ny = Settings.clamp((int) click.y() - grabY, 0, Math.max(0, height - rect.h()));
            s.hudX = nx;
            s.hudY = ny;
            ConfigManager.touch();
            syncFields(nx, ny);
            return true;
        }
        if (resizing) {
            float baseW = rect.w() / (s.hudScalePct / 100f);
            if (baseW > 0) {
                int pct = Math.round((float) ((click.x() - rect.x()) / baseW * 100f) / 5f) * 5;
                s.hudScalePct = Settings.clamp(pct, 50, 400);
                ConfigManager.touch();
            }
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = false;
        resizing = false;
        return super.mouseReleased(click);
    }
}
