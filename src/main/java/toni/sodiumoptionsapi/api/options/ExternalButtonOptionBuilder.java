package toni.sodiumoptionsapi.api.options;

import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

/**
 * A button that opens a screen of the mod's own. On Minecraft 1.20.1 it is left out when the player has turned the new
 * settings screen off.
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
