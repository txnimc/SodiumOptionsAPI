package toni.sodiumoptionsapi.selftest;

import java.util.EnumSet;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.api.options.OptionFlag;
import toni.sodiumoptionsapi.api.options.OptionImpact;
import toni.sodiumoptionsapi.api.options.SodiumOptions;

/**
 * The Options API used the way an addon mod uses it: one page with an option of every kind, kept in memory. Only
 * registered inside a playtest run (dev/playtest), so players never see this page. The playtest checks change the
 * options through Sodium / Embeddium and read the values back here.
 */
public final class SelfTest {
    /** In a playtest, or in a dev run started with -Ptestpage (mod.gradle.kts), to look at the page by hand. */
    public static final boolean ENABLED = toni.sodiumoptionsapi.playtest.Playtest.ACTIVE || Boolean.getBoolean("sodium_options_api.testpage");
    /** The mod id the test page is registered under: its own entry in Sodium's mod list. */
    public static final String TEST_MOD = SodiumOptionsAPI.MOD_ID;

    public enum Quality {
        FAST, FANCY, FABULOUS
    }

    public static volatile boolean fancy = true;
    public static volatile Quality quality = Quality.FANCY;
    public static volatile int distance = 8;
    public static volatile boolean extras = false;
    public static volatile int saves = 0;
    public static volatile int buttonPresses = 0;

    private SelfTest() {
    }

    public static Identifier id(String path) {
        //? if >=1.21 {
        return Identifier.fromNamespaceAndPath(TEST_MOD, path);
        //?} else {
        /*return new Identifier(TEST_MOD, path);
        *///?}
    }

    public static String state() {
        return "fancy=" + fancy + " quality=" + quality + " distance=" + distance + " extras=" + extras + " saves=" + saves;
    }

    public static void register() {
        SodiumOptions.register(TEST_MOD, options -> options
            .setName("Options API Test")
            .setVersion("selftest")
            .setNonTintedIcon(id("icon.png"))
            .addPage(options.createOptionPage(id("selftest"))
                .setName(Component.literal("Options API Test"))
                .addOptionGroup(options.createOptionGroup(id("basics"))
                    .addOption(options.createBooleanOption(id("fancy"))
                        .setName(Component.literal("Fancy"))
                        .setTooltip(Component.literal("A tick box. The options below are greyed out while it is off."))
                        .setImpact(OptionImpact.LOW)
                        .setDefaultValue(true)
                        .setBinding(value -> fancy = value, () -> fancy)
                        .setStorageHandler(() -> saves++))
                    .addOption(options.createEnumOption(id("quality"), Quality.class)
                        .setName(Component.literal("Quality"))
                        .setTooltip(value -> Component.literal("A choice. Now: " + value))
                        .setElementNameProvider(value -> Component.literal(value.name().charAt(0) + value.name().substring(1).toLowerCase()))
                        .setAllowedValues(EnumSet.of(Quality.FAST, Quality.FANCY))
                        .setImpact(OptionImpact.MEDIUM)
                        .setFlags(OptionFlag.REQUIRES_RENDERER_UPDATE)
                        .setEnabledProvider(state -> state.readBooleanOption(id("fancy")), id("fancy"))
                        .setDefaultValue(Quality.FANCY)
                        .setBinding(value -> quality = value, () -> quality)
                        .setStorageHandler(() -> saves++))
                    .addOption(options.createIntegerOption(id("distance"))
                        .setName(Component.literal("Distance"))
                        .setTooltip(Component.literal("A slider from 2 to 32 in steps of 2."))
                        .setRange(2, 32, 2)
                        .setValueFormatter(value -> Component.literal(value + " chunks"))
                        .setEnabledProvider(state -> state.readBooleanOption(id("fancy")), id("fancy"))
                        .setDefaultValue(8)
                        .setBinding(value -> distance = value, () -> distance)
                        .setStorageHandler(() -> saves++)))
                .addOptionGroup(options.createOptionGroup(id("more"))
                    .setName(Component.literal("More"))
                    .addOption(options.createBooleanOption(id("extras"))
                        .setName(Component.literal("Extras"))
                        .setTooltip(Component.literal("A tick box in a second group."))
                        .setDefaultValue(false)
                        .setBinding(value -> extras = value, () -> extras)
                        .setStorageHandler(() -> saves++))
                    .addOption(options.createExternalButtonOption(id("button"))
                        .setName(Component.literal("Open something"))
                        .setTooltip(Component.literal("A button (official Sodium only)."))
                        .setScreenConsumer(parent -> buttonPresses++)))));
    }
}
