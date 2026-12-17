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

    /** Gap kept between the HUD and the screen edges. */
    public static final int MARGIN = 4;

    private HudRenderer() { }

    /** Converts a stored 0..1000 position into pixels for the given screen size and HUD size. */
    public static int toPixels(int permille, int screen, int size) {
        int free = Math.max(0, screen - size - 2 * MARGIN);
        return MARGIN + Math.round(permille / 1000f * free);
    }

    /** Converts a pixel position into the stored 0..1000 value. */
    public static int toPermille(int px, int screen, int size) {
        int free = screen - size - 2 * MARGIN;
        if (free <= 0) return 0;
        return Settings.clamp(Math.round((px - MARGIN) * 1000f / free), 0, 1000);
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
        int x = toPixels(s.hudPosX, ctx.getScaledWindowWidth(), ow);
        int y = toPixels(s.hudPosY, ctx.getScaledWindowHeight(), oh);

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
