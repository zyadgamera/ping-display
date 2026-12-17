package dev.zyad.pingdisplay.core;

import dev.zyad.pingdisplay.config.Settings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

/** Draws the ping HUD box (also used for the live preview in the HUD editor). */
public final class HudRenderer {
    public record Rect(int x, int y, int w, int h) {
        public boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    public static final int MARGIN = 4;
    private static final int BG = 0x80000000;
    private static final Text STALE_MARKER = Text.literal(" *").setStyle(Style.EMPTY.withColor(0xAAAAAA));

    private HudRenderer() { }

    public static int toPixels(int permille, int screen, int size) {
        int free = Math.max(0, screen - size - 2 * MARGIN);
        return MARGIN + Math.round(permille / 1000f * free);
    }

    public static int toPermille(int px, int screen, int size) {
        int free = screen - size - 2 * MARGIN;
        if (free <= 0) return 0;
        return Settings.clamp(Math.round((px - MARGIN) * 1000f / free), 0, 1000);
    }

    public static Rect draw(DrawContext ctx, Settings s, int ping) {
        return draw(ctx, s, ping, false);
    }

    public static Rect draw(DrawContext ctx, Settings s, int ping, boolean stale) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        Text text = PingFormatter.pingText(ping, s.colorByPing);
        if (stale) text = Text.empty().append(text).append(STALE_MARKER);

        float scale = s.hudScalePct / 100f;
        int w = tr.getWidth(text) + 8;
        int h = 15;
        int ow = Math.round(w * scale);
        int oh = Math.round(h * scale);
        int x = toPixels(s.hudPosX, ctx.getScaledWindowWidth(), ow);
        int y = toPixels(s.hudPosY, ctx.getScaledWindowHeight(), oh);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(scale, scale);
        ctx.fill(1, 0, w - 1, 1, BG);
        ctx.fill(0, 1, w, h - 1, BG);
        ctx.fill(1, h - 1, w - 1, h, BG);
        ctx.drawText(tr, text, 4, 3, 0xFFFFFFFF, true);
        ctx.getMatrices().popMatrix();
        return new Rect(x, y, ow, oh);
    }
}
