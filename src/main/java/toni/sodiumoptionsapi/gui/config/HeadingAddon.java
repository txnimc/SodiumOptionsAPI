package toni.sodiumoptionsapi.gui.config;

import java.util.function.IntSupplier;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;

/**
 * Lets another mod add to a mod's heading in the 1.20.1 settings screen and to the room right under it (Sodium Config
 * Presets puts its preset buttons there). Register with {@link ConfigScreens#addHeadingAddon}.
 */
public interface HeadingAddon {
    /**
     * What to show on the heading of this mod and under it, or null for nothing. {@code modId} is "sodium" for the
     * settings of Sodium (or Embeddium) itself. Asked each time the list is laid out: when the screen opens, when it
     * is shown again after another screen, and when a search is cleared (nothing is added while searching).
     */
    Part create(ConfigScreen screen, String modId, Layout layout);

    /**
     * Where the heading is, in screen coordinates: {@code y} is its top while the list is not scrolled, so it is at
     * {@code y - scroll.getAsInt()} now. Only what lies between {@code clipTop} and {@code clipBottom} is visible.
     */
    record Layout(int x, int y, int width, int headingHeight, IntSupplier scroll, int clipTop, int clipBottom) {
    }

    /**
     * Drawn after the list (with the list's clipping on), and offered clicks inside the list before its rows. The list
     * leaves {@link #height()} of room right under the heading.
     */
    interface Part extends Renderable, GuiEventListener {
        int height();
    }
}
