package toni.sodiumoptionsapi.api.options;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** An option with a value: it needs a binding (how to read and write the value) and a default value. */
public abstract class StatefulOptionBuilder<V, SELF extends StatefulOptionBuilder<V, SELF>> extends OptionBuilder<SELF> {
    private Function<V, Component> tooltipProvider;
    private OptionImpact impact;
    private final Set<OptionFlag> flags = EnumSet.noneOf(OptionFlag.class);
    private V defaultValue;
    private Consumer<V> save;
    private Supplier<V> load;
    private Runnable storageHandler;

    StatefulOptionBuilder(Identifier id) {
        super(id);
    }

    /** A tooltip that depends on the value shown. */
    public SELF setTooltip(Function<V, Component> tooltip) {
        this.tooltipProvider = tooltip;
        return self();
    }

    public SELF setImpact(OptionImpact impact) {
        this.impact = impact;
        return self();
    }

    public SELF setFlags(OptionFlag... flags) {
        this.flags.clear();
        if (flags != null) this.flags.addAll(java.util.List.of(flags));
        return self();
    }

    public SELF setDefaultValue(V value) {
        this.defaultValue = value;
        return self();
    }

    /** {@code save} takes a changed value when the user applies; {@code load} returns the current one. */
    public SELF setBinding(Consumer<V> save, Supplier<V> load) {
        this.save = save;
        this.load = load;
        return self();
    }

    /** Runs once after the changed options were saved through their bindings: write the config file here. */
    public SELF setStorageHandler(Runnable afterSave) {
        this.storageHandler = afterSave;
        return self();
    }

    /** May be null. */
    public Function<V, Component> tooltipProvider() {
        return tooltipProvider;
    }

    /** May be null. */
    public OptionImpact impact() {
        return impact;
    }

    public Set<OptionFlag> flags() {
        return EnumSet.copyOf(flags.isEmpty() ? EnumSet.noneOf(OptionFlag.class) : flags);
    }

    /** The default value; without one, the value the binding has when the settings are built. */
    public V defaultValue() {
        return defaultValue != null ? defaultValue : load().get();
    }

    public Consumer<V> save() {
        if (save == null) throw new IllegalStateException("Option " + id() + " has no binding");
        return save;
    }

    public Supplier<V> load() {
        if (load == null) throw new IllegalStateException("Option " + id() + " has no binding");
        return load;
    }

    /** Never null: does nothing when no handler was set. */
    public Runnable storageHandler() {
        return storageHandler != null ? storageHandler : () -> { };
    }
}
