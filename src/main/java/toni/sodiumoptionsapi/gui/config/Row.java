package toni.sodiumoptionsapi.gui.config;

import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.control.Control;
import me.jellysquid.mods.sodium.client.gui.options.control.ControlElement;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.util.Dim2i;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import toni.sodiumoptionsapi.legacy.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.api.options.EnumOptionBuilder;
import toni.sodiumoptionsapi.api.options.ExternalButtonOptionBuilder;
import toni.sodiumoptionsapi.api.options.IntegerOptionBuilder;
import toni.sodiumoptionsapi.api.options.OptionBuilder;
import toni.sodiumoptionsapi.api.options.OptionState;
import toni.sodiumoptionsapi.api.options.StatefulOptionBuilder;
import toni.sodiumoptionsapi.impl.legacy.OldOptions;
import toni.sodiumoptionsapi.mixin.sodium.CyclingControlAccessor;
import toni.sodiumoptionsapi.mixin.sodium.SliderControlAccessor;

/**
 * One line of the list with something to set or press. Positions are in list coordinates (the top of the unscrolled
 * list is 0); the screen moves the whole list, and passes mouse positions in the same coordinates.
 */
abstract class Row {
    static final int HEIGHT = 18;
    static final int PADDING = 6;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BACKGROUND = 0x40000000;
    private static final int BACKGROUND_ACTIVE = 0xE0000000;

    /** The addon's description of it, or null for an option that came from anywhere else. */
    final OptionBuilder<?> source;
    private final OptionState live;
    int x;
    int y;
    int width;

    private Row(OptionBuilder<?> source, OptionState live) {
        this.source = source;
        this.live = live;
    }

    static Row of(Option<?> option, OptionBuilder<?> source, OptionState live) {
        Control<?> control = option.getControl();
        // exactly these classes: a subclass may draw something else
        if (control != null && control.getClass() == TickBoxControl.class) return new TickBox(option, source, live);
        if (control != null && control.getClass() == SliderControl.class) return new Slider(option, source, live);
        if (control != null && control.getClass() == CyclingControl.class) return new Choice(option, source, live);
        return new Foreign(option, source, live);
    }

    abstract Component name();

    /** The option this row sets, or null for a button. */
    Option<?> option() {
        return null;
    }

    /** May be null. */
    abstract Component tooltip();

    /** The "Performance Impact" line, or null. */
    Component impact() {
        return null;
    }

    boolean enabled() {
        if (source.enabledProvider() == null) return source.enabled();
        try {
            return source.enabledProvider().apply(live);
        } catch (RuntimeException e) {
            SodiumOptionsAPI.LOG.debug("The enabled provider of {} failed", source.id(), e);
            return source.enabled();
        }
    }

    boolean changed() {
        return false;
    }

    void place(int x, int y, int width) {
        this.x = x;
        this.y = y;
        this.width = width;
    }

    final boolean contains(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + HEIGHT;
    }

    final int right() {
        return x + width - PADDING;
    }

    /** {@code active}: under the mouse or selected with the keyboard. */
    void draw(GuiGraphics g, Theme theme, int mouseX, int mouseY, float delta, boolean active) {
        Font font = Minecraft.getInstance().font;
        g.fill(x, y, x + width, y + HEIGHT, active ? BACKGROUND_ACTIVE : BACKGROUND);
        boolean enabled = enabled();
        int free = width - 2 * PADDING;
        if (enabled) free -= drawControl(g, font, theme, active) + 6;
        MutableComponent name = name().copy();
        if (!enabled) name.withStyle(ChatFormatting.GRAY, ChatFormatting.STRIKETHROUGH);
        else if (changed()) name = name.append(" *").withStyle(ChatFormatting.ITALIC);
        drawFitting(g, font, name, x + PADDING, y + 5, free, WHITE);
    }

