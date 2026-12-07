package toni.sodiumoptionsapi.api.options;

import net.minecraft.resources.Identifier;

/** A tick box. */
public final class BooleanOptionBuilder extends StatefulOptionBuilder<Boolean, BooleanOptionBuilder> {
    BooleanOptionBuilder(Identifier id) {
        super(id);
    }
}
