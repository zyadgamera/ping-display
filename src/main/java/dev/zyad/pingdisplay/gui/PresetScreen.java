package dev.zyad.pingdisplay.gui;

import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.config.ConfigManager.Preset;
import dev.zyad.pingdisplay.config.Settings;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Create, load, rename, delete, import and export presets. Changes here are saved immediately. */
public class PresetScreen extends Screen {
    private static final int ACCENT = 0xFF4FA3FF;

    private final Screen settingsParent;
    private int page;
    private int pageCount = 1;
    private String status = "";
    private TextFieldWidget newName;
    private final List<TextFieldWidget> rowFields = new ArrayList<>();
    private final List<Preset> rowPresets = new ArrayList<>();
    private int pageLabelX;
    private int pageLabelY;

    public PresetScreen(Screen settingsParent) {
        super(Text.literal("Presets"));
        this.settingsParent = settingsParent;
    }

    @Override
    protected void init() {
        rowFields.clear();
        rowPresets.clear();
        int w = Math.min(width - 16, 380);
        int x = (width - w) / 2;
        int btnW = 150;

        newName = new TextFieldWidget(textRenderer, x, 30, w - btnW - 4, 20, Text.literal("New preset"));
        newName.setPlaceholder(Text.literal("New preset name..."));
        newName.setMaxLength(24);
        addDrawableChild(newName);
        addDrawableChild(ButtonWidget.builder(Text.literal("Save current as preset"), b -> {
            status = ConfigManager.addPreset(newName.getText(), ConfigManager.saved())
                    ? "Preset saved." : "Enter a name that is not already used.";
            clearAndInit();
        }).dimensions(x + w - btnW, 30, btnW, 20).build());

        int top = 58;
        int stride = 24;
        int bottom = height - 60;
        int perPage = Math.max(1, (bottom - top) / stride);
        List<Preset> all = ConfigManager.presets();
        pageCount = Math.max(1, (all.size() + perPage - 1) / perPage);
        page = Math.min(page, pageCount - 1);

        int y = top;
        int fieldW = Math.max(40, w - 142 - 6);
        for (int i = page * perPage; i < Math.min(all.size(), (page + 1) * perPage); i++) {
            Preset p = all.get(i);
            TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, fieldW, 20, Text.literal(p.name));
            f.setMaxLength(24);
            f.setText(p.name);
            addDrawableChild(f);
            rowFields.add(f);
            rowPresets.add(p);
            int bx = x + fieldW + 6;
            addDrawableChild(ButtonWidget.builder(Text.literal("Load"), b -> {
                ConfigManager.applyPreset(p);
                status = "Loaded \"" + p.name + "\".";
                clearAndInit();
            }).dimensions(bx, y, 46, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Rename"), b -> {
                status = ConfigManager.renamePreset(p, f.getText()) ? "Renamed." : "Name is empty or already used.";
                clearAndInit();
            }).dimensions(bx + 48, y, 46, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Delete"), b ->
                    client.setScreen(new ConfirmScreen(yes -> {
                        if (yes) {
                            ConfigManager.deletePreset(p);
                            status = "Deleted.";
                        }
                        client.setScreen(this);
                    }, Text.literal("Delete preset?"), Text.literal("\"" + p.name + "\" will be removed permanently."))))
                    .dimensions(bx + 96, y, 46, 20).build());
            y += stride;
        }

        int y1 = height - 54;
        int y2 = height - 28;
        int cx = x;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> { page--; clearAndInit(); })
                .dimensions(cx, y1, 20, 20).build()).active = page > 0;
        pageLabelX = cx + 24 + 22;
        pageLabelY = y1 + 6;
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> { page++; clearAndInit(); })
                .dimensions(cx + 24 + 44, y1, 20, 20).build()).active = page < pageCount - 1;

        int ex = cx + 24 + 44 + 24;
        int half = Math.max(40, (x + w - ex - 4) / 2);
        addDrawableChild(ButtonWidget.builder(Text.literal("Export"), b -> {
            client.keyboard.setClipboard(ConfigManager.exportString());
            status = "Current settings copied to the clipboard.";
        }).dimensions(ex, y1, half, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Import"), b -> {
            Settings imported = ConfigManager.parse(client.keyboard.getClipboard());
            if (imported == null) {
                status = "The clipboard does not contain valid Ping Display settings.";
            } else {
                ConfigManager.commit(imported);
                status = "Imported settings from the clipboard.";
            }
        }).dimensions(ex + half + 4, y1, half, 20).build());

        int bw = Math.min(160, w);
        addDrawableChild(ButtonWidget.builder(Text.literal("Back to settings"), b -> back())
                .dimensions((width - bw) / 2, y2, bw, 20).build());
    }

    private void back() {
        client.setScreen(new SettingsScreen(settingsParent));
    }

    @Override
    public void close() {
        back();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Presets"), width / 2, 10, 0xFFFFFFFF);
        ctx.drawText(textRenderer, Text.literal((page + 1) + "/" + pageCount), pageLabelX - 8, pageLabelY, 0xFFE0E0E0, false);
        for (int i = 0; i < rowFields.size(); i++) {
            if (rowPresets.get(i).name.equals(ConfigManager.activePreset())) {
                TextFieldWidget f = rowFields.get(i);
                ctx.fill(f.getX() - 5, f.getY() + 6, f.getX() - 1, f.getY() + 14, ACCENT);
            }
        }
        if (ConfigManager.presets().isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("No presets yet. Save your current settings above."), width / 2, 70, 0xFFAAAAAA);
        }
        if (!status.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(status), width / 2, height - 72 < 60 ? 60 : height - 72, 0xFFFFFFAA);
        }
    }
}
