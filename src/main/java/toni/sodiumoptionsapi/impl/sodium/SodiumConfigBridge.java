package toni.sodiumoptionsapi.impl.sodium;

//? if >=1.21 {
import java.util.IdentityHashMap;
import java.util.Map;
import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.ConfigState;
import net.caffeinemc.mods.sodium.api.config.StorageEventHandler;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.api.options.BooleanOptionBuilder;
import toni.sodiumoptionsapi.api.options.EnumOptionBuilder;
import toni.sodiumoptionsapi.api.options.ExternalButtonOptionBuilder;
import toni.sodiumoptionsapi.api.options.IntegerOptionBuilder;
import toni.sodiumoptionsapi.api.options.ModOptionsBuilder;
import toni.sodiumoptionsapi.api.options.OptionBuilder;
import toni.sodiumoptionsapi.api.options.OptionFlag;
import toni.sodiumoptionsapi.api.options.OptionGroupBuilder;
import toni.sodiumoptionsapi.api.options.OptionImpact;
import toni.sodiumoptionsapi.api.options.OptionPageBuilder;
import toni.sodiumoptionsapi.api.options.OptionState;
import toni.sodiumoptionsapi.api.options.SodiumOptions;
import toni.sodiumoptionsapi.api.options.StatefulOptionBuilder;

/**
 * Hands everything registered with {@link SodiumOptions} to official Sodium through its config API (Sodium 0.8+).
 * Sodium finds this class through the {@code sodium:config_api_user} entrypoint (fabric.mod.json) or mod property
 * (neoforge.mods.toml) and is the only thing that loads it, so nothing here runs without Sodium. Sodium draws the
 * settings itself: on these versions the Options API changes nothing on the screen.
 */
public final class SodiumConfigBridge implements ConfigEntryPoint {
    /** How many mods' settings the last build handed to Sodium (for the playtests). */
    public static volatile int registeredMods = -1;

