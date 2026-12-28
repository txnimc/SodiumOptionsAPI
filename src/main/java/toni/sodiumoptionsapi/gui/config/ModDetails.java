package toni.sodiumoptionsapi.gui.config;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import toni.sodiumoptionsapi.legacy.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.api.options.ModOptionsBuilder;

//? fabric {
import java.nio.file.Files;
import net.fabricmc.loader.api.FabricLoader;
//?}
//? forge {
/*import java.nio.file.Files;
import net.minecraftforge.fml.ModList;
*///?}

/** Name, version, icon and colors of a mod in the list: from its SodiumOptions registration, else from the loader. */
record ModDetails(String name, String version, ResourceLocation icon, boolean tinted, Theme theme) {
    private static final ResourceLocation NO_ICON = new ResourceLocation("textures/misc/unknown_pack.png");
    private static final Map<String, ResourceLocation> LOADER_ICONS = new HashMap<>();

    /** The mod whose settings these are in the first place. */
    static boolean isSodium(String modId) {
        return modId.isEmpty() || modId.equals("sodium") || modId.equals("embeddium") || modId.equals("rubidium");
    }

    static ModDetails of(String modId, ModOptionsBuilder options) {
        if (isSodium(modId)) {
            //? fabric {
            ResourceLocation logo = new ResourceLocation(SodiumOptionsAPI.MOD_ID, "textures/sodium_options_api/gui/logo_transparent.png");
            return new ModDetails(loaderName("sodium"), loaderVersion("sodium"), logo, true, Theme.SODIUM);
            //?} else {
            /*// this old Embeddium has no such logo in one color, only its mod icon
            ResourceLocation logo = LOADER_ICONS.computeIfAbsent("embeddium", ModDetails::loaderIcon);
            return new ModDetails(loaderName("embeddium"), loaderVersion("embeddium"), logo, false, Theme.SODIUM);
            *///?}
        }
        String name = options != null && options.name() != null ? options.name() : loaderName(modId);
        String version = options != null && options.version() != null ? options.version() : loaderVersion(modId);
        Theme theme = Theme.of(modId, options != null ? options.colorTheme() : null);
        if (options != null && options.icon() != null) return new ModDetails(name, version, options.icon(), options.iconTinted(), theme);
        return new ModDetails(name, version, LOADER_ICONS.computeIfAbsent(modId, ModDetails::loaderIcon), false, theme);
    }

    void drawIcon(GuiGraphics g, int x, int y, int size) {
        if (theme == Theme.SODIUM && tinted) {
            // that logo has wide empty borders
            int grow = Math.round(size * 0.2F);
            x -= grow;
            y -= grow;
            size += 2 * grow;
        }
        g.bind(icon); // loads it on 1.16.5, where getTexture does not
        Minecraft.getInstance().getTextureManager().getTexture(icon).setFilter(true, false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (tinted) g.setColor((theme.light() >> 16 & 0xFF) / 255F, (theme.light() >> 8 & 0xFF) / 255F, (theme.light() & 0xFF) / 255F, 1F);
        g.blit(icon, x, y, size, size, 0F, 0F, 16, 16, 16, 16);
        g.setColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
    }

    private static String loaderName(String modId) {
        //? fabric {
        return FabricLoader.getInstance().getModContainer(modId).map(c -> c.getMetadata().getName()).orElse(modId);
        //?}
        //? forge {
        /*return ModList.get().getModContainerById(modId).map(c -> c.getModInfo().getDisplayName()).orElse(modId);
*///?}
    }

    private static String loaderVersion(String modId) {
        //? fabric {
        return FabricLoader.getInstance().getModContainer(modId).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
        //?}
        //? forge {
        /*return ModList.get().getModContainerById(modId).map(c -> c.getModInfo().getVersion().toString()).orElse("");
*///?}
    }

    private static ResourceLocation loaderIcon(String modId) {
        try (InputStream in = openLoaderIcon(modId)) {
            if (in == null) return NO_ICON;
            NativeImage image = NativeImage.read(in);
            if (image.getWidth() != image.getHeight()) {
                image.close();
                return NO_ICON;
            }
            ResourceLocation location = new ResourceLocation(SodiumOptionsAPI.MOD_ID, "mod_icon/" + modId);
            Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(image));
            return location;
        } catch (Exception e) {
            SodiumOptionsAPI.LOG.warn("Could not read the icon of '{}'", modId, e);
            return NO_ICON;
        }
    }

    private static InputStream openLoaderIcon(String modId) throws java.io.IOException {
        //? fabric {
        var path = FabricLoader.getInstance().getModContainer(modId).flatMap(c -> c.getMetadata().getIconPath(64).flatMap(c::findPath));
        return path.isPresent() ? Files.newInputStream(path.get()) : null;
        //?}
        //? forge {
        /*var info = ModList.get().getModContainerById(modId).map(c -> (net.minecraftforge.fml.loading.moddiscovery.ModInfo) c.getModInfo()).orElse(null);
        var owner = ModList.get().getModFileById(modId);
        if (info == null || owner == null) return null;
        // some mods name it for the whole file, not for the mod
        String logo = info.getLogoFile().orElse("");
        if (logo.isBlank()) return null;
        var file = owner.getFile().findResource(logo);
        return Files.exists(file) ? Files.newInputStream(file) : null;
*///?}
    }
}
