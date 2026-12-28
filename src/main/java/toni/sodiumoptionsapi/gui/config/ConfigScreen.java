package toni.sodiumoptionsapi.gui.config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import me.jellysquid.mods.sodium.client.SodiumClientMod;
import me.jellysquid.mods.sodium.client.gui.SodiumGameOptions;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionFlag;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import toni.sodiumoptionsapi.legacy.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import toni.sodiumoptionsapi.SodiumOptionsAPI;

/**
 * The video settings in the layout newer Sodium versions have: mods and their pages on the left,
 * every option in one list, the tooltip beside it, search on top. Written from scratch after how that screen looks
 * and behaves in the game; it contains no code of Sodium 0.6 or later.
 */
public final class ConfigScreen extends Screen {
    private static final int LINE = 18;
    private static final int BAR = 20;
    private static final int SIDEBAR = 125;
    private static final int MOD_ENTRY = 29;
    private static final int MOD_ICON = 19;
    private static final int LIST_WIDTH = 207;
    private static final int NORMAL_WIDTH = 556;
    private static final int INDENT = 3;
    private static final int SCROLLBAR = 7;
    private static final int BUTTON_WIDTH = 65;
    private static final int DONATE_WIDTH = 100;
    private static final int TEXT_LINE = 11;

    private static final int PANEL = 0x90000000;
    private static final int PANEL_HOVERED = 0xE0000000;
    private static final int PANEL_DISABLED = 0x50000000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFFA0A0A0;

    private enum Kind {
        MOD, PAGE, GROUP
    }

    private record Heading(int y, Kind kind, Component text, ConfigModel.Mod mod) {
    }

    private record SideEntry(int y, int height, ConfigModel.Mod mod, ConfigModel.Page page) {
    }

    private record Line(Row row, Theme theme) {
    }

