package toni.sodiumoptionsapi.api;

//? fabric {
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
//?} else {
/*import toni.sodiumoptionsapi.api.event.Event;
import toni.sodiumoptionsapi.api.event.EventFactory;
*///?}
import net.minecraft.network.chat.Component;

import java.util.List;

import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;

public interface OptionPageConstruction {
    Event<OptionPageConstruction> EVENT = EventFactory.createArrayBacked(OptionPageConstruction.class, (listeners) -> (id, name, additionalGroups) -> {
        for (OptionPageConstruction event : listeners) {
            event.onPageConstruction(id, name, additionalGroups);
        }
    });

    void onPageConstruction(OptionIdentifier<Void> id, Component name, List<OptionGroup> additionalGroups);
}
