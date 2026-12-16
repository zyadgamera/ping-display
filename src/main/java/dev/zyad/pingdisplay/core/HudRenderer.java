package dev.zyad.pingdisplay.core;

import dev.zyad.pingdisplay.config.Settings;
import dev.zyad.pingdisplay.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Draws the custom ping HUD box (also used for the live preview in the HUD editor). */
public final class HudRenderer {
    public record Rect(int x, int y, int w, int h) {
        public boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private static float shown = -1f;
    private static long lastNs = 0;

    private HudRenderer() { }

    public static void reset() { shown = -1f; }

    /** Eases the displayed number toward the real value when animations are on. */
    public static int smooth(int target, boolean animate) {
        long now = System.nanoTime();
        if (!animate || shown < 0f) {
            shown = target;
            lastNs = now;
            return target;
        }
        float dt = (now - lastNs) / 1_000_000_000f;
        lastNs = now;
        shown += (target - shown) * Math.min(1f, dt * 8f);
        if (Math.abs(target - shown) < 0.5f) shown = target;
        return Math.round(shown);
    }

    public static Rect draw(DrawContext ctx, Settings s, int ping) {
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        Text text = PingFormatter.hudText(s, ping);

        float scale = s.hudScalePct / 100f;
        int bt = s.hudBorder ? s.hudBorderThickness : 0;
        int w = tr.getWidth(text) + s.hudPadX * 2 + bt * 2;
        int h = 9 + s.hudPadY * 2 + bt * 2;
        int ow = Math.round(w * scale);
        int oh = Math.round(h * scale);
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int x = Settings.clamp(s.hudX, 0, Math.max(0, sw - ow));
        int y = Settings.clamp(s.hudY, 0, Math.max(0, sh - oh));

        int bgAlpha = Math.round(255f * s.hudBgOpacity / 100f);
        int bg = (bgAlpha << 24) | ColorUtil.parse(s.hudBgColor, 0x000000);
        int bc = 0xFF000000 | ColorUtil.parse(s.hudBorderColor, 0xFFFFFF);
        int radius = s.hudRounded ? Math.min(s.hudRadius, Math.min(w, h) / 2) : 0;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(scale, scale);

        for (int row = 0; row < h; row++) {
            int oi = insetAt(row, h, radius);
            if (bt > 0 && (row < bt || row >= h - bt)) {
                ctx.fill(oi, row, w - oi, row + 1, bc);
            } else if (bt > 0) {
                int ii = bt + insetAt(row - bt, h - 2 * bt, Math.max(0, radius - bt));
                if (ii < oi) ii = oi;
                ctx.fill(oi, row, ii, row + 1, bc);
                ctx.fill(w - ii, row, w - oi, row + 1, bc);
                ctx.fill(ii, row, w - ii, row + 1, bg);
            } else {
                ctx.fill(oi, row, w - oi, row + 1, bg);
            }
        }

        int textAlpha = Math.max(4, Math.round(255f * s.hudStyle.opacity / 100f));
        ctx.drawText(tr, text, s.hudPadX + bt, s.hudPadY + bt, (textAlpha << 24) | 0xFFFFFF, s.hudShadow);
        ctx.getMatrices().popMatrix();
        return new Rect(x, y, ow, oh);
    }

    private static int insetAt(int row, int h, int r) {
        if (r <= 0 || h <= 0) return 0;
        int d = Math.min(row, h - 1 - row);
        if (d >= r) return 0;
        double dy = r - d - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
    }
}
