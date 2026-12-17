package dev.zyad.pingdisplay.gui;

import com.google.gson.Gson;
import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.config.Settings;
import dev.zyad.pingdisplay.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Main settings screen. Edits a working copy of the settings; nothing is written to disk until Save is pressed.
 * Layout is computed from the current GUI size so everything stays on screen at any scale/resolution.
 */
public class SettingsScreen extends Screen {
    private static final Gson GSON = new Gson();
    private static final int ACCENT = 0xFF4FA3FF;
    private static final int PANEL = 0xFF16181D;
    private static final int LINE = 0xFF2A2E36;

    private final Screen parent;
    private final Settings work;
    private String savedJson;
    private boolean dirty;
    private long savedAtMs;

    private final List<Opt> all = OptionRegistry.all();
    private final ArrayDeque<Entry> undo = new ArrayDeque<>();
    private final ArrayDeque<Entry> redo = new ArrayDeque<>();

    private Opt.Category category = Opt.Category.GENERAL;
    private int page;
    private int pageCount = 1;
    private String query = "";
    private boolean showAdvanced;
    private boolean compact;
    private int leftX;
    private int rightX;
    private int top;
    private int bottom;
    private int pageLabelX;
    private int pageLabelY;

    private TextFieldWidget searchField;
    private ButtonWidget undoBtn;
    private ButtonWidget redoBtn;
    private ButtonWidget prevBtn;
    private ButtonWidget nextBtn;
    private ButtonWidget saveBtn;
    private ButtonWidget advBtn;
    private ButtonWidget compactCatBtn;
    private final Map<Opt.Category, ButtonWidget> catButtons = new EnumMap<>(Opt.Category.class);
    private final List<ClickableWidget> optionWidgets = new ArrayList<>();
    private final List<RowLabel> labels = new ArrayList<>();
    private final Map<Opt, ButtonWidget> swatches = new java.util.HashMap<>();

    private record RowLabel(String text, int x, int y) { }

    private record Change(Opt o, Object before, Object after) { }

    private static final class Entry {
        final List<Change> list = new ArrayList<>();
        long time;
        Entry(long time) { this.time = time; }
    }

    public SettingsScreen(Screen parent) {
        super(Text.literal("Ping Display"));
        this.parent = parent;
        this.work = ConfigManager.saved().copy();
        this.savedJson = GSON.toJson(work);
        ConfigManager.setPreview(work);
    }

    public Settings work() { return work; }

    // ------------------------------------------------------------------ layout

