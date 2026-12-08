package toni.sodiumoptionsapi.playtest;

//? if >=1.21 {
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.config.structure.BooleanOption;
import net.caffeinemc.mods.sodium.client.config.structure.EnumOption;
import net.caffeinemc.mods.sodium.client.config.structure.IntegerOption;
import net.caffeinemc.mods.sodium.client.config.structure.ModOptions;
import net.caffeinemc.mods.sodium.client.config.structure.Option;
import net.caffeinemc.mods.sodium.client.config.structure.OptionGroup;
import net.caffeinemc.mods.sodium.client.config.structure.OptionPage;
import net.caffeinemc.mods.sodium.client.config.structure.Page;
import net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen;
import net.minecraft.client.Minecraft;
import toni.sodiumoptionsapi.impl.sodium.SodiumConfigBridge;

/**
 * Playtest checks for official Sodium (dev/playtest/client/options.txt): they go through Sodium's own option objects,
 * the way its screen does. Registered by name from SodiumOptionsAPIClient, only in a playtest with Sodium loaded. Uses
 * Sodium internals, which is fine for a test (a Sodium update that breaks them fails the playtest, not the game).
 */
public final class SodiumChecks {
    private SodiumChecks() {
    }

    public static void register() {
        // java options_page  -> Sodium has the test page, with these options
        ol1v3.comparator.api.Checks.register("options_page", () -> {
            OptionPage page = page();
            if (page == null) return ol1v3.comparator.api.Checks.result(false, "no page of " + SelfTest.TEST_MOD + " in Sodium's settings (bridge handed over " + SodiumConfigBridge.registeredMods + " mods)");
            List<String> names = new ArrayList<>();
            for (OptionGroup g : page.groups()) for (Option o : g.options()) names.add(o.getName().getString());
            return ol1v3.comparator.api.Checks.result(names.size() == 5, "page '" + page.name().getString() + "', " + page.groups().size() + " groups: " + names);
        });

        // java options_open  -> Sodium's settings screen on the test page (for a screenshot)
        ol1v3.comparator.api.Checks.register("options_open", () -> {
            OptionPage page = page();
            if (page == null) return ol1v3.comparator.api.Checks.result(false, "no page");
            ConfigManager.CONFIG.resetAllOptionsFromBindings();
            Minecraft.getInstance().gui.setScreen(VideoSettingsScreen.createScreen(null, page));
            return ol1v3.comparator.api.Checks.result(true, "opened");
        });

        // java options_set quality FAST  -> change an option the way the screen does, then Apply
        ol1v3.comparator.api.Checks.registerWithArgument("options_set", arg -> {
            String[] w = arg.trim().split("\\s+", 2);
            if (w.length != 2) return ol1v3.comparator.api.Checks.result(false, "usage: java options_set <option> <value>");
            Option o = ConfigManager.CONFIG.getOption(SelfTest.id(w[0]));
            if (o == null) return ol1v3.comparator.api.Checks.result(false, "no option " + w[0]);
            if (!o.isEnabled()) return ol1v3.comparator.api.Checks.result(false, w[0] + " is disabled (greyed out)");
            ConfigManager.CONFIG.resetAllOptionsFromBindings();
            if (o instanceof EnumOption<?> e) setEnum(e, w[1]);
            else if (o instanceof BooleanOption b) b.modifyValue(Boolean.parseBoolean(w[1]));
            else if (o instanceof IntegerOption i) i.modifyValue(Integer.parseInt(w[1]));
            else return ol1v3.comparator.api.Checks.result(false, w[0] + " is a " + o.getClass().getSimpleName());
            ConfigManager.CONFIG.applyAllOptions();
            return ol1v3.comparator.api.Checks.result(true, SelfTest.state());
        });

        // java options_enabled quality false  -> whether an option is greyed out
        ol1v3.comparator.api.Checks.registerWithArgument("options_enabled", arg -> {
            String[] w = arg.trim().split("\\s+");
            Option o = ConfigManager.CONFIG.getOption(SelfTest.id(w[0]));
            if (o == null) return ol1v3.comparator.api.Checks.result(false, "no option " + w[0]);
            boolean want = w.length < 2 || Boolean.parseBoolean(w[1]);
            return ol1v3.comparator.api.Checks.result(o.isEnabled() == want, w[0] + (o.isEnabled() ? " is enabled" : " is disabled"));
        });

        // java options_allowed quality FAST FANCY  -> exactly these values can be picked
        ol1v3.comparator.api.Checks.registerWithArgument("options_allowed", arg -> {
            String[] w = arg.trim().split("\\s+");
            @SuppressWarnings("unchecked") EnumOption<SelfTest.Quality> e = (EnumOption<SelfTest.Quality>) ConfigManager.CONFIG.getOption(SelfTest.id(w[0]));
            List<String> allowed = new ArrayList<>();
            for (SelfTest.Quality q : SelfTest.Quality.values()) if (e.isValueAllowed(q)) allowed.add(q.name());
            String want = String.join(" ", java.util.Arrays.copyOfRange(w, 1, w.length));
            return ol1v3.comparator.api.Checks.result(String.join(" ", allowed).equals(want), "allowed: " + allowed);
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setEnum(EnumOption e, String value) {
        e.modifyValue(Enum.valueOf(e.enumClass, value.toUpperCase(Locale.ROOT)));
    }

    private static OptionPage page() {
        for (ModOptions m : ConfigManager.CONFIG.getModOptions()) {
            if (!m.configId().equals(SelfTest.TEST_MOD)) continue;
            for (Page p : m.pages()) if (p instanceof OptionPage op) return op;
        }
        return null;
    }
}
//?}
