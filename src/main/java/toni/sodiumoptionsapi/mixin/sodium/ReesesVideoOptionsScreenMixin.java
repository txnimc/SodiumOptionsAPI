package toni.sodiumoptionsapi.mixin.sodium;

import com.google.common.collect.Multimap;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import net.caffeinemc.mods.sodium.api.util.ColorARGB;
import net.minecraft.client.Minecraft;
import toni.sodiumoptionsapi.legacy.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.SimpleTexture;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.gui.SodiumOptionsTabFrame;
import toni.sodiumoptionsapi.util.IOptionGroupIdAccessor;
import toni.sodiumoptionsapi.util.PlatformUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Stream;

//? fabric {
import me.flashyreese.mods.reeses_sodium_options.client.gui.SodiumVideoOptionsScreen;
import me.flashyreese.mods.reeses_sodium_options.client.gui.frame.AbstractFrame;
import me.flashyreese.mods.reeses_sodium_options.client.gui.frame.BasicFrame;
import me.flashyreese.mods.reeses_sodium_options.client.gui.frame.components.SearchTextFieldComponent;
import me.flashyreese.mods.reeses_sodium_options.client.gui.frame.tab.Tab;
import me.flashyreese.mods.reeses_sodium_options.compat.IrisCompat;
//?}
//? forge {
/*import org.embeddedt.embeddium.client.gui.options.OptionIdentifier;
import org.embeddedt.embeddium.gui.EmbeddiumVideoOptionsScreen;
import org.embeddedt.embeddium.gui.frame.AbstractFrame;
import org.embeddedt.embeddium.gui.frame.BasicFrame;
import org.embeddedt.embeddium.gui.frame.components.SearchTextFieldComponent;
import org.embeddedt.embeddium.gui.frame.tab.Tab;
import org.embeddedt.embeddium.render.ShaderModBridge;
*///?}

import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.widgets.AbstractWidget;
import me.jellysquid.mods.sodium.client.util.Dim2i;

//? fabric {
@Mixin( SodiumVideoOptionsScreen.class  )
//?}
//? forge {
/*@Mixin( EmbeddiumVideoOptionsScreen.class  )
*///?}
public class ReesesVideoOptionsScreenMixin  {

//? fabric {
    @Shadow @Final private static AtomicReference<Integer> tabFrameScrollBarOffset;
    @Shadow @Final private static AtomicReference<Integer> optionPageScrollBarOffset;
//?}
//? forge {
    /*@Shadow @Final private AtomicReference<Integer> tabFrameScrollBarOffset;
    @Shadow @Final private AtomicReference<Integer> optionPageScrollBarOffset;
*///?}

    @Shadow @Final private List<OptionPage> pages;
    @Shadow private SearchTextFieldComponent searchTextField;
    @Shadow @Final private static AtomicReference<Component> tabFrameSelectedTab;

    @Unique
    private static final ResourceLocation LOGO_LOCATION =  new ResourceLocation  ("sodium_options_api", "textures/sodium_options_api/gui/logo_transparent.png");

    @Unique
    private Dim2i sodiumOptionsAPI$logoDim;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void inject$registerTextures(Screen prev, List pages, CallbackInfo ci) {

        Minecraft.getInstance().getTextureManager().register(LOGO_LOCATION, new SimpleTexture(LOGO_LOCATION));

    }

