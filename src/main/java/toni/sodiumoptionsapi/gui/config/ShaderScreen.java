package toni.sodiumoptionsapi.gui.config;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.platform.Platform;
import toni.sodiumoptionsapi.util.Texts;

/** Iris and Oculus: their shader pack screen, through the API class both ship (by name, as neither is required). */
final class ShaderScreen {
    static final String TITLE_KEY = "options.iris.shaderPackSelection";

    private ShaderScreen() {
    }

    /** "oculus", "iris" or null. */
    static String modId() {
        for (String id : new String[] {"oculus", "iris"}) if (Platform.get().isModLoaded(id)) return id;
        return null;
    }

    /** The page Iris adds to Sodium's own screen: it has no options, and only opens the shader pack screen. */
    static boolean isShaderPage(Component name) {
        String key = Texts.key(name);
        // plain text in Sodium 0.2: already translated
        return key != null ? key.equals(TITLE_KEY) : name.getString().equals(Component.translatable(TITLE_KEY).getString());
    }

    static Screen create(Screen parent) {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            return (Screen) api.getMethod("openMainIrisScreenObj", Object.class).invoke(instance, parent);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            SodiumOptionsAPI.LOG.error("Could not open the shader pack screen", e);
            return null;
        }
    }
}
