package toni.sodiumoptionsapi.playtest;

import toni.sodiumoptionsapi.*;
import toni.sodiumoptionsapi.platform.Platform;
import ol1v3.comparator.api.CheckSet;

/** Sodium Options API's playtest checks (`java <name>` in dev/playtest scripts). Only part of dev runs, never of the release jar. */
public final class Checks implements CheckSet {
    @Override
    public void register() {
            // java state_is distance=12  -> the test page's values, as its bindings wrote them
            ol1v3.comparator.api.Checks.registerWithArgument("state_is", arg -> ol1v3.comparator.api.Checks.result(
                (" " + SelfTest.state() + " ").contains(" " + arg.trim() + " "), SelfTest.state()));
        // the checks that drive the test page (SelfTest) through the settings screen
        //? if >=1.21 {
        SodiumChecks.register();
        //?} else {
        /*LegacyChecks.register();
        *///?}
        //? if <1.21.9 {
        /*MouseChecks.register();
        *///?}
    }
}
