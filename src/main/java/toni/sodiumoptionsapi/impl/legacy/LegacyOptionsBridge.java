package toni.sodiumoptionsapi.impl.legacy;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.api.ExtendedOptionGroup;
import toni.sodiumoptionsapi.api.OptionGUIConstruction;
import toni.sodiumoptionsapi.api.OptionIdentifier;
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
import toni.sodiumoptionsapi.util.IOptionGroupIdAccessor;

/**
 * Turns everything registered with {@link SodiumOptions} into Sodium 0.4 / 0.2 / Embeddium option pages, each time the settings screen is built
 * ({@link OptionGUIConstruction}). {@link OldOptions} has what differs between them.
 *
 * <p>The new settings screen (gui/config) shows all of a registration, with the help of {@link #info}. What the old
 * screens can't do: a group heading, a button that opens a screen (left out), a tooltip or an
 * enabled state that follows unapplied changes (both are worked out when the screen opens), and custom names for an
 * enum whose allowed values are limited (the values' own names are shown).
 */
public final class LegacyOptionsBridge {
    /** How many pages the last build added (for the playtests). */
    public static volatile int addedPages = -1;
    /** The pages of the last build (for the playtests). */
    public static volatile List<OptionPage> lastPages = List.of();
    /** The options of the last build by id (for the playtests). */
    public static volatile Map<ResourceLocation, Option<?>> lastOptions = Map.of();

    /**
     * What an old-style page can't hold of the registration it was built from, for the new settings screen
     * (gui/config). {@code live} reads the values as they are on the screen, not yet applied.
     */
    public record PageInfo(ModOptionsBuilder mod, OptionPageBuilder page, Map<OptionGroupBuilder, OptionGroup> groups,
        Map<ResourceLocation, Option<?>> options, OptionState live) {
    }

    private static volatile Map<OptionPage, PageInfo> infos = Map.of();

    private LegacyOptionsBridge() {
    }

    /** Null for a page that was not registered through SodiumOptions, and for the pages of an earlier build. */
    public static PageInfo info(OptionPage page) {
        return infos.get(page);
    }

    public static void init() {
        OptionGUIConstruction.EVENT.register(LegacyOptionsBridge::addPages);
    }

    private static void addPages(List<OptionPage> pages) {
        List<OptionPage> built = new ArrayList<>();
        Map<ResourceLocation, Option<?>> byId = new HashMap<>();
        Map<OptionPage, PageInfo> newInfos = new IdentityHashMap<>();
        for (ModOptionsBuilder mod : SodiumOptions.collect()) {
            try {
                State state = new State(mod, Map.of());
                Map<Runnable, OptionStorage<Object>> storages = new IdentityHashMap<>();
                OptionState live = new State(mod, byId);
                for (OptionPageBuilder page : mod.pages()) {
                    Map<OptionGroupBuilder, OptionGroup> groups = new IdentityHashMap<>();
                    OptionPage done = page(page, state, storages, byId, groups);
                    newInfos.put(done, new PageInfo(mod, page, groups, byId, live));
                    built.add(done);
                }
            } catch (Throwable t) {
                SodiumOptionsAPI.LOG.error("The settings of '{}' could not be built", mod.modId(), t);
            }
        }
        infos = newInfos;
        pages.addAll(built);
        addedPages = built.size();
        lastPages = List.copyOf(built);
        lastOptions = byId;
    }

