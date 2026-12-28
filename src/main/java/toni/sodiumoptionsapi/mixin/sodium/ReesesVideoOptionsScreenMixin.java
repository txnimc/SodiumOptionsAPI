package toni.sodiumoptionsapi.mixin.sodium;

//? fabric {
import com.google.common.collect.Multimap;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Stream;
import me.flashyreese.mods.reeses_sodium_options.client.gui.SodiumVideoOptionsScreen;
import me.flashyreese.mods.reeses_sodium_options.client.gui.frame.AbstractFrame;
import me.flashyreese.mods.reeses_sodium_options.client.gui.frame.BasicFrame;
import me.flashyreese.mods.reeses_sodium_options.client.gui.frame.tab.Tab;
import me.flashyreese.mods.reeses_sodium_options.compat.IrisCompat;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.widgets.AbstractWidget;
import me.jellysquid.mods.sodium.client.util.Dim2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import toni.sodiumoptionsapi.gui.SodiumOptionsTabFrame;
import toni.sodiumoptionsapi.impl.legacy.OldOptions;
import toni.sodiumoptionsapi.legacy.GuiGraphics;
import toni.sodiumoptionsapi.util.IOptionGroupIdAccessor;
import toni.sodiumoptionsapi.util.PlatformUtil;

/** Reese's Sodium Options with the pages listed by mod (shown with new_settings_screen=false). */
@Mixin(SodiumVideoOptionsScreen.class)
public class ReesesVideoOptionsScreenMixin {
    @Shadow(remap = false) @Final private static AtomicReference<Integer> tabFrameScrollBarOffset;
    @Shadow(remap = false) @Final private static AtomicReference<Integer> optionPageScrollBarOffset;
    // holds a Component, on 1.16.5 a String
    @Shadow(remap = false) @Final private static AtomicReference<Object> tabFrameSelectedTab;
    @Shadow(remap = false) @Final private List<OptionPage> pages;

    @Unique
    private static final ResourceLocation LOGO_LOCATION = new ResourceLocation("sodium_options_api", "textures/sodium_options_api/gui/logo_transparent.png");

    @Unique
    private Dim2i sodiumOptionsAPI$logoDim;

    @Inject(method = "render", at = @At("RETURN"))
    private void sodium_options_api$drawLogo(PoseStack pose, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Dim2i dim = this.sodiumOptionsAPI$logoDim;
        if (dim == null) return;
        GuiGraphics gfx = new GuiGraphics(pose);
        gfx.setColor(115 / 255.0F, 197 / 255.0F, 95 / 255.0F, 0.8F);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(770, 1);

        gfx.blit(LOGO_LOCATION, dim.x(), dim.y(), dim.width(), dim.height(), 0.0F, 0.0F, 256, 256, 256, 256);

        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();

        gfx.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    // the child that is the frame with the tabs
    //? if >=1.19 {
    @Redirect(method = "parentBasicFrameBuilder", at = @At(value = "INVOKE", ordinal = 5, target = "Lme/flashyreese/mods/reeses_sodium_options/client/gui/frame/BasicFrame$Builder;addChild(Ljava/util/function/Function;)Lme/flashyreese/mods/reeses_sodium_options/client/gui/frame/BasicFrame$Builder;"), remap = false)
    //?} else {
    /*@Redirect(method = "parentBasicFrameBuilder", at = @At(value = "INVOKE", ordinal = 2, target = "Lme/flashyreese/mods/reeses_sodium_options/client/gui/frame/BasicFrame$Builder;addChild(Ljava/util/function/Function;)Lme/flashyreese/mods/reeses_sodium_options/client/gui/frame/BasicFrame$Builder;"), remap = false)
    *///?}
    private BasicFrame.Builder sodium_options_api$tabFrame(BasicFrame.Builder instance, Function<Dim2i, AbstractWidget> function, Dim2i parentFrameDim, Dim2i tabFrameDim) {
        this.sodiumOptionsAPI$logoDim = new Dim2i(tabFrameDim.x(), tabFrameDim.getLimitY() + 5, 20, 20);
        return instance.addChild(parentDim -> SodiumOptionsTabFrame.createBuilder()
            .setDimension(tabFrameDim)
            .shouldRenderOutline(false)
            .setTabSectionScrollBarOffset(tabFrameScrollBarOffset)
            .setTabSectionSelectedTab(tabFrameSelectedTab)
            .addTabs(tabs -> this.pages.stream().filter(this::sodiumOptionsAPI$isSodiumTab).forEach(page -> sodiumOptionsAPI$addTab(tabs, page)))
            .addTabs(this::sodiumOptionsAPI$createShaderPackButton)
            .addTabs(tabs -> this.pages.stream().filter(page -> !sodiumOptionsAPI$isSodiumTab(page)).forEach(page -> sodiumOptionsAPI$addTab(tabs, page)))
            .onSetTab(() -> optionPageScrollBarOffset.set(0))
            .build());
    }

    @Unique
    private static String sodiumOptionsAPI$modId(OptionPage page) {
        return ((IOptionGroupIdAccessor) page).sodiumOptionsAPI$getId().getModId();
    }

    @Unique
    private void sodiumOptionsAPI$addTab(Multimap<String, Tab<?>> tabs, OptionPage page) {
        tabs.put(sodiumOptionsAPI$modId(page), Tab.createBuilder().from(page, optionPageScrollBarOffset));
    }

    @Unique
    private boolean sodiumOptionsAPI$isSodiumTab(OptionPage page) {
        if (OldOptions.name(page).getString().equals("Shader Packs...")) return false;
        return Objects.equals(sodiumOptionsAPI$modId(page), "sodium");
    }

    @Unique
    private void sodiumOptionsAPI$createShaderPackButton(Multimap<String, Tab<?>> tabs) {
        if (!IrisCompat.isIrisPresent()) return;
        String shaderModId = Stream.of("oculus", "iris").filter(PlatformUtil::modPresent).findFirst().orElse("iris");
        Tab.Builder<AbstractFrame> builder = new Tab.Builder<>();
        tabs.put(shaderModId, builder
            .setTitle(Component.translatable("options.iris.shaderPackSelection"))
            .setFrameFunction(dim -> new BasicFrame(dim, false, new ArrayList<>()))
            .build());
    }
}
//?}
