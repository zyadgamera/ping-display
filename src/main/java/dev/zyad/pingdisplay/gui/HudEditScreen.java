package dev.zyad.pingdisplay.gui;

import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.config.Settings;
import dev.zyad.pingdisplay.core.HudRenderer;
import dev.zyad.pingdisplay.core.PingService;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * HUD editor: drag the HUD anywhere, drag its corner to resize, and style it (text, background, outline)
 * with a live preview. No coordinates to type; the position is stored relative to the screen so it looks the same
 * at any resolution or GUI scale.
 */
public class HudEditScreen extends Screen {
    private static final int ACCENT = 0xFF4FA3FF;
    private static final int PANEL = 0xDD16181D;
    private static final String[] KEYS = {
            "hud.posX", "hud.posY", "hud.scale", "hud.colorMode", "hud.color", "hud.opacity",
            "hud.bg", "hud.bgOpacity", "hud.rounded", "hud.radius",
            "hud.border", "hud.borderThickness", "hud.borderColor"
    };

    private enum Tab {
        TEXT("Text"), BACKGROUND("Background"), OUTLINE("Outline");
        final String label;
        Tab(String label) { this.label = label; }
    }

    private final SettingsScreen parent;
    private final Settings s;
    private final Map<Opt, Object> before = new LinkedHashMap<>();
    private Tab tab = Tab.TEXT;
    private HudRenderer.Rect rect = new HudRenderer.Rect(0, 0, 0, 0);
    private boolean dragging;
    private boolean resizing;
    private boolean sample = true;
    private int grabX;
    private int grabY;
    private int panelTop;

    public HudEditScreen(SettingsScreen parent, Settings work) {
        super(Text.literal("Edit HUD"));
        this.parent = parent;
        this.s = work;
        for (String k : KEYS) {
            Opt o = OptionRegistry.byKey(k);
            before.put(o, o.get.apply(work));
        }
    }

    private Opt opt(String key) { return OptionRegistry.byKey(key); }

    @Override
    protected void init() {
        panelTop = height - 104;
        int x = 8;
        int w = width - 16;
        int cw = (w - 4) / 2;
        int right = x + cw + 4;
        int r0 = panelTop + 4;
        int r1 = r0 + 24;
        int r2 = r1 + 24;
        int r3 = r2 + 24;

        Controls.Edit edit = (o, v) -> {
            o.set.accept(s, v);
            ConfigManager.touch();
        };
        Runnable refresh = this::clearAndInit;

        // tabs
        int tw = (w - 8) / 3;
        int i = 0;
        for (Tab t : Tab.values()) {
            Text label = t == tab ? Text.literal(t.label).formatted(Formatting.AQUA) : Text.literal(t.label);
            addDrawableChild(ButtonWidget.builder(label, b -> {
                tab = t;
                clearAndInit();
            }).dimensions(x + i * (tw + 4), r0, tw, 20).build());
            i++;
        }

        // controls for the selected tab (two per row)
        switch (tab) {
            case TEXT:
                addDrawableChild(Controls.cycle(opt("hud.colorMode"), "Style", s, x, r1, cw, edit));
                addDrawableChild(Controls.color(opt("hud.color"), "Color", s, right, r1, cw, this, edit, refresh));
                addDrawableChild(Controls.slider(opt("hud.opacity"), "Opacity", s, x, r2, cw, edit));
                addDrawableChild(Controls.slider(opt("hud.scale"), "Size", s, right, r2, cw, edit));
                break;
            case BACKGROUND:
                addDrawableChild(Controls.color(opt("hud.bg"), "Color", s, x, r1, cw, this, edit, refresh));
                addDrawableChild(Controls.slider(opt("hud.bgOpacity"), "Opacity", s, right, r1, cw, edit));
                addDrawableChild(Controls.toggle(opt("hud.rounded"), "Rounded", s, x, r2, cw, edit));
                addDrawableChild(Controls.slider(opt("hud.radius"), "Corners", s, right, r2, cw, edit));
                break;
            case OUTLINE:
                addDrawableChild(Controls.toggle(opt("hud.border"), "Outline", s, x, r1, cw, edit));
                addDrawableChild(Controls.slider(opt("hud.borderThickness"), "Thickness", s, right, r1, cw, edit));
                addDrawableChild(Controls.color(opt("hud.borderColor"), "Color", s, x, r2, cw, this, edit, refresh));
                break;
            default:
                break;
        }

        // actions
        int aw = (w - 8) / 3;
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset position"), b -> {
            s.hudPosX = OptionRegistry.DEFAULTS.hudPosX;
            s.hudPosY = OptionRegistry.DEFAULTS.hudPosY;
            ConfigManager.touch();
        }).dimensions(x, r3, aw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> {
            parent.finishHudEdit(before);
            client.setScreen(parent);
        }).dimensions(x + aw + 4, r3, aw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), b -> cancel())
                .dimensions(x + (aw + 4) * 2, r3, aw, 20).build());
    }

    private void cancel() {
        for (Map.Entry<Opt, Object> e : before.entrySet()) {
            e.getKey().set.accept(s, e.getValue());
        }
        ConfigManager.touch();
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
        ctx.fill(0, panelTop - 1, width, height, PANEL);
        ctx.fill(0, panelTop - 2, width, panelTop - 1, ACCENT);

        // live preview (drawn over the panel background so it can sit anywhere, under the buttons)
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
        int y = Math.max(4, panelTop / 2 - 10);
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
            ConfigManager.touch();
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
        boolean wasResizing = resizing;
        dragging = false;
        resizing = false;
        if (wasResizing) clearAndInit(); // refresh the Size slider
        return super.mouseReleased(click);
    }
}
