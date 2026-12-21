package toni.sodiumoptionsapi.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Stream;

import toni.sodiumoptionsapi.api.OptionIdentifier;

//? fabric {
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModOrigin;
//?}
//? forge {
/*import net.minecraftforge.fml.ModList;
*///?}

public class OptionIdGenerator {
    private static final List<String> BLACKLISTED_PREFIXES = List.of(
        "toni.sodiumoptionsapi",
        "net.caffeinemc.mods.sodium",
        "me.jellysquid.mods.sodium",
        "org.embeddedt.embeddium",
        "net.minecraft",
        "net.neoforged",
        // the loader is under every stack and is never the owner of a page (it matched in dev runs)
        "net.fabricmc."
    );

    private static final List<String> BLACKLISTED_PACKAGES = List.of(
        "flashback",
        "moulberry",
        "dynamic_fps",
        "axiom"
    );

    private static boolean isAllowedClass(String name) {
        for (String packageName : BLACKLISTED_PACKAGES) {
            if (name.contains(packageName)) {
                return false;
            }
        }

        for(String prefix : BLACKLISTED_PREFIXES) {
            if(name.startsWith(prefix)) {
                return false;
            }
        }
        return true;
    }

    private static Stream<Class<?>> streamFromName(String name) {
        try {
            return Stream.of(Class.forName(name));
        } catch(Throwable e) {
            return Stream.empty();
        }
    }

    private static final Map<Path, String> MOD_ID_FROM_URL_CACHE = new HashMap<>();

    static {

//? fabric {
        for(var info : FabricLoader.getInstance().getAllMods()) {
            var origin = info.getOrigin();
            if(origin.getKind() == ModOrigin.Kind.PATH) {
                for(Path rootPath : origin.getPaths()) {
                    MOD_ID_FROM_URL_CACHE.put(rootPath, info.getMetadata().getId());
                }
//?}
//? forge {
/*        for(var info : ModList.get().getModFiles()) {
            if(info.getMods().isEmpty()) {
                continue;
*///?}
            }
//? forge {
/*            Path rootPath;
            try {
                rootPath = info.getFile().findResource("/");
            } catch(Throwable e) {
                continue;
            }
            MOD_ID_FROM_URL_CACHE.put(rootPath, info.getMods().get(0).getModId());
*///?}
        }

    }

    private static String modOf(Class<?> clz) {
        try {
            var source = clz.getProtectionDomain().getCodeSource();
            if(source != null) {
                URL url = source.getLocation();
                if(url != null) {
                    return MOD_ID_FROM_URL_CACHE.get(Paths.get(url.toURI()));
                }
            }
        } catch(URISyntaxException ignored) {}
        return null;
    }

    /** The id of the mod a class is from, or null when unknown, or when it is from Sodium, Minecraft or a loader. */
    public static String ownerOf(Class<?> clz) {
        if(!isAllowedClass(clz.getName())) return null;
        String id = modOf(clz);
//? fabric {
        if(id == null) {
            // a class is loaded from elsewhere when the loader remapped its jar (dev runs)
            String file = clz.getName().replace('.', '/') + ".class";
            for(var mod : FabricLoader.getInstance().getAllMods()) {
                if(mod.findPath(file).isPresent()) return mod.getMetadata().getId();
            }
        }
//?}
        return id;
    }

    // The settings screens whose constructors build the option pages: whatever is below one on the stack only opened
    // the screen (a mod with a key to open the video settings, or one reading them) and never owns a page.
    private static final Set<String> SETTINGS_SCREENS = Set.of(
        "me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI",
        "me.flashyreese.mods.reeses_sodium_options.client.gui.SodiumVideoOptionsScreen",
        "org.embeddedt.embeddium.gui.EmbeddiumVideoOptionsScreen");

    private static boolean buildsPages(StackWalker.StackFrame frame) {
        return frame.getMethodName().equals("<init>") && SETTINGS_SCREENS.contains(frame.getClassName());
    }

    public static <T> OptionIdentifier<T> generateId(String path) {
        var modId = StackWalker.getInstance().walk(frameStream -> {
            return frameStream
                    .takeWhile(frame -> !buildsPages(frame))
                    .map(StackWalker.StackFrame::getClassName)
                    .filter(OptionIdGenerator::isAllowedClass)
                    .flatMap(OptionIdGenerator::streamFromName)
                    .map(OptionIdGenerator::modOf)
                    .filter(Objects::nonNull)
                    .findFirst();
        });
        return modId.filter(id -> !id.equals("minecraft")).map(s -> (OptionIdentifier<T>) OptionIdentifier.create(s, path)).orElse(null);
    }
}
