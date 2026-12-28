package toni.sodiumoptionsapi.legacy;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * {@code Component.translatableWithFallback} for versions before 1.19.4: the translation when the game knows the key,
 * else the English text (Fabric loads a mod's language files only when Fabric API is there).
 */
public final class LegacyText {
    private LegacyText() {
    }

    public static MutableComponent translatable(String key, String fallback, Object... args) {
        if (Language.getInstance().has(key)) return Component.translatable(key, args);
        Object[] plain = new Object[args.length];
        for (int i = 0; i < args.length; i++) plain[i] = args[i] instanceof Component c ? c.getString() : args[i];
        return Component.literal(args.length == 0 ? fallback : String.format(fallback, plain));
    }
}
