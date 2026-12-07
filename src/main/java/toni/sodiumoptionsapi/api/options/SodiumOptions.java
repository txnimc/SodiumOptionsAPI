package toni.sodiumoptionsapi.api.options;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The one interface for adding a mod's settings to the Sodium video settings screen, whatever is installed:
 * official Sodium with its config API (Minecraft 1.21.1 and up), Sodium 0.5 or Embeddium (1.20.1).
 *
 * <pre>{@code
 * SodiumOptions.register("mymod", options -> options
 *     .setName("My Mod")
 *     .addPage(options.createOptionPage(id("general"))
 *         .setName(Component.literal("My Mod"))
 *         .addOptionGroup(options.createOptionGroup(id("rendering"))
 *             .addOption(options.createBooleanOption(id("fancy"))
 *                 .setName(Component.literal("Fancy"))
 *                 .setTooltip(Component.literal("Draws the fancy thing."))
 *                 .setDefaultValue(true)
 *                 .setBinding(MyConfig::setFancy, MyConfig::fancy)
 *                 .setStorageHandler(MyConfig::save)))));
 * }</pre>
 *
 * Call {@link #register} from the client initializer (it is harmless without Sodium: nothing is ever built). The
 * callback runs later, when the settings are built, and may run more than once: build everything inside it. The
 * builder methods carry the names of Sodium's own config API, so the two read the same.
 */
public final class SodiumOptions {
    private static final Map<String, List<Consumer<ModOptionsBuilder>>> REGISTERED = new LinkedHashMap<>();
    private static boolean collected;

    private SodiumOptions() {
    }

    /** Registers the settings of the mod {@code modId}. More than one call for a mod adds pages to the same entry. */
    public static synchronized void register(String modId, Consumer<ModOptionsBuilder> options) {
        if (modId == null || modId.isBlank()) throw new IllegalArgumentException("modId is empty");
        if (options == null) throw new NullPointerException("options");
        REGISTERED.computeIfAbsent(modId, id -> new ArrayList<>()).add(options);
        if (collected) {
            org.apache.logging.log4j.LogManager.getLogger("Sodium Options API").warn(
                "Settings of '{}' were registered after Sodium built its config: register from the client initializer", modId);
        }
    }

    /**
     * Runs every registered callback and returns one filled builder per mod, in registration order. For the code
     * that hands the settings to Sodium or Embeddium; mods have no reason to call it.
     */
    public static synchronized List<ModOptionsBuilder> collect() {
        collected = true;
        List<ModOptionsBuilder> all = new ArrayList<>();
        for (Map.Entry<String, List<Consumer<ModOptionsBuilder>>> entry : REGISTERED.entrySet()) {
            ModOptionsBuilder builder = new ModOptionsBuilder(entry.getKey());
            for (Consumer<ModOptionsBuilder> options : entry.getValue()) {
                try {
                    options.accept(builder);
                } catch (Throwable t) {
                    org.apache.logging.log4j.LogManager.getLogger("Sodium Options API").error(
                        "The settings of '{}' could not be built", entry.getKey(), t);
                }
            }
            all.add(builder);
        }
        return Collections.unmodifiableList(all);
    }
}
