package toni.sodiumoptionsapi.api.options;

import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

/**
 * A button that opens a screen of the mod's own. Official Sodium only (Minecraft 1.21.1 and up): Sodium 0.5 and
 * Embeddium have no such control, and leave the button out.
 */
public final class ExternalButtonOptionBuilder extends OptionBuilder<ExternalButtonOptionBuilder> {
    private Consumer<Screen> screenConsumer;

    ExternalButtonOptionBuilder(Identifier id) {
        super(id);
    }

    /** Called with the settings screen (the parent to return to) when the button is pressed. */
    public ExternalButtonOptionBuilder setScreenConsumer(Consumer<Screen> consumer) {
        this.screenConsumer = consumer;
        return this;
    }

    public Consumer<Screen> screenConsumer() {
        if (screenConsumer == null) throw new IllegalStateException("Button " + id() + " has no screen consumer");
        return screenConsumer;
    }
}
