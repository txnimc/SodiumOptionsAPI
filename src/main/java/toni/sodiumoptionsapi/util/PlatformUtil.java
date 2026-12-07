package toni.sodiumoptionsapi.util;

//? fabric {
import net.fabricmc.loader.api.FabricLoader;
//?}
//? forge {
/*import net.minecraftforge.fml.loading.FMLLoader;
*///?}

public class PlatformUtil {
    public static boolean modPresent(String modid) {

//? fabric {
        return FabricLoader.getInstance().isModLoaded(modid);
//?}
//? forge {
/*        return FMLLoader.getLoadingModList().getModFileById(modid) != null;
*///?}

    }
}
