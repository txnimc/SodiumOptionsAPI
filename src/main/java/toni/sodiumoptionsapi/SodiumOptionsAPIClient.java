package toni.sodiumoptionsapi;

import toni.sodiumoptionsapi.platform.Platform;

/** Client-only setup, called by each loader's client entry after {@link SodiumOptionsAPI#init}. Never runs on a dedicated server. */
public final class SodiumOptionsAPIClient {
    private SodiumOptionsAPIClient() {
    }

    public static void init() {
        testPage();
        //? if <1.21 {
        /*// 1.20.1: everything registered with SodiumOptions becomes Sodium 0.5 / Embeddium pages
        toni.sodiumoptionsapi.impl.legacy.LegacyOptionsBridge.init();
        *///?}
        SodiumOptionsAPI.LOG.info("{} client ready", SodiumOptionsAPI.NAME);
    }

    /**
     * Playtest runs (dev/playtest) and dev runs started with -Ptestpage: registers the playtest source set's test page
     * the way an addon registers its own. That class is never part of the release jar.
     */
    private static void testPage() {
        if (System.getProperty("comparator.playtest.mod") == null && !Boolean.getBoolean("sodium_options_api.testpage")) return;
        try {
            Class.forName("toni.sodiumoptionsapi.playtest.SelfTest").getMethod("register").invoke(null);
        } catch (ClassNotFoundException ignored) {
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
