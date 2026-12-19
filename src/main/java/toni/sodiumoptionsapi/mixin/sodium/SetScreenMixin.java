package toni.sodiumoptionsapi.mixin.sodium;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import toni.sodiumoptionsapi.gui.config.ConfigScreens;

/** The one place every way to the video settings goes through (Options, Mod Menu, a key binding of another mod). */
@Mixin(Minecraft.class)
public class SetScreenMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen sodium_options_api$newSettingsScreen(Screen screen) {
        return ConfigScreens.replace(screen);
    }
}
