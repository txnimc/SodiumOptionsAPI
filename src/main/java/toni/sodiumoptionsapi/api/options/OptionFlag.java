package toni.sodiumoptionsapi.api.options;

/** What has to happen after an option changed. The same names as Sodium's own flags. */
public enum OptionFlag {
    REQUIRES_RENDERER_RELOAD,
    REQUIRES_RENDERER_UPDATE,
    REQUIRES_ASSET_RELOAD,
    /** Sodium 0.8 and newer only: ignored on Sodium 0.5 and Embeddium. */
    REQUIRES_VIDEOMODE_RELOAD,
    REQUIRES_GAME_RESTART
}