    private static OptionPage page(OptionPageBuilder page, State state, Map<Runnable, OptionStorage<Object>> storages,
        Map<ResourceLocation, Option<?>> byId, Map<OptionGroupBuilder, OptionGroup> byBuilder) {
        List<OptionGroup> groups = new ArrayList<>();
        for (OptionGroupBuilder group : page.groups()) {
            OptionGroup.Builder builder = ExtendedOptionGroup.createBuilder(group.id());
            int count = 0;
            for (OptionBuilder<?> option : group.options()) {
                Option<?> built = option(option, state, storages);
                if (built == null) continue;
                builder.add(built);
                byId.put(option.id(), built);
                count++;
            }
            if (count > 0) {
                OptionGroup done = builder.build();
                groups.add(done);
                byBuilder.put(group, done);
            }
        }
        OptionPage built = OldOptions.page(page.name(), ImmutableList.copyOf(groups));
        ((IOptionGroupIdAccessor) built).sodiumOptionsAPI$setId(OptionIdentifier.create(page.id()));
        return built;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Option<?> option(OptionBuilder<?> option, State state, Map<Runnable, OptionStorage<Object>> storages) {
        if (option instanceof ExternalButtonOptionBuilder) return null;
        if (option instanceof BooleanOptionBuilder bool) {
            return stateful(boolean.class, bool, state, storages).setControl(TickBoxControl::new).build();
        }
        if (option instanceof IntegerOptionBuilder integer) {
            var formatter = integer.formatter();
            return stateful(int.class, integer, state, storages)
                .setControl(o -> new SliderControl(o, integer.min(), integer.max(), integer.step(), value -> formatter.apply(value).getString()))
                .build();
        }
        if (option instanceof EnumOptionBuilder<?> enumeration) {
            EnumOptionBuilder raw = enumeration;
            Class type = raw.type();
            Object[] all = type.getEnumConstants();
            Set allowed = raw.allowedValues();
            OptionImpl.Builder builder = stateful(type, raw, state, storages);
            if (allowed.size() == all.length) {
                //? if >=1.17 || forge {
                Component[] names = new Component[all.length];
                for (int i = 0; i < all.length; i++) names[i] = (Component) raw.elementNameProvider().apply(all[i]);
                //?} else {
                /*String[] names = new String[all.length];
                for (int i = 0; i < all.length; i++) names[i] = ((Component) raw.elementNameProvider().apply(all[i])).getString();
                *///?}
                builder.setControl(o -> new CyclingControl((Option) o, type, names));
            } else {
                Enum[] values = (Enum[]) java.lang.reflect.Array.newInstance(type, allowed.size());
                int i = 0;
                for (Object value : all) if (allowed.contains(value)) values[i++] = (Enum) value;
                builder.setControl(o -> new CyclingControl((Option) o, type, values));
            }
            return builder.build();
        }
        throw new IllegalArgumentException("Unknown option type " + option.getClass().getName());
    }

    private static <V> OptionImpl.Builder<Object, V> stateful(Class<V> type, StatefulOptionBuilder<V, ?> option, State state,
        Map<Runnable, OptionStorage<Object>> storages) {
        OptionStorage<Object> storage = storages.computeIfAbsent(option.storageHandler(), Storage::new);
        var save = option.save();
        var load = option.load();
        Component tooltip = option.tooltipProvider() != null ? option.tooltipProvider().apply(load.get()) : option.tooltip();
        OptionImpl.Builder<Object, V> builder = OptionImpl.createBuilder(type, storage)
            //? if >=1.17 || forge {
            .setName(option.name())
            .setTooltip(tooltip != null ? tooltip : Component.empty())
            //?} else {
            /*.setName(option.name().getString())
            .setTooltip(tooltip != null ? tooltip.getString() : "")
            *///?}
            .setBinding((data, value) -> save.accept(value), data -> load.get())
            .setEnabled(option.enabledProvider() != null ? option.enabledProvider().apply(state) : option.enabled());
        if (option.impact() != null) builder.setImpact(impact(option.impact()));
        List<me.jellysquid.mods.sodium.client.gui.options.OptionFlag> flags = new ArrayList<>();
        for (OptionFlag flag : option.flags()) {
            switch (flag) {
                case REQUIRES_RENDERER_RELOAD -> flags.add(me.jellysquid.mods.sodium.client.gui.options.OptionFlag.REQUIRES_RENDERER_RELOAD);
                //? if >=1.17 {
                case REQUIRES_RENDERER_UPDATE -> flags.add(me.jellysquid.mods.sodium.client.gui.options.OptionFlag.REQUIRES_RENDERER_UPDATE);
                //?} else {
                /*// Sodium 0.2 has no smaller update
                case REQUIRES_RENDERER_UPDATE -> flags.add(me.jellysquid.mods.sodium.client.gui.options.OptionFlag.REQUIRES_RENDERER_RELOAD);
                *///?}
                case REQUIRES_ASSET_RELOAD -> flags.add(me.jellysquid.mods.sodium.client.gui.options.OptionFlag.REQUIRES_ASSET_RELOAD);
                case REQUIRES_GAME_RESTART -> flags.add(me.jellysquid.mods.sodium.client.gui.options.OptionFlag.REQUIRES_GAME_RESTART);
                case REQUIRES_VIDEOMODE_RELOAD -> { }
            }
        }
        if (!flags.isEmpty()) builder.setFlags(flags.toArray(new me.jellysquid.mods.sodium.client.gui.options.OptionFlag[0]));
        return builder;
    }

    private static me.jellysquid.mods.sodium.client.gui.options.OptionImpact impact(OptionImpact impact) {
        return switch (impact) {
            case LOW -> me.jellysquid.mods.sodium.client.gui.options.OptionImpact.LOW;
            case MEDIUM -> me.jellysquid.mods.sodium.client.gui.options.OptionImpact.MEDIUM;
            case HIGH -> me.jellysquid.mods.sodium.client.gui.options.OptionImpact.HIGH;
            case VARIES -> me.jellysquid.mods.sodium.client.gui.options.OptionImpact.VARIES;
        };
    }

    /** Sodium calls save() once for every storage that had a changed option. */
    private record Storage(Runnable afterSave) implements OptionStorage<Object> {
        @Override
        public Object getData() {
            return this;
        }

        @Override
        public void save() {
            afterSave.run();
        }
    }

    /** The current values of a mod's options: those of the built options when given, else read through the bindings. */
    private static final class State implements OptionState {
        private final Map<ResourceLocation, StatefulOptionBuilder<?, ?>> options = new HashMap<>();

        private final Map<ResourceLocation, Option<?>> built;

        State(ModOptionsBuilder mod, Map<ResourceLocation, Option<?>> built) {
            this.built = built;
            for (OptionPageBuilder page : mod.pages())
                for (OptionGroupBuilder group : page.groups())
                    for (OptionBuilder<?> option : group.options())
                        if (option instanceof StatefulOptionBuilder<?, ?> stateful) options.put(option.id(), stateful);
        }

        private Object read(ResourceLocation id) {
            Option<?> shown = built.get(id);
            if (shown != null) return shown.getValue();
            StatefulOptionBuilder<?, ?> option = options.get(id);
            if (option == null) throw new IllegalArgumentException("No option " + id + " in this mod's settings");
            return option.load().get();
        }

        @Override
        public boolean readBooleanOption(ResourceLocation id) {
            return (Boolean) read(id);
        }

        @Override
        public int readIntOption(ResourceLocation id) {
            return (Integer) read(id);
        }

        @Override
        public <E extends Enum<E>> E readEnumOption(ResourceLocation id, Class<E> type) {
            return type.cast(read(id));
        }
    }
}
