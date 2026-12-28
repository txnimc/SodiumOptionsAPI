package toni.sodiumoptionsapi.gui;

import com.mojang.blaze3d.platform.NativeImage;
import net.caffeinemc.mods.sodium.api.util.ColorARGB;
import net.minecraft.client.Minecraft;
import toni.sodiumoptionsapi.legacy.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;

import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.mixin.sodium.FlatButtonWidgetAccessor;
import toni.sodiumoptionsapi.util.ILeftAlignOffsetAccessor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

import me.jellysquid.mods.sodium.client.gui.widgets.FlatButtonWidget;
import me.jellysquid.mods.sodium.client.util.Dim2i;

//? fabric {
import net.fabricmc.loader.api.FabricLoader;
//?}
//? forge {
/*import net.minecraftforge.resource.PathPackResources;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.resource.ResourcePackLoader;
*///?}

public class TabHeaderWidget extends FlatButtonWidget {
    private static final ResourceLocation FALLBACK_LOCATION =  new ResourceLocation ("textures/misc/unknown_pack.png");

    private static final Set<String> erroredLogos = new HashSet<>();
    private final ResourceLocation logoTexture;
    private final boolean isTitle;

    public static MutableComponent getLabel(String modId, boolean underline ) {
        return (switch(modId) {
            // TODO handle long mod names better, this is the only one we know of right now
            case "sspb" -> Component.literal("SSPB");
            default -> idComponent(modId);
        }).withStyle(s -> s.withUnderlined(underline));
    }

    static MutableComponent idComponent(String namespace) {
        return Component.literal(getModName(namespace));
    }

    public static String getModName(String modId) {

//? fabric {
        return FabricLoader.getInstance().getModContainer(modId).map(container -> container.getMetadata().getName()).orElse(modId);
//?}
//? forge {
        /*return ModList.get().getModContainerById(modId).map(container -> container.getModInfo().getDisplayName()).orElse(modId);
*///?}

    }

    public TabHeaderWidget(Dim2i dim, String modId, Runnable action) {
        super(dim, getLabel(modId, action == null), action == null ? () -> { } : action);

        isTitle = action == null;

//? fabric {
        Optional<Path> logoFile = erroredLogos.contains(modId) ? Optional.empty() : FabricLoader.getInstance().getModContainer(modId).flatMap(c -> c.getMetadata().getIconPath(32).flatMap(c::findPath));
//?}
//? forge {
        /*Optional<String> logoFile = erroredLogos.contains(modId) ? Optional.empty() : ModList.get().getModContainerById(modId).flatMap(c -> c.getModInfo().getLogoFile());
*///?}

        ResourceLocation texture = null;
        if(logoFile.isPresent()) {

//? fabric {
            try(InputStream is = Files.newInputStream(logoFile.get())) {
                if (is != null) {
                    NativeImage logo = NativeImage.read(is);
//?}
//? forge {
            /*final PathPackResources resourcePack = ResourcePackLoader.getPackFor(modId)
                    .orElse(ResourcePackLoader.getPackFor("forge").
                            orElseThrow(()->new RuntimeException("Can't find forge, WHAT!")));
            try {
                var paths = Arrays.stream(logoFile.get().split("/")).map(s -> s.toLowerCase()).toArray(String[]::new);
                IoSupplier<InputStream> logoResource = resourcePack.getRootResource(paths);
                if (logoResource != null) {
                    NativeImage logo = NativeImage.read(logoResource.get());
*///?}
                    if(logo.getWidth() != logo.getHeight()) {
                        logo.close();
                        throw new IOException("Logo " + logoFile.get() + " for " + modId + " is not square");
                    }
//? fabric {
                    texture =  new ResourceLocation ("sodium", "logo/" + modId);
                    Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture( logo));
//?}
//? forge {
                    /*texture = new ResourceLocation( "embeddium" , "logo/" + modId);
                    Minecraft.getInstance().textureManager.register(texture, new DynamicTexture(logo));
*///?}
                }
            } catch(IOException e) {
                erroredLogos.add(modId);
                SodiumOptionsAPI.LOGGER.error("Exception reading logo for " + modId, e);
            }

        }

        this.setStyle(getStyle());
        this.logoTexture = texture;
    }

    public FlatButtonWidget.Style getStyle() {
        FlatButtonWidget.Style style = new FlatButtonWidget.Style();
        style.bgHovered = isTitle ? ColorARGB.pack(0, 0, 0, 140) : -536870912;
        style.bgDefault = ColorARGB.pack(0, 0, 0, 140);
        style.bgDisabled = 1610612736;
        style.textDefault = -1;
        style.textDisabled = -1862270977;
        return style;
    }

//    @Override
//    protected int getLeftAlignedTextOffset() {
//        return super.getLeftAlignedTextOffset() + Minecraft.getInstance().font.lineHeight;
//    }
//
    protected boolean isHovered(int mouseX, int mouseY) {
        return false;
    }

    @Override
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float delta) {
        ((ILeftAlignOffsetAccessor) this).sodiumOptionsAPI$setLeftAlignOffset(20);
        super.render(drawContext, mouseX, mouseY, delta);

        var dim = ((FlatButtonWidgetAccessor)this).getDim();
        //var extraHeight = logoTexture.getPath().equals("logo/sodium") ? 0 : 4;
        //drawContext.fillGradient(dim.x(), dim.y() + 3, dim.x() + dim.width(), dim.y() + dim.height(), ColorARGB.pack(0, 0, 0, 0), ColorARGB.pack(0, 0, 0, 140));
        //drawContext.fill(dim.x(), dim.y() + extraHeight, dim.x() + dim.width(), dim.y() + dim.height(), ColorARGB.pack(0, 0, 0, 140));

        ResourceLocation icon = Objects.requireNonNullElse(this.logoTexture, FALLBACK_LOCATION);
        int fontHeight = Minecraft.getInstance().font.lineHeight;
        int imgY = ((FlatButtonWidgetAccessor)this).getDim().getCenterY() - (fontHeight / 2) ;
        drawContext.blit( icon, ((FlatButtonWidgetAccessor)this).getDim().x() + 5, imgY, 0.0f, 0.0f, fontHeight, fontHeight, fontHeight, fontHeight);
    }
}
