package toni.sodiumoptionsapi.gui.config;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import net.minecraft.client.gui.screens.Screen;
import toni.sodiumoptionsapi.SodiumOptionsAPI;

/**
 * Shows {@link ConfigScreen} in place of the settings screens of Sodium 0.5, Reese's Sodium Options and Embeddium.
 * Those are still constructed, as that is when every mod adds its pages; the new screen takes the finished pages.
 */
public final class ConfigScreens {
    private static final Set<String> REPLACED = Set.of(
        "me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI",
        "me.flashyreese.mods.reeses_sodium_options.client.gui.SodiumVideoOptionsScreen",
        "org.embeddedt.embeddium.gui.EmbeddiumVideoOptionsScreen");

    private static final List<HeadingAddon> ADDONS = new CopyOnWriteArrayList<>();

    private ConfigScreens() {
    }

    /** Adds something to mod headings of the settings screen, see {@link HeadingAddon}. */
    public static void addHeadingAddon(HeadingAddon addon) {
        ADDONS.add(addon);
    }

    static List<HeadingAddon> headingAddons() {
        return ADDONS;
    }

    /** The screen to open instead of {@code screen}: itself, unless it is one of the old settings screens. */
    @SuppressWarnings("unchecked")
    public static Screen replace(Screen screen) {
        if (screen == null || !REPLACED.contains(screen.getClass().getName()) || !ScreenSettings.newScreen()) return screen;
        try {
            return new ConfigScreen((Screen) read(screen, "prevScreen"), (List<OptionPage>) read(screen, "pages"));
        } catch (Throwable t) {
            SodiumOptionsAPI.LOG.error("The new settings screen could not be built, showing the old one", t);
            return screen;
        }
    }

    /** All three classes use the same names for their own fields, which no loader renames. */
    private static Object read(Screen screen, String field) throws ReflectiveOperationException {
        Field f = screen.getClass().getDeclaredField(field);
        f.setAccessible(true);
        return f.get(screen);
    }
}
