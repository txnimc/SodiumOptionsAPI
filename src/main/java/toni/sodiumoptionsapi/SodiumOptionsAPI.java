package toni.sodiumoptionsapi;

import toni.sodiumoptionsapi.platform.Platform;
import toni.sodiumoptionsapi.playtest.PlaytestBoot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entry point. Every loader's entry class (platform/<loader>) calls {@link #init} first, on the client and on
 * a dedicated server. Keep loader-specific code out of here: ask {@link Platform#get()} for what differs.
 */
public final class SodiumOptionsAPI {
    public static final String MOD_ID = "sodium_options_api";
    public static final String NAME = "Sodium Options API";
    public static final Logger LOG = LoggerFactory.getLogger(NAME);

    // the names the 1.x versions had
    public static final String ID = MOD_ID;
    public static final String MODNAME = NAME;
    public static final Logger LOGGER = LOG;

    private SodiumOptionsAPI() {
    }

    public static void init(Platform platform) {
        Platform.set(platform);
        PlaytestBoot.init();
        LOG.info("{} loaded on {}", NAME, platform.loader());
    }
}
