package toni.sodiumoptionsapi.api.options;

import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** What every option has. Create options with the {@code create...Option} methods of {@link ModOptionsBuilder}. */
public abstract class OptionBuilder<SELF extends OptionBuilder<SELF>> {
    private final Identifier id;
    private Component name;
    private Component tooltip;
    private boolean enabled = true;
    private Function<OptionState, Boolean> enabledProvider;
    private Identifier[] enabledDependencies = new Identifier[0];

    OptionBuilder(Identifier id) {
        if (id == null) throw new NullPointerException("id");
        this.id = id;
    }

    @SuppressWarnings("unchecked")
    final SELF self() {
        return (SELF) this;
    }

    public SELF setName(Component name) {
        this.name = name;
        return self();
    }

    public SELF setTooltip(Component tooltip) {
        this.tooltip = tooltip;
        return self();
    }

    public SELF setEnabled(boolean enabled) {
        this.enabled = enabled;
        return self();
    }

    /**
     * Enabled only while the provider says so. {@code dependencies} are the ids of the options the provider reads:
     * the option is checked again when one of them changes (in the old settings screens of Minecraft 1.20.1: when the screen opens).
     */
    public SELF setEnabledProvider(Function<OptionState, Boolean> provider, Identifier... dependencies) {
        this.enabledProvider = provider;
        this.enabledDependencies = dependencies == null ? new Identifier[0] : dependencies.clone();
        return self();
    }

    public Identifier id() {
        return id;
    }

    /** The name, or the id as text when none was set. */
    public Component name() {
        return name != null ? name : Component.literal(id.toString());
    }

    /** May be null. */
    public Component tooltip() {
        return tooltip;
    }

    public boolean enabled() {
        return enabled;
    }

    /** May be null. */
    public Function<OptionState, Boolean> enabledProvider() {
        return enabledProvider;
    }

    public Identifier[] enabledDependencies() {
        return enabledDependencies.clone();
    }
}
