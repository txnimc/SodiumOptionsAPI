package toni.sodiumoptionsapi.gui;

//? fabric {
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import me.jellysquid.mods.sodium.client.gui.widgets.AbstractWidget;
import me.jellysquid.mods.sodium.client.util.Dim2i;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.legacy.GuiGraphics;

/** A mod's name and icon in the tab list. Draws itself: the buttons of these Sodium versions have no styles. */
public class TabHeaderWidget extends AbstractWidget {
    private static final ResourceLocation FALLBACK_LOCATION = new ResourceLocation("textures/misc/unknown_pack.png");
    private static final Set<String> erroredLogos = new HashSet<>();

    private final Dim2i dim;
    private final Component label;
    private final Runnable action;
    private final ResourceLocation logoTexture;
    private boolean selected;

    public static MutableComponent getLabel(String modId, boolean underline) {
        // TODO handle long mod names better, this is the only one we know of right now
        String name = modId.equals("sspb") ? "SSPB" : getModName(modId);
        return Component.literal(name).withStyle(s -> underline ? s.applyFormat(net.minecraft.ChatFormatting.UNDERLINE) : s);
    }

    public static String getModName(String modId) {
        return FabricLoader.getInstance().getModContainer(modId).map(container -> container.getMetadata().getName()).orElse(modId);
    }

    public TabHeaderWidget(Dim2i dim, String modId, Runnable action) {
        this.dim = dim;
        this.label = getLabel(modId, false);
        this.action = action;
        this.logoTexture = loadLogo(modId);
    }

    private static ResourceLocation loadLogo(String modId) {
        Optional<Path> logoFile = erroredLogos.contains(modId) ? Optional.empty()
            : FabricLoader.getInstance().getModContainer(modId).flatMap(c -> c.getMetadata().getIconPath(32).flatMap(c::findPath));
        if (logoFile.isEmpty()) return FALLBACK_LOCATION;
        try (InputStream is = Files.newInputStream(logoFile.get())) {
            NativeImage logo = NativeImage.read(is);
            if (logo.getWidth() != logo.getHeight()) {
                logo.close();
                throw new IOException("Logo " + logoFile.get() + " for " + modId + " is not square");
            }
            ResourceLocation texture = new ResourceLocation("sodium", "logo/" + modId);
            Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(logo));
            return texture;
        } catch (IOException e) {
            erroredLogos.add(modId);
            SodiumOptionsAPI.LOGGER.error("Exception reading logo for " + modId, e);
            return FALLBACK_LOCATION;
        }
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
        GuiGraphics g = new GuiGraphics(pose);
        g.fill(dim.x(), dim.y(), dim.getLimitX(), dim.getLimitY(), 0x8C000000);
        g.drawString(font, label, dim.x() + 20, dim.getCenterY() - 4, 0xFFFFFFFF);
        if (selected) g.fill(dim.x(), dim.getLimitY() - 1, dim.getLimitX(), dim.getLimitY(), 0xFF94E4D3);
        int size = font.lineHeight;
        g.blit(logoTexture, dim.x() + 5, dim.getCenterY() - size / 2, 0.0f, 0.0f, size, size, size, size);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !dim.containsCursor(mouseX, mouseY)) return false;
        action.run();
        playClickSound();
        return true;
    }
}
//?}
