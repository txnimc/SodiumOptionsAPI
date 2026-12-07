package toni.sodiumoptionsapi.api.options;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A block of options on a page, optionally with a heading. */
public final class OptionGroupBuilder {
    private final Identifier id;
    private Component name;
    private final List<OptionBuilder<?>> options = new ArrayList<>();

    OptionGroupBuilder(Identifier id) {
        if (id == null) throw new NullPointerException("id");
        this.id = id;
    }

    /** A heading above the group. Official Sodium only: Sodium 0.5 and Embeddium show groups without one. */
    public OptionGroupBuilder setName(Component name) {
        this.name = name;
        return this;
    }

    public OptionGroupBuilder addOption(OptionBuilder<?> option) {
        if (option == null) throw new NullPointerException("option");
        options.add(option);
        return this;
    }

    public Identifier id() {
        return id;
    }

    /** May be null. */
    public Component name() {
        return name;
    }

    public List<OptionBuilder<?>> options() {
        return Collections.unmodifiableList(options);
    }
}
