package toni.sodiumoptionsapi.api.options;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.resources.Identifier;

/**
 * The settings of one mod: its pages, and the factory for pages, groups and options. Every page, group and option
 * has an id, {@code <mod id>:<name>}; option ids are what {@link OptionState} reads by.
 */
public final class ModOptionsBuilder {
    private final String modId;
    private String name;
    private String version;
    private Identifier icon;
    private boolean iconTinted = true;
    private Integer colorTheme;
    private final List<OptionPageBuilder> pages = new ArrayList<>();

    ModOptionsBuilder(String modId) {
        this.modId = modId;
    }

    /** The mod's name in the settings screen's mod list (official Sodium). Without one: the mod's own name. */
    public ModOptionsBuilder setName(String name) {
        this.name = name;
        return this;
    }

    public ModOptionsBuilder setVersion(String version) {
        this.version = version;
        return this;
    }

    /** A texture for the mod list (official Sodium), drawn in the theme's color. */
    public ModOptionsBuilder setIcon(Identifier texture) {
        this.icon = texture;
        this.iconTinted = true;
        return this;
    }

    /** A texture for the mod list (official Sodium), drawn in its own colors. */
    public ModOptionsBuilder setNonTintedIcon(Identifier texture) {
        this.icon = texture;
        this.iconTinted = false;
        return this;
    }

    /**
     * The color (0xRRGGBB) of this mod's entry and of its pages' highlights in the settings screen (official Sodium).
     * Without one: Sodium's own.
     */
    public ModOptionsBuilder setColorTheme(int rgb) {
        this.colorTheme = rgb & 0xFFFFFF;
        return this;
    }

    public ModOptionsBuilder addPage(OptionPageBuilder page) {
        if (page == null) throw new NullPointerException("page");
        pages.add(page);
        return this;
    }

    public OptionPageBuilder createOptionPage(Identifier id) {
        return new OptionPageBuilder(id);
    }

    public OptionGroupBuilder createOptionGroup(Identifier id) {
        return new OptionGroupBuilder(id);
    }

    public BooleanOptionBuilder createBooleanOption(Identifier id) {
        return new BooleanOptionBuilder(id);
    }

    public IntegerOptionBuilder createIntegerOption(Identifier id) {
        return new IntegerOptionBuilder(id);
    }

    public <E extends Enum<E>> EnumOptionBuilder<E> createEnumOption(Identifier id, Class<E> type) {
        return new EnumOptionBuilder<>(id, type);
    }

    public ExternalButtonOptionBuilder createExternalButtonOption(Identifier id) {
        return new ExternalButtonOptionBuilder(id);
    }

    public String modId() {
        return modId;
    }

    /** May be null. */
    public String name() {
        return name;
    }

    /** May be null. */
    public String version() {
        return version;
    }

    /** May be null. */
    public Identifier icon() {
        return icon;
    }

    public boolean iconTinted() {
        return iconTinted;
    }

    /** May be null. */
    public Integer colorTheme() {
        return colorTheme;
    }

    public List<OptionPageBuilder> pages() {
        return Collections.unmodifiableList(pages);
    }
}
