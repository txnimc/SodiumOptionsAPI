package toni.sodiumoptionsapi.mixin.sodium;

import com.google.common.collect.ImmutableList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.api.OptionIdentifier;
import toni.sodiumoptionsapi.api.OptionPageConstruction;
import toni.sodiumoptionsapi.util.IOptionGroupIdAccessor;
import toni.sodiumoptionsapi.util.OptionIdGenerator;

import java.util.ArrayList;
import java.util.List;

import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;

@Mixin(OptionPage.class)
public class OptionPageMixin implements IOptionGroupIdAccessor {
    @Unique
//? fabric {
    private static final OptionIdentifier<Void> sodiumOptionsAPI$DEFAULT_ID = OptionIdentifier.create( "sodium" , "empty");
//?}
//? forge {
/*    private static final OptionIdentifier<Void> sodiumOptionsAPI$DEFAULT_ID = OptionIdentifier.create( "embeddium" , "empty");
*///?}

    @Unique
    private OptionIdentifier<Void> sodiumOptionsAPI$id;

    @Mutable
    @Shadow @Final private ImmutableList<OptionGroup> groups;
    @Shadow @Final private Component name;

//? fabric {
    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableList;builder()Lcom/google/common/collect/ImmutableList$Builder;"))
    public void onInit(Component name, ImmutableList<OptionGroup> groups, CallbackInfo ci) {
        this.groups = sodiumOptionsAPI$collectExtraGroups(groups);
//?}
//? forge {
/*    @Inject(method = "<init>(Lorg/embeddedt/embeddium/client/gui/options/OptionIdentifier;Lnet/minecraft/network/chat/Component;Lcom/google/common/collect/ImmutableList;)V", at = @At(value = "RETURN"))
    public void onInit(org.embeddedt.embeddium.client.gui.options.OptionIdentifier id, Component name, ImmutableList groups, CallbackInfo ci) {
        // Embeddium's own pages, and those of mods that use its API, come with an id
        if (id != null && !id.equals(OptionPage.DEFAULT_ID)) {
            sodiumOptionsAPI$id = OptionIdentifier.create(id.getModId(), id.getPath());
            return;
        }
*///?}
        sodiumOptionsAPI$id = sodiumOptionsAPI$tryMakeId(name);
    }

    @Unique
    private ImmutableList<OptionGroup> sodiumOptionsAPI$collectExtraGroups(ImmutableList<OptionGroup> groups) {
        List<OptionGroup> extraGroups = new ArrayList<>();
        OptionPageConstruction.EVENT.invoker().onPageConstruction(this.sodiumOptionsAPI$id, this.name, extraGroups);

        return extraGroups.isEmpty() ? groups : ImmutableList.<OptionGroup>builder().addAll(groups).addAll(extraGroups).build();
    }

    @Override
    public OptionIdentifier<Void> sodiumOptionsAPI$getId() {
        if (sodiumOptionsAPI$id == null)
            return sodiumOptionsAPI$DEFAULT_ID;

        return sodiumOptionsAPI$id;
    }
    @Override
    public void sodiumOptionsAPI$setId(OptionIdentifier<Void> id) {
        sodiumOptionsAPI$id = id;
    }

    @Override
    public void sodiumOptionsAPI$setId(ResourceLocation id) {
        sodiumOptionsAPI$id = OptionIdentifier.create(id);
    }

    @Unique
    private static OptionIdentifier<Void> sodiumOptionsAPI$tryMakeId(Component name) {
        OptionIdentifier<Void> id;
        if(name.getContents() instanceof TranslatableContents translatableContents) {
            String key = translatableContents.getKey();
            if(name.getSiblings().isEmpty()) {
                // Detect our own tabs
                id = OptionIdGenerator.generateId(key);
            } else {
                id = OptionIdGenerator.generateId(key);
            }
        } else {
            id = OptionIdGenerator.generateId(name.getString());
        }
        if(id != null) {
            SodiumOptionsAPI.LOGGER.debug("Guessed ID for legacy OptionPage: '{}': {}", name.getString(), id);
            return id;
        } else {
            SodiumOptionsAPI.LOGGER.warn("Id must be specified in OptionPage: '{}'", name.getString());
            return sodiumOptionsAPI$DEFAULT_ID;
        }
    }
}
