package toni.sodiumoptionsapi.playtest;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import net.minecraft.client.Minecraft;
import toni.sodiumoptionsapi.api.OptionGUIConstruction;
import toni.sodiumoptionsapi.impl.legacy.LegacyOptionsBridge;
import toni.sodiumoptionsapi.util.IOptionGroupIdAccessor;

/**
 * Minecraft 1.20.1 only (left out of newer targets, see mod.gradle.kts). Playtest checks for Sodium 0.5 / Embeddium
 * (dev/playtest/client/options_legacy.txt): the same names as SodiumChecks, going through the old option objects the
 * way the old screen does. Every check builds the pages again, like opening the screen.
 */
public final class LegacyChecks {
    private LegacyChecks() {
    }

    private static OptionPage build() {
        OptionGUIConstruction.EVENT.invoker().onGroupConstruction(new ArrayList<>());
        for (OptionPage page : LegacyOptionsBridge.lastPages) {
            if (((IOptionGroupIdAccessor) page).sodiumOptionsAPI$getId().getModId().equals(SelfTest.TEST_MOD)) return page;
        }
        return null;
    }

    private static Option<?> option(String path) {
        build();
        return LegacyOptionsBridge.lastOptions.get(SelfTest.id(path));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register() {
        // java options_page  -> the test page is built, with these options (the button is left out on 1.20.1)
        ol1v3.comparator.api.Checks.register("options_page", () -> {
            OptionPage page = build();
            if (page == null) return ol1v3.comparator.api.Checks.result(false, "no page of " + SelfTest.TEST_MOD + " (bridge added " + LegacyOptionsBridge.addedPages + " pages)");
            List<String> names = new ArrayList<>();
            for (OptionGroup g : page.getGroups()) for (Option<?> o : g.getOptions()) names.add(o.getName().getString());
            return ol1v3.comparator.api.Checks.result(names.size() == 4, "page '" + page.getName().getString() + "', " + page.getGroups().size() + " groups: " + names);
        });

        // java options_open  -> the settings screen on the test page (for a screenshot)
        ol1v3.comparator.api.Checks.register("options_open", () -> {
            OptionPage page = build();
            if (page == null) return ol1v3.comparator.api.Checks.result(false, "no page");
            String selected = "tab not selected";
            for (String screen : new String[] {"me.flashyreese.mods.reeses_sodium_options.client.gui.SodiumVideoOptionsScreen",
                "org.embeddedt.embeddium.gui.EmbeddiumVideoOptionsScreen"}) {
                try {
                    Field f = Class.forName(screen).getDeclaredField("tabFrameSelectedTab");
                    f.setAccessible(true);
                    ((AtomicReference) f.get(null)).set(page.getName());
                    selected = "tab selected";
                } catch (ReflectiveOperationException | LinkageError ignored) {
                }
            }
            //? fabric {
            Minecraft.getInstance().setScreen(SodiumOptionsGUI.createScreen(null));
            //?}
            //? forge {
            /*Minecraft.getInstance().setScreen(new SodiumOptionsGUI(null));
            *///?}
            return ol1v3.comparator.api.Checks.result(true, "opened, " + selected);
        });

        // java options_reset  -> the test page's values as they were at the start
        ol1v3.comparator.api.Checks.register("options_reset", () -> {
            SelfTest.fancy = true;
            SelfTest.quality = SelfTest.Quality.FANCY;
            SelfTest.distance = 8;
            SelfTest.extras = false;
            SelfTest.buttonPresses = 0;
            return ol1v3.comparator.api.Checks.result(true, SelfTest.state());
        });

        // java new_screen false  -> the old settings screens, for this session
        ol1v3.comparator.api.Checks.registerWithArgument("new_screen", arg -> {
            toni.sodiumoptionsapi.gui.config.ScreenSettings.setNewScreen(Boolean.parseBoolean(arg.trim()));
            return ol1v3.comparator.api.Checks.result(true, arg);
        });

        // java options_set quality FAST  -> change an option the way the screen does, then Apply
        ol1v3.comparator.api.Checks.registerWithArgument("options_set", arg -> {
            String[] w = arg.trim().split("\\s+", 2);
            if (w.length != 2) return ol1v3.comparator.api.Checks.result(false, "usage: java options_set <option> <value>");
            Option o = option(w[0]);
            if (o == null) return ol1v3.comparator.api.Checks.result(false, "no option " + w[0]);
            if (!o.isAvailable()) return ol1v3.comparator.api.Checks.result(false, w[0] + " is disabled (greyed out)");
            Object now = o.getValue();
            if (now instanceof Enum<?> e) o.setValue(Enum.valueOf(e.getDeclaringClass(), w[1].toUpperCase(Locale.ROOT)));
            else if (now instanceof Boolean) o.setValue(Boolean.parseBoolean(w[1]));
            else if (now instanceof Integer) o.setValue(Integer.parseInt(w[1]));
            else return ol1v3.comparator.api.Checks.result(false, w[0] + " holds a " + now);
            if (!o.hasChanged()) return ol1v3.comparator.api.Checks.result(false, w[0] + " did not change");
            o.applyChanges();
            o.getStorage().save();
            return ol1v3.comparator.api.Checks.result(true, SelfTest.state());
        });

        // java options_enabled quality false  -> whether an option is greyed out
        ol1v3.comparator.api.Checks.registerWithArgument("options_enabled", arg -> {
            String[] w = arg.trim().split("\\s+");
            Option<?> o = option(w[0]);
            if (o == null) return ol1v3.comparator.api.Checks.result(false, "no option " + w[0]);
            boolean want = w.length < 2 || Boolean.parseBoolean(w[1]);
            return ol1v3.comparator.api.Checks.result(o.isAvailable() == want, w[0] + (o.isAvailable() ? " is enabled" : " is disabled"));
        });

        // java options_allowed quality FAST FANCY  -> exactly these values can be picked
        ol1v3.comparator.api.Checks.registerWithArgument("options_allowed", arg -> {
            String[] w = arg.trim().split("\\s+");
            Option<?> o = option(w[0]);
            if (o == null || !(o.getControl() instanceof CyclingControl<?> control)) return ol1v3.comparator.api.Checks.result(false, w[0] + " is not a choice");
            try {
                Field f = CyclingControl.class.getDeclaredField("allowedValues");
                f.setAccessible(true);
                List<String> allowed = new ArrayList<>();
                for (Object v : (Object[]) f.get(control)) allowed.add(((Enum<?>) v).name());
                String want = String.join(" ", Arrays.copyOfRange(w, 1, w.length));
                return ol1v3.comparator.api.Checks.result(String.join(" ", allowed).equals(want), "allowed: " + allowed);
            } catch (ReflectiveOperationException e) {
                return ol1v3.comparator.api.Checks.result(false, e.toString());
            }
        });
    }
}
