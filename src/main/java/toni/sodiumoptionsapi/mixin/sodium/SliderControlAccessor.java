package toni.sodiumoptionsapi.mixin.sodium;

import me.jellysquid.mods.sodium.client.gui.options.control.ControlValueFormatter;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = SliderControl.class, remap = false)
public interface SliderControlAccessor {
    @Accessor("min")
    int sodiumOptionsAPI$min();

    @Accessor("max")
    int sodiumOptionsAPI$max();

    @Accessor("interval")
    int sodiumOptionsAPI$interval();

    @Accessor("mode")
    ControlValueFormatter sodiumOptionsAPI$mode();
}
