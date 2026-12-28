package toni.sodiumoptionsapi.util;

import net.minecraft.network.chat.Component;
//? if >=1.19 {
import net.minecraft.network.chat.contents.TranslatableContents;
//?} else {
/*import net.minecraft.network.chat.TranslatableComponent;
*///?}

public final class Texts {
    private Texts() {
    }

    /** The translation key of a text, or null when it has none (every name in Sodium 0.2 is plain text). */
    public static String key(Component text) {
        //? if >=1.19 {
        return text.getContents() instanceof TranslatableContents contents ? contents.getKey() : null;
        //?} else {
        /*return text instanceof TranslatableComponent contents ? contents.getKey() : null;
        *///?}
    }

    public static String keyOrText(Component text) {
        String key = key(text);
        return key != null ? key : text.getString();
    }
}
