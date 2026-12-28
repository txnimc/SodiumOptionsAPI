package toni.sodiumoptionsapi.impl.legacy;

import com.google.common.collect.ImmutableList;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpact;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import net.minecraft.network.chat.Component;

/**
 * Where the option classes of Sodium 0.4 (1.18.2, 1.19.2), Sodium 0.2 (1.16.5) and Embeddium differ: names are plain
 * strings in Sodium 0.2, and Embeddium 1.16.5 has them as strings and as components.
 */
public final class OldOptions {
    private OldOptions() {
    }

    public static Component name(Option<?> option) {
        //? if >=1.17 {
        return option.getName();
        //?} else if forge {
        /*return option.getNewName();
        *///?} else {
        /*return Component.literal(option.getName());
        *///?}
    }

    public static Component name(OptionPage page) {
        //? if >=1.17 {
        return page.getName();
        //?} else if forge {
        /*return page.getNewName();
        *///?} else {
        /*return Component.literal(page.getName());
        *///?}
    }

    public static Component name(OptionImpact impact) {
        //? if >=1.17 {
        return impact.getLocalizedName();
        //?} else {
        /*return Component.literal(impact.toDisplayString());
        *///?}
    }

    public static OptionPage page(Component name, ImmutableList<OptionGroup> groups) {
        //? if >=1.17 || forge {
        return new OptionPage(name, groups);
        //?} else {
        /*return new OptionPage(name.getString(), groups);
        *///?}
    }
}