    private record Button(int x, int y, int width, Component text, boolean enabled, Runnable action) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + BAR;
        }
    }

    private final Screen previous;
    private final ConfigModel model;
    private final List<Heading> headings = new ArrayList<>();
    private final List<Line> lines = new ArrayList<>();
    private final List<SideEntry> side = new ArrayList<>();
    private final Map<ConfigModel.Page, Integer> pageTops = new IdentityHashMap<>();
    private ConfigModel.Page selected;
    private final List<HeadingAddon.Part> parts = new ArrayList<>();

    // layout, set in init
    private int left;
    private int right;
    private int top;
    private int listTop;
    private int bottom;
    private int listBottom;
    private int listLeft;
    private int listRight;
    private int searchRight;
    private int sideTop;
    private boolean compact;
    private EditBox search;
    private Component hint;
    private String query = "";

    private int contentHeight;
    private int sideHeight;
    private double scroll;
    private double scrollTarget;
    private double sideScroll;
    private long lastFrame;
    private long scrolledAt;
    private boolean draggingBar;
    private Row pressed;
    /** The row picked with the keyboard, until the mouse moves. */
    private Row keyRow;
    private int lastMouseX;
    private int lastMouseY;

    ConfigScreen(Screen previous, List<OptionPage> pages) {
        super(Component.translatable("options.videoTitle"));
        this.previous = previous;
        this.model = new ConfigModel(pages, this);
        for (ConfigModel.Mod mod : model.mods) {
            for (ConfigModel.Page page : mod.pages()) if (selected == null && page.open() == null) selected = page;
        }
    }

    // ---- layout

    @Override
    protected void init() {
        boolean inset = width >= 640;
        // on a large screen (or at a small gui scale) the list takes the extra room
        int total = inset ? Math.min(Math.max(NORMAL_WIDTH, width * 2 / 3), width - 100) : width;
        left = (width - total) / 2;
        right = left + total - 5;
        top = inset ? 6 : 0;
        listTop = top + BAR + 5;
        sideTop = inset ? listTop : top + BAR;
        bottom = height - (inset ? 6 : 5);
        listLeft = left + SIDEBAR + INDENT;
        // too narrow for the buttons beside the list: they go below it
        compact = right - listLeft < LIST_WIDTH + 5 + SCROLLBAR + 5 + BUTTON_WIDTH;
        listBottom = compact ? bottom - BAR - 5 : bottom;
        listRight = Math.min(listLeft + LIST_WIDTH + Math.max(0, total - NORMAL_WIDTH), right - 5 - SCROLLBAR);

        if (search != null) query = search.getValue();
        searchRight = donationShown() ? right - BAR - 3 - DONATE_WIDTH - 5 : right;
        hint = toni.sodiumoptionsapi.legacy.LegacyText.translatable("sodium_options_api.search", "Search...");
        search = new EditBox(font, left + 5, top + 6, searchRight - left - 10 - BAR, 10, hint);
        search.setBordered(false);
        search.setMaxLength(64);
        search.setValue(query);
        search.setResponder(text -> {
            if (text.equals(query)) return;
            query = text;
            scroll = scrollTarget = 0;
            fill();
        });
        addWidget(search);
        // holding a key down repeats it
        minecraft.keyboardHandler.setSendRepeatsToGui(true);
        fill();
    }

    /** Puts every row that matches the search in its place. */
    private void fill() {
        headings.clear();
        lines.clear();
        side.clear();
        pageTops.clear();
        parts.clear();
        keyRow = null;
        Set<Row> found = query.isBlank() ? null : model.search(query);

        int y = 0;
        int sideY = 0;
        for (ConfigModel.Mod mod : model.mods) {
            side.add(new SideEntry(sideY, MOD_ENTRY, mod, null));
            sideY += MOD_ENTRY;
            boolean modShown = false;
            for (ConfigModel.Page page : mod.pages()) {
                side.add(new SideEntry(sideY, LINE, mod, page));
                sideY += LINE;
                boolean pageShown = false;
                for (ConfigModel.Group group : page.groups()) {
                    List<Row> rows = found == null ? group.rows() : group.rows().stream().filter(found::contains).toList();
                    if (rows.isEmpty()) continue;
                    if (!modShown) {
                        if (y > 0) y += 12;
                        pageTops.put(page, y);
                        headings.add(new Heading(y, Kind.MOD, Component.literal(mod.details().name()), mod));
                        y += LINE;
                        if (found == null) y += addons(mod, y - LINE);
                        modShown = true;
                    }
                    if (!pageShown) {
                        pageTops.putIfAbsent(page, y);
                        y += 6;
                        headings.add(new Heading(y, Kind.PAGE, page.name(), mod));
                        y += LINE;
                        pageShown = true;
                    }
                    y += 3;
                    if (group.name() != null) {
                        headings.add(new Heading(y, Kind.GROUP, group.name(), mod));
                        y += LINE;
                    }
                    for (Row row : rows) {
                        row.place(listLeft + INDENT, y, listRight - listLeft - INDENT);
                        lines.add(new Line(row, mod.details().theme()));
                        y += Row.HEIGHT;
                    }
                }
            }
        }
        contentHeight = y;
        sideHeight = sideY;
        scrollTarget = Mth.clamp(scrollTarget, 0, maxScroll());
        scroll = Mth.clamp(scroll, 0, maxScroll());
        sideScroll = Mth.clamp(sideScroll, 0, maxSideScroll());
    }

    /** Asks the heading addons for parts on this mod's heading; returns the room they need under it. */
    private int addons(ConfigModel.Mod mod, int headingY) {
        int room = 0;
        String id = publicId(mod);
        for (HeadingAddon addon : ConfigScreens.headingAddons()) {
            try {
                HeadingAddon.Part part = addon.create(this, id,
                    new HeadingAddon.Layout(listLeft, listTop + headingY, listRight - listLeft, LINE, this::offset, listTop, listBottom));
                if (part == null) continue;
                parts.add(part);
                room += Math.max(0, part.height());
            } catch (RuntimeException | LinkageError e) {
                SodiumOptionsAPI.LOG.error("A heading addon failed, leaving it out", e);
            }
        }
        return room;
    }

    private static String publicId(ConfigModel.Mod mod) {
        return ModDetails.isSodium(mod.id()) ? "sodium" : mod.id();
    }

    private int maxScroll() {
        return Math.max(0, contentHeight - (listBottom - listTop));
    }

    private int maxSideScroll() {
        return Math.max(0, sideHeight - (height - top - sideTop));
    }

    /** The scroll position in whole pixels, as drawn. */
    private int offset() {
        return (int) Math.round(scroll);
    }

    private List<Button> buttons() {
        List<Button> buttons = new ArrayList<>();
        if (donationShown()) {
            buttons.add(new Button(right - BAR - 3 - DONATE_WIDTH, top, DONATE_WIDTH, toni.sodiumoptionsapi.legacy.LegacyText.translatable("sodium.options.buttons.donate", "Buy us a coffee!"), true,
                () -> Util.getPlatform().openUri("https://caffeinemc.net/donate")));
            buttons.add(new Button(right - BAR, top, BAR, Component.literal("x"), true, this::hideDonation));
        }
        if (!query.isEmpty()) buttons.add(new Button(searchRight - BAR, top, BAR, Component.literal("x"), true, () -> search.setValue("")));
        boolean changes = model.hasChanges();
        int x = right - BUTTON_WIDTH;
        int y = bottom - BAR;
        int stepX = compact ? -(BUTTON_WIDTH + 5) : 0;
        int stepY = compact ? 0 : -(BAR + 5);
        buttons.add(new Button(x, y, BUTTON_WIDTH, CommonComponents.GUI_DONE, !changes, this::onClose));
        buttons.add(new Button(x + stepX, y + stepY, BUTTON_WIDTH, toni.sodiumoptionsapi.legacy.LegacyText.translatable("sodium.options.buttons.apply", "Apply"), changes, this::apply));
        if (changes) buttons.add(new Button(x + 2 * stepX, y + 2 * stepY, BUTTON_WIDTH, toni.sodiumoptionsapi.legacy.LegacyText.translatable("sodium.options.buttons.undo", "Undo"), true, this::undo));
        return buttons;
    }

    // ---- drawing

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
        GuiGraphics g = new GuiGraphics(pose);
        renderBackground(pose);
        animate();
        if (mouseX != lastMouseX || mouseY != lastMouseY) keyRow = null;
        lastMouseX = mouseX;
        lastMouseY = mouseY;

        g.fill(left, top, searchRight, top + BAR, PANEL);
        search.render(pose, mouseX, mouseY, delta);
        if (search.getValue().isEmpty() && !search.isFocused()) g.drawString(font, hint, search.x, search.y, GRAY);
        drawSidebar(g, mouseX, mouseY);
        Row active = drawList(g, mouseX, mouseY, delta);
        for (Button b : buttons()) {
            boolean hovered = b.enabled() && b.contains(mouseX, mouseY);
            g.fill(b.x(), b.y(), b.x() + b.width(), b.y() + BAR, hovered ? PANEL_HOVERED : b.enabled() ? PANEL : PANEL_DISABLED);
            g.drawString(font, b.text(), b.x() + (b.width() - font.width(b.text())) / 2, b.y() + 6, b.enabled() ? WHITE : GRAY);
        }
        if (active != null) drawTooltip(g, active);
    }

    private void animate() {
        long now = Util.getMillis();
        double passed = Math.min(100, now - lastFrame);
        lastFrame = now;
        if (Math.abs(scrollTarget - scroll) < 0.5) scroll = scrollTarget;
        else scroll += (scrollTarget - scroll) * (1 - Math.exp(-passed / 40.0));
    }

    private void drawSidebar(GuiGraphics g, int mouseX, int mouseY) {
        int sideBottom = height - top;
        int edge = left + SIDEBAR;
        g.fill(left, sideTop, edge, sideBottom, PANEL_DISABLED);
        g.enableScissor(left, sideTop, edge, sideBottom);
        for (SideEntry entry : side) {
            int y = sideTop + entry.y() - (int) sideScroll;
            if (y + entry.height() < sideTop || y > sideBottom) continue;
            ModDetails details = entry.mod().details();
            Theme theme = details.theme();
            if (entry.page() == null) {
                details.drawIcon(g, left + 4, y + 5, MOD_ICON);
                int text = left + 27;
                boolean version = !details.version().isEmpty();
                Row.drawFitting(g, font, Component.literal(details.name()), text, y + (version ? 6 : 11), edge - 4 - text, theme.light());
                if (version) Row.drawFitting(g, font, Component.literal(details.version()), text, y + 17, edge - 4 - text, theme.light());
                continue;
            }
            boolean isSelected = entry.page() == selected;
            boolean hovered = overSidebar(mouseX, mouseY) && mouseY >= y && mouseY < y + LINE;
            if (isSelected || !hovered) g.fill(left, y, edge, y + LINE, isSelected ? PANEL : 0x40000000);
            if (isSelected) g.fill(edge - 3, y, edge, y + LINE, theme.light());
            int color = isSelected || hovered ? theme.light() : theme.dim();
            int text = left + 8;
            if (entry.page().open() != null) {
                arrow(g, text, y + 5, 1, color);
                text += 11;
            }
            Row.drawFitting(g, font, entry.page().name(), text, y + 5, edge - 6 - text, color);
        }
        g.disableScissor();
    }

    /** Draws the list and returns the row whose tooltip is shown, or null. */
    private Row drawList(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int offset = offset();
        int shift = listTop - offset;
        boolean over = overList(mouseX, mouseY) && mouseX < listRight && !draggingBar;
        Row active = null;
        g.enableScissor(listLeft, listTop, listRight, listBottom);
        g.pose().pushPose();
        g.pose().translate(0, shift, 0);
        int from = offset - LINE;
        int to = offset + listBottom - listTop;
        for (Heading h : headings) if (h.y() > from && h.y() < to) drawHeading(g, h);
        // outside the list, the mouse is nowhere for the rows
        int rowMouseX = over ? mouseX : -1000;
        int rowMouseY = over ? mouseY - shift : -1000000;
        for (Line line : lines) {
            Row row = line.row();
            if (row.y <= from || row.y >= to) continue;
            boolean isActive = pressed != null ? row == pressed : keyRow != null ? row == keyRow : row.contains(rowMouseX, rowMouseY);
            if (isActive) active = row;
            row.draw(g, line.theme(), rowMouseX, rowMouseY, delta, isActive);
            if (row == keyRow) g.renderOutline(row.x, row.y, row.width, Row.HEIGHT, line.theme().light());
        }
        g.pose().popPose();
        for (HeadingAddon.Part part : parts) part.render(g.pose(), draggingBar ? -1000 : mouseX, mouseY, delta);
        g.disableScissor();

        if (lines.isEmpty()) {
            g.drawString(font, toni.sodiumoptionsapi.legacy.LegacyText.translatable("sodium_options_api.no_results", "No settings found"), listLeft + 6, listTop + 5, GRAY);
        }
        if (maxScroll() > 0 && (draggingBar || overBar(mouseX, mouseY) || Util.getMillis() - scrolledAt < 1000)) {
            int x = listRight + 5;
            g.fill(x, listTop, x + SCROLLBAR, listBottom, 0x60000000);
            int size = thumbSize();
            int y = listTop + (int) Math.round(scroll / maxScroll() * (listBottom - listTop - size));
            g.fill(x, y, x + SCROLLBAR, y + size, 0x33FFFFFF);
        }
        return active;
    }

    private void drawHeading(GuiGraphics g, Heading h) {
        ModDetails details = h.mod().details();
        Theme theme = details.theme();
        switch (h.kind()) {
            case MOD -> {
                g.fill(listLeft, h.y(), listRight, h.y() + LINE, 0xB4000000);
                details.drawIcon(g, listLeft + 4, h.y() + 4, 10);
                Row.drawFitting(g, font, h.text().copy().withStyle(ChatFormatting.BOLD), listLeft + 18, h.y() + 5, listRight - listLeft - 24, theme.light());
            }
            case PAGE -> {
                g.fill(listLeft, h.y(), listRight, h.y() + LINE, PANEL);
                int cx = listLeft + 8;
                int cy = h.y() + 8;
                g.fill(cx - 2, cy, cx + 3, cy + 1, theme.base());
                g.fill(cx - 1, cy - 1, cx + 2, cy + 2, theme.base());
                g.fill(cx, cy - 2, cx + 1, cy + 3, theme.base());
                Row.drawFitting(g, font, h.text(), listLeft + 16, h.y() + 5, listRight - listLeft - 22, theme.base());
            }
            case GROUP -> {
                g.fill(listLeft + INDENT, h.y(), listRight, h.y() + LINE, 0x70000000);
                Row.drawFitting(g, font, h.text().copy().withStyle(ChatFormatting.BOLD), listLeft + INDENT + Row.PADDING, h.y() + 5, listRight - listLeft - 15, WHITE);
            }
        }
    }

    private void drawTooltip(GuiGraphics g, Row row) {
        Component tooltip = row.tooltip();
        Component impact = row.impact();
        boolean empty = tooltip == null || tooltip.getString().isEmpty();
        if (empty && impact == null) return;

        int besideX = listRight + 5 + SCROLLBAR;
        int beside = Math.min(200, right - besideX);
        boolean fitsBeside = !compact && beside >= 140;
        int boxWidth = fitsBeside ? beside : listRight - listLeft - 3 * INDENT;
        List<FormattedCharSequence> text = new ArrayList<>();
        if (!empty) text.addAll(font.split(tooltip, boxWidth - 8));
        if (impact != null) text.addAll(font.split(impact, boxWidth - 8));
        int boxHeight = text.size() * TEXT_LINE + 6;
        int rowTop = listTop + row.y - offset();

        int x;
        int y;
        if (fitsBeside) {
            x = besideX;
            y = Mth.clamp(rowTop, listTop, Math.max(listTop, height - 5 - boxHeight));
            int middle = Mth.clamp(rowTop + Row.HEIGHT / 2, y + 5, y + boxHeight - 5);
            arrow(g, x - 4, middle - 4, -1, PANEL);
        } else {
            x = listLeft + 2 * INDENT;
            int below = rowTop + Row.HEIGHT + INDENT;
            int above = rowTop - INDENT - boxHeight;
            y = below + boxHeight <= height - 5 || above < 0 ? Math.max(0, Math.min(below, height - boxHeight)) : above;
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 100);
        g.fill(x, y, x + boxWidth, y + boxHeight, fitsBeside ? PANEL : 0xF0000000);
        for (int i = 0; i < text.size(); i++) g.drawString(font, text.get(i), x + 4, y + 4 + i * TEXT_LINE, WHITE);
        g.pose().popPose();
    }

    /** A small triangle, 4 wide and 8 high, pointing right (1) or left (-1). */
    private static void arrow(GuiGraphics g, int x, int y, int direction, int color) {
        for (int i = 0; i < 4; i++) {
            int column = direction > 0 ? x + i : x + 3 - i;
            g.fill(column, y + i, column + 1, y + 8 - i, color);
        }
    }

    private int thumbSize() {
        int space = listBottom - listTop;
        return Mth.clamp(space * space / Math.max(1, contentHeight), 16, Math.max(16, space));
    }

    private boolean overSidebar(double x, double y) {
        return x >= left && x < left + SIDEBAR && y >= sideTop && y < height - top;
    }

    private boolean overList(double x, double y) {
        return x >= listLeft && x < listRight + 5 + SCROLLBAR && y >= listTop && y < listBottom;
    }

    private boolean overBar(double x, double y) {
        return maxScroll() > 0 && overList(x, y) && x >= listRight + 3;
    }

    // ---- input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        keyRow = null;
        for (Button b : buttons()) {
            if (!b.contains(mouseX, mouseY)) continue;
            if (button == 0 && b.enabled()) {
                Row.clickSound();
                b.action().run();
            }
            return true;
        }
        boolean inSearch = mouseX >= left && mouseX < searchRight && mouseY >= top && mouseY < top + BAR;
        focusSearch(inSearch);
        if (inSearch) {
            if (button == 1) search.setValue("");
            else search.mouseClicked(Mth.clamp(mouseX, search.x, search.x + search.getWidth() - 1), search.y + 1, button);
            return true;
        }
        if (overSidebar(mouseX, mouseY)) {
            double y = mouseY - sideTop + (int) sideScroll;
            for (SideEntry entry : side) {
                if (button != 0 || entry.page() == null || y < entry.y() || y >= entry.y() + entry.height()) continue;
                Row.clickSound();
                if (entry.page().open() != null) entry.page().open().run();
                else show(entry.page());
                break;
            }
            return true;
        }
        if (overBar(mouseX, mouseY)) {
            draggingBar = button == 0;
            if (draggingBar) dragBar(mouseY);
            return true;
        }
        if (overList(mouseX, mouseY) && mouseX < listRight) {
            for (HeadingAddon.Part part : parts) if (part.mouseClicked(mouseX, mouseY, button)) return true;
        }
        if (overList(mouseX, mouseY)) {
            double y = mouseY - listTop + offset();
            for (Line line : lines) {
                Row row = line.row();
                if (!row.contains(mouseX, y)) continue;
                if (row.enabled() && row.press(mouseX, y, button)) pressed = row;
                return true;
            }
        }
        return false;
    }

    private void focusSearch(boolean focus) {
        setFocused(focus ? search : null);
        search.setFocus(focus);
    }

    /** Selects a page and scrolls to it. */
    private void show(ConfigModel.Page page) {
        selected = page;
        if (!query.isEmpty()) search.setValue("");
        Integer y = pageTops.get(page);
        if (y != null) scrollTo(y);
    }

    private void scrollTo(double y) {
        scrollTarget = Mth.clamp(y, 0, maxScroll());
        scrolledAt = Util.getMillis();
    }

    private void dragBar(double mouseY) {
        int size = thumbSize();
        double at = (mouseY - listTop - size / 2.0) / Math.max(1, listBottom - listTop - size);
        scrollTo(at * maxScroll());
        scroll = scrollTarget;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingBar) {
            dragBar(mouseY);
            return true;
        }
        if (pressed != null) {
            pressed.drag(mouseX, mouseY - listTop + offset(), button, dragX, dragY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingBar = false;
        if (pressed != null) {
            pressed.release(mouseX, mouseY - listTop + offset(), button);
            pressed = null;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (overSidebar(mouseX, mouseY)) sideScroll = Mth.clamp(sideScroll - amount * 2 * LINE, 0, maxSideScroll());
        else scrollTo(scrollTarget - amount * 2 * LINE);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_F && hasControlDown()) {
            keyRow = null;
            focusSearch(true);
            return true;
        }
        if (search.isFocused()) {
            if (key == GLFW.GLFW_KEY_TAB || key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_ENTER) {
                focusSearch(false);
                return move(1);
            }
            if (search.keyPressed(key, scanCode, modifiers)) return true;
        } else {
            if (key == GLFW.GLFW_KEY_P && hasShiftDown()) {
                minecraft.setScreen(new VideoSettingsScreen(previous, minecraft.options));
                return true;
            }
            if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_TAB && !hasShiftDown()) return move(1);
            if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_TAB) return move(-1);
            if (keyRow != null && keyRow.key(key, scanCode, modifiers)) return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && shouldCloseOnEsc()) {
            onClose();
            return true;
        }
        return false;
    }

    private boolean move(int direction) {
        if (lines.isEmpty()) return true;
        int at = -1;
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).row() == keyRow) at = i;
        if (at >= 0) {
            at = Math.floorMod(at + direction, lines.size());
        } else {
            // start at the first row in view
            for (int i = 0; i < lines.size() && at < 0; i++) if (lines.get(i).row().y >= scroll) at = i;
            at = Math.max(at, 0);
        }
        keyRow = lines.get(at).row();
        int view = listBottom - listTop;
        if (keyRow.y < scrollTarget + 2 * LINE) scrollTo(keyRow.y - 2 * LINE);
        else if (keyRow.y + Row.HEIGHT > scrollTarget + view - LINE) scrollTo(keyRow.y + Row.HEIGHT + LINE - view);
        return true;
    }

    @Override
    public void tick() {
        search.tick();
    }

    /** As in the old screens: not while changes wait to be applied or undone. */
    @Override
    public boolean shouldCloseOnEsc() {
        return !model.hasChanges();
    }

    @Override
    public void removed() {
        minecraft.keyboardHandler.setSendRepeatsToGui(false);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(previous);
    }

    // ---- actions

    void openShaders() {
        Screen shaders = ShaderScreen.create(this);
        if (shaders != null) minecraft.setScreen(shaders);
    }

    // ---- for other mods

    /** One option the screen shows, with the mod and page it is listed under. */
    public record Entry(String modId, String modName, int color, Component page, Option<?> option) {
    }

    /**
     * Every option on the screen, in the order the list shows them. {@code modId} is "sodium" for Sodium's (or
     * Embeddium's) own; {@code color} is the mod's light theme color. Values read through the options are the ones
     * shown, changes not applied yet included.
     */
    public List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (ConfigModel.Mod mod : model.mods) {
            for (ConfigModel.Page page : mod.pages()) {
                for (ConfigModel.Group group : page.groups()) {
                    for (Row row : group.rows()) {
                        Option<?> option = row.option();
                        if (option != null) entries.add(new Entry(publicId(mod), mod.details().name(), mod.details().theme().light(), page.name(), option));
                    }
                }
            }
        }
        return entries;
    }

    /** Whether any option was changed and not applied yet. */
    public boolean hasChanges() {
        return model.hasChanges();
    }

    /** Applies every changed option, as the Apply button does. */
    public void applyChanges() {
        apply();
    }

    private void undo() {
        for (Option<?> option : model.options) option.reset();
    }

    /** Writes every changed option, then does what the options' flags ask for, and saves each storage once. */
    private void apply() {
        // also called through applyChanges() on a screen that was never shown, which has no minecraft field yet
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        Set<OptionStorage<?>> storages = new LinkedHashSet<>();
        EnumSet<OptionFlag> flags = EnumSet.noneOf(OptionFlag.class);
        for (Option<?> option : model.options) {
            if (!option.hasChanged()) continue;
            option.applyChanges();
            flags.addAll(option.getFlags());
            storages.add(option.getStorage());
        }
        if (minecraft.level != null) {
            if (flags.contains(OptionFlag.REQUIRES_RENDERER_RELOAD)) minecraft.levelRenderer.allChanged();
            //? if >=1.17
            else if (flags.contains(OptionFlag.REQUIRES_RENDERER_UPDATE)) minecraft.levelRenderer.needsUpdate();
        }
        if (flags.contains(OptionFlag.REQUIRES_ASSET_RELOAD)) {
            //? if >=1.19 {
            minecraft.updateMaxMipLevel(minecraft.options.mipmapLevels().get());
            //?} else {
            /*minecraft.updateMaxMipLevel(minecraft.options.mipmapLevels);
            *///?}
            minecraft.delayTextureReload();
        }
        for (OptionStorage<?> storage : storages) storage.save();
    }

    private static boolean donationShown() {
        return !SodiumClientMod.options().notifications.hideDonationButton;
    }

    private void hideDonation() {
        SodiumGameOptions options = SodiumClientMod.options();
        options.notifications.hideDonationButton = true;
        try {
            options.writeChanges();
        } catch (IOException e) {
            SodiumOptionsAPI.LOG.error("Could not save Sodium's settings", e);
        }
        init(minecraft, width, height);
    }
}
