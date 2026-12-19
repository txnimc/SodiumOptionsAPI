package toni.sodiumoptionsapi.gui.config;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.platform.Platform;

/** {@code config/sodium_options_api.properties}: which settings screen Minecraft 1.20.1 shows. */
public final class ScreenSettings {
    private static final String KEY = "new_settings_screen";
    private static Boolean enabled;

    private ScreenSettings() {
    }

    /** Whether Sodium's / Embeddium's video settings open as {@link ConfigScreen}. */
    public static synchronized boolean newScreen() {
        if (enabled == null) enabled = load();
        return enabled;
    }

    /** For this session only (playtests). */
    public static synchronized void setNewScreen(boolean value) {
        enabled = value;
    }

    private static boolean load() {
        Path file = Platform.get().configDir().resolve(SodiumOptionsAPI.MOD_ID + ".properties");
        Properties properties = new Properties();
        try {
            if (Files.exists(file)) {
                try (Reader in = Files.newBufferedReader(file)) {
                    properties.load(in);
                }
            }
            if (properties.getProperty(KEY) == null) {
                properties.setProperty(KEY, "true");
                Files.createDirectories(file.getParent());
                try (Writer out = Files.newBufferedWriter(file)) {
                    properties.store(out, "new_settings_screen=false brings back the settings screen of Sodium, Reese's Sodium Options or Embeddium");
                }
            }
        } catch (Exception e) {
            SodiumOptionsAPI.LOG.warn("Could not read or write {}", file, e);
        }
        return !"false".equalsIgnoreCase(properties.getProperty(KEY, "true").trim());
    }
}
