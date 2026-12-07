package toni.sodiumoptionsapi.api.options;

import net.minecraft.resources.Identifier;

/**
 * The values of options as the settings screen shows them right now (including changes not applied yet), for
 * {@link OptionBuilder#setEnabledProvider}. Options are found by the id they were created with.
 */
public interface OptionState {
    boolean readBooleanOption(Identifier id);

    int readIntOption(Identifier id);

    <E extends Enum<E>> E readEnumOption(Identifier id, Class<E> type);
}
