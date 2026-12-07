package toni.sodiumoptionsapi.api.options;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A page (a tab) of the settings screen. */
public final class OptionPageBuilder {
    private final Identifier id;
    private Component name;
    private final List<OptionGroupBuilder> groups = new ArrayList<>();

    OptionPageBuilder(Identifier id) {
        if (id == null) throw new NullPointerException("id");
        this.id = id;
    }

    public OptionPageBuilder setName(Component name) {
        this.name = name;
        return this;
    }

    public OptionPageBuilder addOptionGroup(OptionGroupBuilder group) {
        if (group == null) throw new NullPointerException("group");
        groups.add(group);
        return this;
    }

    public Identifier id() {
        return id;
    }

    /** The name, or the id as text when none was set. */
    public Component name() {
        return name != null ? name : Component.literal(id.toString());
    }

    public List<OptionGroupBuilder> groups() {
        return Collections.unmodifiableList(groups);
    }
}
