package toni.sodiumoptionsapi.api.options;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A choice between the values of an enum. */
public final class EnumOptionBuilder<E extends Enum<E>> extends StatefulOptionBuilder<E, EnumOptionBuilder<E>> {
    private final Class<E> type;
    private Set<E> allowedValues;
    private Function<E, Component> elementNameProvider;

    EnumOptionBuilder(Identifier id, Class<E> type) {
        super(id);
        if (type == null) throw new NullPointerException("type");
        this.type = type;
    }

    /** Only these values can be picked. Without it: all of them. */
    public EnumOptionBuilder<E> setAllowedValues(Set<E> values) {
        this.allowedValues = values == null || values.isEmpty() ? null : EnumSet.copyOf(values);
        return this;
    }

    /** The text of each value. Without one: the value's {@code name()}. */
    public EnumOptionBuilder<E> setElementNameProvider(Function<E, Component> names) {
        this.elementNameProvider = names;
        return this;
    }

    public Class<E> type() {
        return type;
    }

    /** Never null or empty. */
    public Set<E> allowedValues() {
        return allowedValues != null ? EnumSet.copyOf(allowedValues) : EnumSet.allOf(type);
    }

    /** Never null. */
    public Function<E, Component> elementNameProvider() {
        return elementNameProvider != null ? elementNameProvider : value -> Component.literal(value.name());
    }
}
