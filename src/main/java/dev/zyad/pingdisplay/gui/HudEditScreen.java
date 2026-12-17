package dev.zyad.pingdisplay.gui;

import dev.zyad.pingdisplay.config.Settings;
import dev.zyad.pingdisplay.core.HudRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import dev.zyad.pingdisplay.core.PingService;

/** Drag the HUD to move it, drag its corner to resize it. The position is relative to the screen, so it holds at any resolution. */
public class HudEditScreen extends Screen {
    private static final int ACCENT = 0xFF4FA3FF;

    private final Screen parent;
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

    public HudEditScreen(Screen parent, Settings work) {
        super(Text.literal("Move / resize HUD"));
        this.parent = parent;
        this.s = work;
        this.origX = work.hudPosX;
        this.origY = work.hudPosY;
        this.origScale = work.hudScalePct;
    }

    @Override
    protected void init() {
        int bw = Math.min(100, (width - 16 - 8) / 3);
        int bx = (width - (bw * 3 + 8)) / 2;
        int by = height - 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset"), b -> {
            s.hudPosX = 0;
            s.hudPosY = 0;
            s.hudScalePct = 100;
        }).dimensions(bx, by, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> client.setScreen(parent))
                .dimensions(bx + bw + 4, by, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), b -> cancel())
                .dimensions(bx + (bw + 4) * 2, by, bw, 20).build());
    }

    private void cancel() {
        s.hudPosX = origX;
        s.hudPosY = origY;
        s.hudScalePct = origScale;
        client.setScreen(parent);
    }

    @Override
    public void close() {
        cancel();
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (client.world == null) {
            super.renderBackground(ctx, mouseX, mouseY, delta);
        } else {
            ctx.fill(0, 0, width, height, 0x66000000);
        }
        int ping = 54;
        sample = true;
        if (client.getNetworkHandler() != null && client.player != null) {
            PlayerListEntry e = PingService.selfEntry(client);
            if (e != null && e.getLatency() > 0) {
                ping = e.getLatency();
                sample = false;
            }
        }
        rect = HudRenderer.draw(ctx, s, ping);

        int x1 = rect.x() - 2;
        int y1 = rect.y() - 2;
        int x2 = rect.x() + rect.w() + 2;
        int y2 = rect.y() + rect.h() + 2;
        ctx.fill(x1, y1, x2, y1 + 1, ACCENT);
        ctx.fill(x1, y2 - 1, x2, y2, ACCENT);
        ctx.fill(x1, y1, x1 + 1, y2, ACCENT);
        ctx.fill(x2 - 1, y1, x2, y2, ACCENT);
        ctx.fill(x2 - 3, y2 - 3, x2 + 3, y2 + 3, ACCENT);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int y = height / 2 - 10;
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Drag the box to move it. Drag its corner to resize."), width / 2, y, 0xFFFFFFFF);
        if (sample) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Preview shows a sample value (no ping available here)."), width / 2, y + 12, 0xFFFFAA00);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        double mx = click.x();
        double my = click.y();
        int hx = rect.x() + rect.w();
        int hy = rect.y() + rect.h();
        if (mx >= hx - 8 && mx <= hx + 8 && my >= hy - 8 && my <= hy + 8) {
            resizing = true;
            return true;
        }
        if (rect.contains(mx, my)) {
            dragging = true;
            grabX = (int) (mx - rect.x());
            grabY = (int) (my - rect.y());
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging) {
            s.hudPosX = HudRenderer.toPermille((int) click.x() - grabX, width, rect.w());
            s.hudPosY = HudRenderer.toPermille((int) click.y() - grabY, height, rect.h());
            return true;
        }
        if (resizing) {
            float baseW = rect.w() / (s.hudScalePct / 100f);
            if (baseW > 0) {
                int pct = Math.round((float) ((click.x() - rect.x()) / baseW * 100f) / 5f) * 5;
                s.hudScalePct = Settings.clamp(pct, 50, 400);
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
