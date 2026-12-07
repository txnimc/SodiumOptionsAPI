package toni.sodiumoptionsapi;

import toni.sodiumoptionsapi.platform.Platform;
import toni.sodiumoptionsapi.playtest.PlaytestChecks;
import toni.sodiumoptionsapi.selftest.SelfTest;

/** Client-only setup, called by each loader's client entry after {@link SodiumOptionsAPI#init}. Never runs on a dedicated server. */
public final class SodiumOptionsAPIClient {
    private SodiumOptionsAPIClient() {
    }

    public static void init() {
        // Checks a playtest script can run with `java <name>` (dev/playtest/README.md). Registering is free; they only
        // run during a playtest.
        PlaytestChecks.register("mod_loaded", () -> PlaytestChecks.result(Platform.get() != null,
            "platform " + (Platform.get() == null ? "missing" : Platform.get().loader())));

        if (SelfTest.ENABLED) {
            // a test page registered like an addon would (selftest/SelfTest), and the checks that drive it
            SelfTest.register();
            // java state_is distance=12  -> the test page's values, as its bindings wrote them
            PlaytestChecks.registerWithArgument("state_is", arg -> PlaytestChecks.result(
                (" " + SelfTest.state() + " ").contains(" " + arg.trim() + " "), SelfTest.state()));
            //? if >=1.21 {
            String checks = "toni.sodiumoptionsapi.selftest.SodiumChecks";
            //?} else {
            /*String checks = "toni.sodiumoptionsapi.selftest.LegacyChecks";
            *///?}
            try {
                Class.forName(checks).getMethod("register").invoke(null);
            } catch (ReflectiveOperationException | LinkageError e) {
                SodiumOptionsAPI.LOG.warn("[playtest] no settings screen checks ({}): {}", checks, e.toString());
            }
        }
        //? if <1.21 {
        /*// 1.20.1: everything registered with SodiumOptions becomes Sodium 0.5 / Embeddium pages
        toni.sodiumoptionsapi.impl.legacy.LegacyOptionsBridge.init();
        *///?}
        SodiumOptionsAPI.LOG.info("{} client ready", SodiumOptionsAPI.NAME);
    }
}