    @Inject(method = "parentFrameBuilder", at = @At(value = "RETURN"), remap = false)
    private void setLogoDim(CallbackInfoReturnable<BasicFrame.Builder> cir, @Local(ordinal = 1) Dim2i tabFrameDim) {
        int logoSizeOnScreen = 20;
        this.sodiumOptionsAPI$logoDim = new Dim2i(tabFrameDim.x(), tabFrameDim.getLimitY() + 25 - logoSizeOnScreen, logoSizeOnScreen, logoSizeOnScreen);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void onRender(GuiGraphics gfx, int mouseX, int mouseY, float delta, CallbackInfo ci) {

//? fabric {
        //System.out.println("onreounder");
        var ths = ( SodiumVideoOptionsScreen ) (Object) this;

        var color = ColorARGB.pack(115,197,95);
        //ths.renderBackground(gfx, mouseX, mouseY, delta);

        gfx.setColor((float) ColorARGB.unpackRed(color) / 255.0F, (float)ColorARGB.unpackGreen(color) / 255.0F, (float)ColorARGB.unpackBlue(color) / 255.0F, 0.8F);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(770, 1);

        gfx.blit(LOGO_LOCATION, this.sodiumOptionsAPI$logoDim.x(), this.sodiumOptionsAPI$logoDim.y(), this.sodiumOptionsAPI$logoDim.width(), this.sodiumOptionsAPI$logoDim.height(), 0.0F, 0.0F, 256, 256, 256, 256);

        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();

        gfx.setColor(1.0F, 1.0F, 1.0F, 1.0F);

//?}
    }

//? fabric {
    @Redirect(method = "parentBasicFrameBuilder", at = @At(value = "INVOKE", ordinal =  2 , target = "Lme/flashyreese/mods/reeses_sodium_options/client/gui/frame/BasicFrame$Builder;addChild(Ljava/util/function/Function;)Lme/flashyreese/mods/reeses_sodium_options/client/gui/frame/BasicFrame$Builder;"), remap = false)
//?}
//? forge {
    /*@Redirect(method = "parentBasicFrameBuilder", at = @At(value = "INVOKE", ordinal = 2, target = "Lorg/embeddedt/embeddium/gui/frame/BasicFrame$Builder;addChild(Ljava/util/function/Function;)Lorg/embeddedt/embeddium/gui/frame/BasicFrame$Builder;"), remap = false)
*///?}

    private BasicFrame.Builder tabFrameBuilder(BasicFrame.Builder instance, Function<Dim2i, AbstractWidget> function, @Local(ordinal = 1, argsOnly = true) Dim2i tabFrameDim) {
        instance.addChild((parentDim) -> SodiumOptionsTabFrame.createBuilder()
                .setDimension(tabFrameDim)
                .shouldRenderOutline(false)
                .setTabSectionScrollBarOffset(tabFrameScrollBarOffset)
                .setTabSectionSelectedTab(tabFrameSelectedTab)
                .addTabs(tabs -> this.pages
                        .stream()
                        .filter(this::sodiumOptionsAPI$isSodiumTab)
//? fabric {
                        .forEach(page -> tabs.put(((IOptionGroupIdAccessor)page).sodiumOptionsAPI$getId().getModId(),  Tab.createBuilder() .from(page,  optionPageScrollBarOffset)))                )
//?}
//? forge {
                        /*.forEach(page -> tabs.put(((IOptionGroupIdAccessor)page).sodiumOptionsAPI$getId().getModId(),  Tab.createBuilder() .from(page,  (option) -> true,  optionPageScrollBarOffset)))                )
*///?}
                .addTabs(this::sodiumOptionsAPI$createShaderPackButton)
                .addTabs(tabs -> this.pages
                        .stream()
                        .filter((tab) -> !sodiumOptionsAPI$isSodiumTab(tab))
//? fabric {
                        .forEach(page -> tabs.put(((IOptionGroupIdAccessor)page).sodiumOptionsAPI$getId().getModId(),  Tab.createBuilder() .from(page,  optionPageScrollBarOffset)))                )
//?}
//? forge {
                        /*.forEach(page -> tabs.put(((IOptionGroupIdAccessor)page).sodiumOptionsAPI$getId().getModId(),  Tab.createBuilder() .from(page,  (option) -> true,  optionPageScrollBarOffset)))                )
*///?}
                .onSetTab(() -> {
                    optionPageScrollBarOffset.set(0);
                })
                .build());

        return instance;
    }

    @Unique
    private boolean sodiumOptionsAPI$isSodiumTab(OptionPage optionPage) {
        if (optionPage.getName().getString().equals("Shader Packs...") || optionPage.getName().getString().equals("Oculus"))
            return false;

        return Objects.equals(((IOptionGroupIdAccessor) optionPage).sodiumOptionsAPI$getId().getModId(), "sodium") || Objects.equals(((IOptionGroupIdAccessor) optionPage).sodiumOptionsAPI$getId().getModId(), "embeddium");
    }

    @Unique
    private void sodiumOptionsAPI$createShaderPackButton(Multimap<String, Tab<?>> tabs) {

//? fabric {
        var iris = IrisCompat.isIrisPresent();
//?}
//? forge {
        /*var iris = ShaderModBridge.isShaderModPresent();
*///?}

        if (iris) {
            String shaderModId = (String) Stream.of("oculus", "iris").filter(PlatformUtil::modPresent).findFirst().orElse("iris");

                var builder = Tab.createBuilder()
                        .setTitle(Component.translatable("options.iris.shaderPackSelection"))
//? fabric {
                        .setFrameFunction(this::sodiumOptionsAPI$getFrame);
//?}
//? forge {
                        /*.setFrameFunction(this::sodiumOptionsAPI$getFrame)
                        .setId(OptionIdentifier.create("iris", "shader_packs"))
                        .setOnSelectFunction(() -> {
                            if(ShaderModBridge.openShaderScreen((Screen) (Object) this) instanceof Screen screen) {
                                ((Screen) (Object) this).getMinecraft().setScreen(screen);
                            }
                            return false;
                        });
*///?}

            tabs.put(shaderModId, builder.build());
        }

    }

    @Unique
    private <T extends AbstractFrame> T sodiumOptionsAPI$getFrame(Dim2i dim) {
        return (T) new BasicFrame(dim, false, new ArrayList());
    }
//
//    private boolean canShowPage(OptionPage page) {
//        if(page.getGroups().isEmpty()) {
//            return false;
//        }
//
//        // Check if any options on this page are visible
//        var predicate = searchTextField.isActive();
//
//        for(OptionGroup group : page.getGroups()) {
//            for(Option<?> option : group.getOptions()) {
//                if(predicate.test(option)) {
//                    return true;
//                }
//            }
//        }
//
//        return false;
//    }
}