    private final Map<Runnable, StorageEventHandler> storageHandlers = new IdentityHashMap<>();

    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        int count = 0;
        for (ModOptionsBuilder mod : SodiumOptions.collect()) {
            if (mod.pages().isEmpty()) continue;
            try {
                register(builder, mod);
                count++;
            } catch (Throwable t) {
                SodiumOptionsAPI.LOG.error("The settings of '{}' could not be given to Sodium", mod.modId(), t);
            }
        }
        registeredMods = count;
        SodiumOptionsAPI.LOG.info("Gave the settings of {} mod(s) to Sodium", count);
    }

    private void register(ConfigBuilder builder, ModOptionsBuilder mod) {
        var options = builder.registerModOptions(mod.modId());
        if (mod.name() != null) options.setName(mod.name());
        if (mod.version() != null) options.setVersion(mod.version());
        if (mod.icon() != null) {
            if (mod.iconTinted()) options.setIcon(mod.icon());
            else options.setNonTintedIcon(mod.icon());
        }
        if (mod.colorTheme() != null) options.setColorTheme(builder.createColorTheme().setBaseThemeRGB(mod.colorTheme()));
        for (OptionPageBuilder page : mod.pages()) {
            var officialPage = builder.createOptionPage().setName(page.name());
            for (OptionGroupBuilder group : page.groups()) {
                var officialGroup = builder.createOptionGroup();
                if (group.name() != null) officialGroup.setName(group.name());
                for (OptionBuilder<?> option : group.options()) officialGroup.addOption(option(builder, option));
                officialPage.addOptionGroup(officialGroup);
            }
            options.addPage(officialPage);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private net.caffeinemc.mods.sodium.api.config.structure.OptionBuilder option(ConfigBuilder builder, OptionBuilder<?> option) {
        if (option instanceof BooleanOptionBuilder bool) {
            return stateful(builder.createBooleanOption(bool.id()), bool);
        }
        if (option instanceof IntegerOptionBuilder integer) {
            var formatter = integer.formatter();
            return stateful(builder.createIntegerOption(integer.id())
                .setRange(integer.min(), integer.max(), integer.step())
                .setValueFormatter(formatter::apply), integer);
        }
        if (option instanceof EnumOptionBuilder<?> enumeration) {
            EnumOptionBuilder raw = enumeration;
            net.caffeinemc.mods.sodium.api.config.structure.EnumOptionBuilder official = builder.createEnumOption(raw.id(), raw.type());
            official.setAllowedValues(raw.allowedValues());
            official.setElementNameProvider(raw.elementNameProvider());
            return stateful(official, raw);
        }
        if (option instanceof ExternalButtonOptionBuilder button) {
            var official = builder.createExternalButtonOption(button.id())
                .setName(button.name())
                .setTooltip(tooltip(button))
                .setScreenConsumer(button.screenConsumer());
            enabled(official, button);
            return official;
        }
        throw new IllegalArgumentException("Unknown option type " + option.getClass().getName());
    }

    private <V> net.caffeinemc.mods.sodium.api.config.structure.OptionBuilder stateful(
        net.caffeinemc.mods.sodium.api.config.structure.StatefulOptionBuilder<V> official, StatefulOptionBuilder<V, ?> option) {
        official.setName(option.name());
        if (option.tooltipProvider() != null) official.setTooltip(option.tooltipProvider());
        else official.setTooltip(tooltip(option));
        if (option.impact() != null) official.setImpact(impact(option.impact()));
        var flags = option.flags();
        if (!flags.isEmpty()) {
            official.setFlags(flags.stream().map(SodiumConfigBridge::flag)
                .toArray(net.caffeinemc.mods.sodium.api.config.option.OptionFlag[]::new));
        }
        official.setDefaultValue(option.defaultValue());
        official.setBinding(option.save(), option.load());
        official.setStorageHandler(storageHandlers.computeIfAbsent(option.storageHandler(), handler -> handler::run));
        enabled(official, option);
        return official;
    }

    private static void enabled(net.caffeinemc.mods.sodium.api.config.structure.OptionBuilder official, OptionBuilder<?> option) {
        var provider = option.enabledProvider();
        if (provider != null) official.setEnabledProvider(state -> provider.apply(new State(state)), option.enabledDependencies());
        else official.setEnabled(option.enabled());
    }

    private static Component tooltip(OptionBuilder<?> option) {
        return option.tooltip() != null ? option.tooltip() : Component.empty();
    }

    private static net.caffeinemc.mods.sodium.api.config.option.OptionImpact impact(OptionImpact impact) {
        return switch (impact) {
            case LOW -> net.caffeinemc.mods.sodium.api.config.option.OptionImpact.LOW;
            case MEDIUM -> net.caffeinemc.mods.sodium.api.config.option.OptionImpact.MEDIUM;
            case HIGH -> net.caffeinemc.mods.sodium.api.config.option.OptionImpact.HIGH;
            case VARIES -> net.caffeinemc.mods.sodium.api.config.option.OptionImpact.VARIES;
        };
    }

    private static net.caffeinemc.mods.sodium.api.config.option.OptionFlag flag(OptionFlag flag) {
        return switch (flag) {
            case REQUIRES_RENDERER_RELOAD -> net.caffeinemc.mods.sodium.api.config.option.OptionFlag.REQUIRES_RENDERER_RELOAD;
            case REQUIRES_RENDERER_UPDATE -> net.caffeinemc.mods.sodium.api.config.option.OptionFlag.REQUIRES_RENDERER_UPDATE;
            case REQUIRES_ASSET_RELOAD -> net.caffeinemc.mods.sodium.api.config.option.OptionFlag.REQUIRES_ASSET_RELOAD;
            case REQUIRES_VIDEOMODE_RELOAD -> net.caffeinemc.mods.sodium.api.config.option.OptionFlag.REQUIRES_VIDEOMODE_RELOAD;
            case REQUIRES_GAME_RESTART -> net.caffeinemc.mods.sodium.api.config.option.OptionFlag.REQUIRES_GAME_RESTART;
        };
    }

    private record State(ConfigState state) implements OptionState {
        @Override
        public boolean readBooleanOption(Identifier id) {
            return state.readBooleanOption(id);
        }

        @Override
        public int readIntOption(Identifier id) {
            return state.readIntOption(id);
        }

        @Override
        public <E extends Enum<E>> E readEnumOption(Identifier id, Class<E> type) {
            return state.readEnumOption(id, type);
        }
    }
}
//?}