    static void drawFitting(GuiGraphics g, Font font, Component text, int x, int y, int width, int color) {
        if (font.width(text) <= width) {
            g.drawString(font, text, x, y, color);
            return;
        }
        FormattedText cut = font.substrByWidth(text, Math.max(0, width - font.width("...")));
        g.drawString(font, Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("..."))), x, y, color);
    }

    /** Draws the value at the right end and returns the width it took. */
    abstract int drawControl(GuiGraphics g, Font font, Theme theme, boolean active);

    /** True when the press was used. */
    abstract boolean press(double mouseX, double mouseY, int button);

    void drag(double mouseX, double mouseY, int button, double dragX, double dragY) {
    }

    void release(double mouseX, double mouseY, int button) {
    }

    /** One step for the arrow keys (-1, 1), or enter and space (0). */
    abstract boolean step(int direction);

    boolean key(int key, int scanCode, int modifiers) {
        return switch (key) {
            case GLFW.GLFW_KEY_LEFT -> enabled() && step(-1);
            case GLFW.GLFW_KEY_RIGHT -> enabled() && step(1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> enabled() && step(0);
            default -> false;
        };
    }

    static void clickSound() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
    }

    /** A row with an option object of Sodium / Embeddium behind it. */
    private abstract static class OptionRow<T> extends Row {
        final Option<T> option;

        @SuppressWarnings("unchecked")
        @Override
        Option<?> option() {
            return option;
        }

        OptionRow(Option<?> option, OptionBuilder<?> source, OptionState live) {
            super(source, live);
            this.option = (Option<T>) option;
        }

        @Override
        Component name() {
            return OldOptions.name(option);
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        Component tooltip() {
            if (source instanceof StatefulOptionBuilder stateful && stateful.tooltipProvider() != null)
                return (Component) stateful.tooltipProvider().apply(option.getValue());
            return option.getTooltip();
        }

        @Override
        Component impact() {
            if (option.getImpact() == null) return null;
            Component impact = OldOptions.name(option.getImpact());
            String key = "sodium.options.performance_impact_string"; // not in Sodium 0.2
            MutableComponent text = Language.getInstance().has(key) ? Component.translatable(key, impact) : Component.literal("Performance Impact: ").append(impact);
            return text.withStyle(ChatFormatting.GRAY);
        }

        @Override
        boolean enabled() {
            return source != null ? super.enabled() : option.isAvailable();
        }

        @Override
        boolean changed() {
            return option.hasChanged();
        }
    }

    private static final class TickBox extends OptionRow<Boolean> {
        private static final int SIZE = 10;

        TickBox(Option<?> option, OptionBuilder<?> source, OptionState live) {
            super(option, source, live);
        }

        @Override
        int drawControl(GuiGraphics g, Font font, Theme theme, boolean active) {
            int left = right() - SIZE;
            int top = y + (HEIGHT - SIZE) / 2;
            boolean on = option.getValue();
            g.renderOutline(left, top, SIZE, SIZE, on ? theme.base() : WHITE);
            if (on) g.fill(left + 2, top + 2, left + SIZE - 2, top + SIZE - 2, theme.base());
            return SIZE;
        }

        @Override
        boolean press(double mouseX, double mouseY, int button) {
            return button == 0 && step(0);
        }

        @Override
        boolean step(int direction) {
            option.setValue(!option.getValue());
            clickSound();
            return true;
        }
    }

    private static final class Choice extends OptionRow<Enum<?>> {
        private final Enum<?>[] values;
        private final Component[] names;

        Choice(Option<?> option, OptionBuilder<?> source, OptionState live) {
            super(option, source, live);
            CyclingControlAccessor control = (CyclingControlAccessor) option.getControl();
            values = control.sodiumOptionsAPI$allowedValues();
            //? if >=1.17 || forge {
            names = control.sodiumOptionsAPI$names();
            //?} else {
            /*String[] plain = control.sodiumOptionsAPI$names();
            names = new Component[plain.length];
            for (int i = 0; i < plain.length; i++) names[i] = Component.literal(plain[i]);
            *///?}
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private Component text() {
            Enum<?> value = option.getValue();
            if (source instanceof EnumOptionBuilder choice) return (Component) choice.elementNameProvider().apply(value);
            return names[value.ordinal()];
        }

        @Override
        int drawControl(GuiGraphics g, Font font, Theme theme, boolean active) {
            Component text = text();
            int w = font.width(text);
            g.drawString(font, text, right() - w, y + 5, WHITE);
            return w;
        }

        @Override
        boolean press(double mouseX, double mouseY, int button) {
            if (button != 0 && button != 1) return false;
            return step(button == 1 || Screen.hasShiftDown() ? -1 : 1);
        }

        @Override
        boolean step(int direction) {
            int at = 0;
            for (int i = 0; i < values.length; i++) if (values[i] == option.getValue()) at = i;
            option.setValue(values[Math.floorMod(at + (direction < 0 ? -1 : 1), values.length)]);
            clickSound();
            return true;
        }
    }

    private static final class Slider extends OptionRow<Integer> {
        private static final int TRACK = 90;
        private final int min;
        private final int max;
        private final int interval;
        private boolean dragging;

        Slider(Option<?> option, OptionBuilder<?> source, OptionState live) {
            super(option, source, live);
            SliderControlAccessor control = (SliderControlAccessor) option.getControl();
            min = control.sodiumOptionsAPI$min();
            max = control.sodiumOptionsAPI$max();
            interval = Math.max(1, control.sodiumOptionsAPI$interval());
        }

        private int track() {
            return Math.min(TRACK, width / 2 - PADDING);
        }

        @Override
        int drawControl(GuiGraphics g, Font font, Theme theme, boolean active) {
            Component text = source instanceof IntegerOptionBuilder integer ? integer.formatter().apply(option.getValue())
                : Component.literal(((SliderControlAccessor) option.getControl()).sodiumOptionsAPI$mode().format(option.getValue()));
            int w = font.width(text);
            if (!active) {
                g.drawString(font, text, right() - w, y + 5, WHITE);
                return w;
            }
            int left = right() - track();
            int middle = y + HEIGHT / 2;
            g.fill(left, middle - 1, right(), middle, theme.light());
            float at = max > min ? Mth.clamp((option.getValue() - min) / (float) (max - min), 0F, 1F) : 0F;
            int thumb = left + Math.round(at * (track() - 4));
            g.fill(thumb, middle - 5, thumb + 4, middle + 5, WHITE);
            g.drawString(font, text, left - 7 - w, y + 5, WHITE);
            return track() + 7 + w;
        }

        private void set(double mouseX) {
            double at = Mth.clamp((mouseX - (right() - track()) - 2) / (track() - 4), 0, 1);
            change(min + interval * (int) Math.round(at * (max - min) / interval));
        }

        private void change(int value) {
            value = Mth.clamp(value, min, max);
            if (value != option.getValue()) option.setValue(value);
        }

        @Override
        boolean press(double mouseX, double mouseY, int button) {
            if (button != 0 || mouseX < right() - track() - 3) return false;
            dragging = true;
            set(mouseX);
            return true;
        }

        @Override
        void drag(double mouseX, double mouseY, int button, double dragX, double dragY) {
            if (dragging) set(mouseX);
        }

        @Override
        void release(double mouseX, double mouseY, int button) {
            dragging = false;
        }

        @Override
        boolean step(int direction) {
            change(option.getValue() + direction * interval);
            return direction != 0;
        }
    }

    /** A control another mod made: it draws itself and takes the input, as in the old screens. */
    private static final class Foreign extends OptionRow<Object> {
        private ControlElement<?> element;

        Foreign(Option<?> option, OptionBuilder<?> source, OptionState live) {
            super(option, source, live);
        }

        @Override
        void place(int x, int y, int width) {
            super.place(x, y, width);
            element = option.getControl() != null ? option.getControl().createElement(new Dim2i(x, y, width, HEIGHT)) : null;
        }

        @Override
        void draw(GuiGraphics g, Theme theme, int mouseX, int mouseY, float delta, boolean active) {
            if (element == null) {
                super.draw(g, theme, mouseX, mouseY, delta, active);
                return;
            }
            element.render(g.pose(), mouseX, mouseY, delta);
        }

        @Override
        int drawControl(GuiGraphics g, Font font, Theme theme, boolean active) {
            return 0;
        }

        @Override
        boolean press(double mouseX, double mouseY, int button) {
            return element != null && element.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        void drag(double mouseX, double mouseY, int button, double dragX, double dragY) {
            if (element != null) element.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }

        @Override
        void release(double mouseX, double mouseY, int button) {
            if (element != null) element.mouseReleased(mouseX, mouseY, button);
        }

        @Override
        boolean step(int direction) {
            return false;
        }

        @Override
        boolean key(int key, int scanCode, int modifiers) {
            return element != null && element.keyPressed(key, scanCode, modifiers);
        }
    }

    /** A button that opens a screen of the addon's own. */
    static final class Button extends Row {
        private final ExternalButtonOptionBuilder button;

        Button(ExternalButtonOptionBuilder button, OptionState live) {
            super(button, live);
            this.button = button;
        }

        @Override
        Component name() {
            return button.name();
        }

        @Override
        Component tooltip() {
            return button.tooltip();
        }

        @Override
        int drawControl(GuiGraphics g, Font font, Theme theme, boolean active) {
            Component open = toni.sodiumoptionsapi.legacy.LegacyText.translatable("sodium_options_api.open", "Open").withStyle(ChatFormatting.UNDERLINE);
            int w = font.width(open);
            g.drawString(font, open, right() - 9 - w, y + 5, WHITE);
            g.drawString(font, ">", right() - 5, y + 5, theme.base());
            return w + 9;
        }

        @Override
        boolean press(double mouseX, double mouseY, int mouseButton) {
            return mouseButton == 0 && step(0);
        }

        @Override
        boolean step(int direction) {
            if (direction != 0) return false;
            clickSound();
            button.screenConsumer().accept(Minecraft.getInstance().screen);
            return true;
        }
    }
}
