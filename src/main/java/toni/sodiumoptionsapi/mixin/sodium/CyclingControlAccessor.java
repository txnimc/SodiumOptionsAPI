package toni.sodiumoptionsapi.mixin.sodium;

import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = CyclingControl.class, remap = false)
public interface CyclingControlAccessor {
    @Accessor("allowedValues")
    Enum<?>[] sodiumOptionsAPI$allowedValues();

    //? if >=1.17 || forge {
    @Accessor("names")
    Component[] sodiumOptionsAPI$names();
    //?} else {
    /*@Accessor("names")
    String[] sodiumOptionsAPI$names();
    *///?}
}