    @Override
    protected void init() {
        compact = width < 420 || height < 260;
        leftX = compact ? 8 : 112;
        rightX = width - 8;
        top = compact ? 58 : 36;
        bottom = height - 60;
        catButtons.clear();
        optionWidgets.clear();
        labels.clear();
        swatches.clear();

        int sw = Math.min(150, Math.max(90, width / 3));
        searchField = new TextFieldWidget(textRenderer, width - 8 - sw, 6, sw, 18, Text.literal("Search"));
        searchField.setPlaceholder(Text.literal("Search settings..."));
        searchField.setText(query);
        searchField.setChangedListener(q -> {
            if (q.equals(query)) return;
            query = q;
            page = 0;
            buildOptions();
        });
        addDrawableChild(searchField);

        if (compact) {
            compactCatBtn = addDrawableChild(ButtonWidget.builder(compactCatText(), b -> {
                Opt.Category[] cs = Opt.Category.values();
                category = cs[(category.ordinal() + 1) % cs.length];
                page = 0;
                clearSearch();
                b.setMessage(compactCatText());
                buildOptions();
            }).dimensions(8, 32, width - 16, 20).build());
        } else {
            int y = 36;
            for (Opt.Category c : Opt.Category.values()) {
                ButtonWidget b = addDrawableChild(ButtonWidget.builder(catText(c), btn -> {
                    category = c;
                    page = 0;
                    clearSearch();
                    refreshCategoryButtons();
                    buildOptions();
                }).dimensions(8, y, 96, 18).build());
                catButtons.put(c, b);
                y += 20;
            }
        }

        // footer row 1: paging + undo/redo/reset
        int y1 = height - 54;
        int x = 8;
        prevBtn = addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> { page--; buildOptions(); })
                .dimensions(x, y1, 20, 20).build());
        x += 24;
        pageLabelX = x + 6;
        pageLabelY = y1 + 6;
        x += 44;
        nextBtn = addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> { page++; buildOptions(); })
                .dimensions(x, y1, 20, 20).build());
        x += 24;

        String[] names = {"Undo", "Redo", "Reset", "Reset All"};
        int gap = 4;
        int usable = (width - 8 - x) - gap * 3;
        int[] ws = new int[4];
        int sum = 0;
        for (int i = 0; i < 4; i++) {
            ws[i] = textRenderer.getWidth(names[i]) + 12;
            sum += ws[i];
        }
        if (sum > usable) {
            for (int i = 0; i < 4; i++) ws[i] = Math.max(16, ws[i] * usable / Math.max(1, sum));
        }
        undoBtn = addDrawableChild(ButtonWidget.builder(Text.literal(names[0]), b -> doUndo())
                .dimensions(x, y1, ws[0], 20).tooltip(Tooltip.of(Text.literal("Revert the most recent change."))).build());
        x += ws[0] + gap;
        redoBtn = addDrawableChild(ButtonWidget.builder(Text.literal(names[1]), b -> doRedo())
                .dimensions(x, y1, ws[1], 20).tooltip(Tooltip.of(Text.literal("Re-apply a change you undid."))).build());
        x += ws[1] + gap;
        addDrawableChild(ButtonWidget.builder(Text.literal(names[2]), b -> resetShown())
                .dimensions(x, y1, ws[2], 20).tooltip(Tooltip.of(Text.literal("Reset the settings on this category (or the search results) to default."))).build());
        x += ws[2] + gap;
        addDrawableChild(ButtonWidget.builder(Text.literal(names[3]), b -> confirmResetAll())
                .dimensions(x, y1, ws[3], 20).tooltip(Tooltip.of(Text.literal("Reset every setting to default. You can still undo it."))).build());

        // footer row 2: save / cancel / advanced
        int y2 = height - 28;
        int bw = Math.min(110, (width - 16 - 8) / 3);
        int x0 = (width - (bw * 3 + 8)) / 2;
        saveBtn = addDrawableChild(ButtonWidget.builder(Text.literal("Save"), b -> save())
                .dimensions(x0, y2, bw, 20).tooltip(Tooltip.of(Text.literal("Apply and permanently save your changes."))).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), b -> requestLeave())
                .dimensions(x0 + bw + 4, y2, bw, 20).tooltip(Tooltip.of(Text.literal("Close without saving."))).build());
        advBtn = addDrawableChild(ButtonWidget.builder(advText(), b -> {
            showAdvanced = !showAdvanced;
            b.setMessage(advText());
            page = 0;
            buildOptions();
        }).dimensions(x0 + (bw + 4) * 2, y2, bw, 20)
                .tooltip(Tooltip.of(Text.literal("Show extra settings such as custom formats, padding and animation speed."))).build());

        refreshCategoryButtons();
        buildOptions();
    }

    private Text catText(Opt.Category c) {
        Text t = Text.literal((c == category ? "\u25B6 " : "  ") + c.label);
        return c == category ? t.copy().formatted(Formatting.AQUA) : t;
    }

    private Text compactCatText() {
        return Text.literal("Category: ").append(Text.literal(category.label).formatted(Formatting.AQUA));
    }

    private Text advText() {
        return Text.literal("Advanced: ").append(Text.literal(showAdvanced ? "On" : "Off")
                .formatted(showAdvanced ? Formatting.GREEN : Formatting.GRAY));
    }

    private void refreshCategoryButtons() {
        for (Map.Entry<Opt.Category, ButtonWidget> e : catButtons.entrySet()) {
            e.getValue().setMessage(catText(e.getKey()));
        }
    }

    private void clearSearch() {
        if (!query.isEmpty()) {
            query = "";
            searchField.setText("");
        }
    }

    private List<Opt> visible() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Opt> r = new ArrayList<>();
        for (Opt o : all) {
            if (!q.isEmpty()) {
                if (o.label.toLowerCase(Locale.ROOT).contains(q)
                        || o.tip.toLowerCase(Locale.ROOT).contains(q)
                        || o.cat.label.toLowerCase(Locale.ROOT).contains(q)) {
                    r.add(o);
                }
            } else if (o.cat == category && (!o.advanced || showAdvanced)) {
                r.add(o);
            }
        }
        return r;
    }

    private void buildOptions() {
        for (ClickableWidget w : optionWidgets) remove(w);
        optionWidgets.clear();
        labels.clear();
        swatches.clear();

        List<Opt> list = visible();
        int stride = 24;
        int perPage = Math.max(1, (bottom - top) / stride);
        pageCount = Math.max(1, (list.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pageCount - 1));

        int colW = Math.min(rightX - leftX, 320);
        int colX = leftX + ((rightX - leftX) - colW) / 2;
        int y = top;
        for (int i = page * perPage; i < Math.min(list.size(), (page + 1) * perPage); i++) {
            create(list.get(i), colX, y, colW);
            y += stride;
        }
        updateState();
    }

    private <T extends ClickableWidget> T track(T w) {
        addDrawableChild(w);
        optionWidgets.add(w);
        return w;
    }

    private void create(Opt o, int x, int y, int w) {
        Tooltip tip = Tooltip.of(Text.literal(o.tip));
        switch (o.type) {
            case BOOL: {
                track(ButtonWidget.builder(boolText(o, (Boolean) o.get.apply(work)), btn -> {
                    boolean nv = !(Boolean) o.get.apply(work);
                    change(o, nv);
                    btn.setMessage(boolText(o, nv));
                }).dimensions(x, y, w, 20).tooltip(tip).build());
                break;
            }
            case ENUM: {
                track(ButtonWidget.builder(enumText(o, o.get.apply(work)), btn -> {
                    Object cur = o.get.apply(work);
                    int idx = 0;
                    for (int i = 0; i < o.values.length; i++) {
                        if (o.values[i] == cur) idx = i;
                    }
                    Object nv = o.values[(idx + 1) % o.values.length];
                    change(o, nv);
                    btn.setMessage(enumText(o, nv));
                }).dimensions(x, y, w, 20).tooltip(tip).build());
                break;
            }
            case INT: {
                IntSlider slider = new IntSlider(x, y, w, o, (Integer) o.get.apply(work));
                slider.setTooltip(tip);
                track(slider);
                break;
            }
            case TEXT: {
                int cw = Math.min(150, w / 2);
                int labelW = w - cw;
                labels.add(new RowLabel(textRenderer.trimToWidth(o.label, labelW - 6), x, y + 6));
                TextFieldWidget tf = new TextFieldWidget(textRenderer, x + labelW, y, cw, 20, Text.literal(o.label));
                tf.setMaxLength(o.maxLen);
                tf.setText((String) o.get.apply(work));
                tf.setTooltip(tip);
                tf.setChangedListener(v -> change(o, v));
                track(tf);
                break;
            }
            case COLOR: {
                int cw = Math.min(150, w / 2);
                int labelW = w - cw;
                labels.add(new RowLabel(textRenderer.trimToWidth(o.label, labelW - 6), x, y + 6));
                ButtonWidget swatch = ButtonWidget.builder(swatchText((String) o.get.apply(work)), btn -> openPicker(o))
                        .dimensions(x + w - 20, y, 20, 20)
                        .tooltip(Tooltip.of(Text.literal("Open the RGB color picker."))).build();
                swatches.put(o, swatch);
                TextFieldWidget tf = new TextFieldWidget(textRenderer, x + labelW, y, cw - 22, 20, Text.literal(o.label));
                tf.setMaxLength(7);
                tf.setText((String) o.get.apply(work));
                tf.setTooltip(tip);
                tf.setChangedListener(v -> {
                    boolean ok = ColorUtil.isHex(v);
                    tf.setEditableColor(ok ? 0xFFE0E0E0 : 0xFFFF5555);
                    if (ok) {
                        String n = ColorUtil.hex(ColorUtil.parse(v, 0));
                        change(o, n);
                        swatch.setMessage(swatchText(n));
                    }
                });
                track(tf);
                track(swatch);
                break;
            }
            case ACTION: {
                track(ButtonWidget.builder(Text.literal(o.label), btn -> o.action.accept(this))
                        .dimensions(x, y, w, 20).tooltip(tip).build());
                break;
            }
            default:
                break;
        }
    }

    private Text boolText(Opt o, boolean v) {
        return Text.literal(o.label + ": ").append(Text.literal(v ? "ON" : "OFF").formatted(v ? Formatting.GREEN : Formatting.RED));
    }

    private Text enumText(Opt o, Object v) {
        return Text.literal(o.label + ": ").append(Text.literal(String.valueOf(v)).formatted(Formatting.YELLOW));
    }

    private Text swatchText(String hex) {
        return Text.literal("\u25A0").setStyle(Style.EMPTY.withColor(ColorUtil.parse(hex, 0xFFFFFF)));
    }

    private final class IntSlider extends SliderWidget {
        private final Opt o;
        private int cur;

        IntSlider(int x, int y, int w, Opt o, int value) {
            super(x, y, w, 20, Text.empty(), (value - o.min) / (double) Math.max(1, o.max - o.min));
            this.o = o;
            this.cur = value;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            if (o == null) return;
            setMessage(Text.literal(o.label + ": " + cur + o.suffix));
        }

        @Override
        protected void applyValue() {
            int v = o.min + (int) Math.round(this.value * (o.max - o.min));
            v = o.min + Math.round((v - o.min) / (float) o.step) * o.step;
            v = Math.max(o.min, Math.min(o.max, v));
            this.value = (v - o.min) / (double) Math.max(1, o.max - o.min);
            if (v != cur) {
                cur = v;
                change(o, v);
            }
            updateMessage();
        }
    }

    // ------------------------------------------------------------------ editing / undo

    void change(Opt o, Object nv) {
        Object old = o.get.apply(work);
        if (Objects.equals(old, nv)) return;
        push(new Change(o, old, nv));
        o.set.accept(work, nv);
        afterEdit();
    }

    private void push(Change c) {
        long now = System.currentTimeMillis();
        Entry top = undo.peek();
        boolean mergeable = c.o().type == Opt.Type.INT || c.o().type == Opt.Type.TEXT || c.o().type == Opt.Type.COLOR;
        if (mergeable && top != null && top.list.size() == 1 && top.list.get(0).o() == c.o() && now - top.time < 800) {
            Change old = top.list.get(0);
            top.list.set(0, new Change(c.o(), old.before(), c.after()));
            top.time = now;
            if (Objects.equals(old.before(), c.after())) undo.pop();
        } else {
            Entry e = new Entry(now);
            e.list.add(c);
            undo.push(e);
        }
        redo.clear();
    }

    private void afterEdit() {
        ConfigManager.touch();
        recomputeDirty();
        updateState();
    }

    private void afterBulk() {
        ConfigManager.touch();
        recomputeDirty();
        clearAndInit();
    }

    private void recomputeDirty() {
        dirty = !GSON.toJson(work).equals(savedJson);
    }

    private void updateState() {
        if (undoBtn != null) undoBtn.active = !undo.isEmpty();
        if (redoBtn != null) redoBtn.active = !redo.isEmpty();
        if (saveBtn != null) saveBtn.active = dirty;
        if (prevBtn != null) prevBtn.active = page > 0;
        if (nextBtn != null) nextBtn.active = page < pageCount - 1;
    }

    private void doUndo() {
        Entry e = undo.poll();
        if (e == null) return;
        for (int i = e.list.size() - 1; i >= 0; i--) {
            Change c = e.list.get(i);
            c.o().set.accept(work, c.before());
        }
        redo.push(e);
        afterBulk();
    }

    private void doRedo() {
        Entry e = redo.poll();
        if (e == null) return;
        for (Change c : e.list) c.o().set.accept(work, c.after());
        undo.push(e);
        afterBulk();
    }

    private void applyDefaults(List<Opt> list) {
        Entry e = new Entry(System.currentTimeMillis());
        for (Opt o : list) {
            if (o.type == Opt.Type.ACTION) continue;
            Object def = o.get.apply(OptionRegistry.DEFAULTS);
            Object cur = o.get.apply(work);
            if (!Objects.equals(def, cur)) {
                e.list.add(new Change(o, cur, def));
                o.set.accept(work, def);
            }
        }
        if (!e.list.isEmpty()) {
            undo.push(e);
            redo.clear();
        }
        afterBulk();
    }

    private void resetShown() {
        List<Opt> list;
        if (query.isBlank()) {
            list = new ArrayList<>();
            for (Opt o : all) {
                if (o.cat == category) list.add(o);
            }
        } else {
            list = visible();
        }
        applyDefaults(list);
    }

    private void confirmResetAll() {
        client.setScreen(new ConfirmScreen(yes -> {
            client.setScreen(this);
            if (yes) applyDefaults(all);
        }, Text.literal("Reset all settings?"), Text.literal("Every setting returns to its default value. You can still undo this before saving.")));
    }

    // ------------------------------------------------------------------ actions

    private void save() {
        ConfigManager.commit(work);
        savedJson = GSON.toJson(work);
        dirty = false;
        savedAtMs = System.currentTimeMillis();
        updateState();
    }

    private void requestLeave() {
        if (!dirty) {
            leave();
            return;
        }
        int n = undo.size();
        client.setScreen(new ConfirmScreen(yes -> {
            if (yes) leave();
            else client.setScreen(this);
        }, Text.literal("Discard unsaved changes?"),
                Text.literal("You have " + n + " unsaved change" + (n == 1 ? "" : "s") + ". They will be lost.")));
    }

    private void leave() {
        ConfigManager.setPreview(null);
        client.setScreen(parent);
    }

    @Override
    public void close() {
        requestLeave();
    }

    void openPresets() {
        Runnable go = () -> {
            ConfigManager.setPreview(null);
            client.setScreen(new PresetScreen(parent));
        };
        if (!dirty) {
            go.run();
            return;
        }
        client.setScreen(new ConfirmScreen(yes -> {
            if (yes) go.run();
            else client.setScreen(this);
        }, Text.literal("Discard unsaved changes?"),
                Text.literal("Opening presets discards your unsaved changes. Press Save first to keep them.")));
    }

    void openHudEditor() {
        client.setScreen(new HudEditScreen(this, work));
    }

    private void openPicker(Opt o) {
        String cur = (String) o.get.apply(work);
        client.setScreen(new ColorPickerScreen(this, cur, hex -> {
            change(o, hex);
            buildOptions();
        }));
    }

    /** Called by the HUD editor on Done: records the position/size edits so they can be undone. */
    void finishHudEdit(int ox, int oy, int osc) {
        Entry e = new Entry(System.currentTimeMillis());
        if (ox != work.hudX) e.list.add(new Change(OptionRegistry.byKey("hud.x"), ox, work.hudX));
        if (oy != work.hudY) e.list.add(new Change(OptionRegistry.byKey("hud.y"), oy, work.hudY));
        if (osc != work.hudScalePct) e.list.add(new Change(OptionRegistry.byKey("hud.scale"), osc, work.hudScalePct));
        if (!e.list.isEmpty()) {
            undo.push(e);
            redo.clear();
        }
        ConfigManager.touch();
        recomputeDirty();
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(0, 0, width, 30, PANEL);
        ctx.fill(0, 30, width, 31, ACCENT);
        ctx.fill(0, height - 60, width, height, PANEL);
        ctx.fill(0, height - 61, width, height - 60, LINE);
        if (!compact) ctx.fill(4, 33, 108, height - 64, 0x80000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        Text title = Text.literal("Ping Display").formatted(Formatting.BOLD);
        ctx.drawText(textRenderer, title, 8, 11, 0xFFFFFFFF, true);
        int tx = 8 + textRenderer.getWidth(title) + 10;
        if (dirty) {
            ctx.drawText(textRenderer, Text.literal("\u25CF Unsaved changes"), tx, 11, 0xFFFFAA00, true);
        } else if (System.currentTimeMillis() - savedAtMs < 2500) {
            ctx.drawText(textRenderer, Text.literal("Saved"), tx, 11, 0xFF55FF55, true);
        }

        for (RowLabel l : labels) {
            ctx.drawText(textRenderer, Text.literal(l.text()), l.x(), l.y(), 0xFFE0E0E0, false);
        }
        ctx.drawText(textRenderer, Text.literal((page + 1) + "/" + pageCount), pageLabelX, pageLabelY, 0xFFE0E0E0, false);
        if (optionWidgets.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("No settings match your search."),
                    (leftX + rightX) / 2, top + 10, 0xFFAAAAAA);
        }
    }
}
