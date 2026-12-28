package toni.sodiumoptionsapi.mixin.sodium;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.List;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import toni.sodiumoptionsapi.SodiumOptionsAPI;
import toni.sodiumoptionsapi.api.OptionIdentifier;
import toni.sodiumoptionsapi.api.OptionPageConstruction;
import toni.sodiumoptionsapi.impl.legacy.OldOptions;
import toni.sodiumoptionsapi.util.IOptionGroupIdAccessor;
import toni.sodiumoptionsapi.util.OptionIdGenerator;
import toni.sodiumoptionsapi.util.Texts;

@Mixin(value = OptionPage.class, remap = false)
public class OptionPageMixin implements IOptionGroupIdAccessor {
    @Unique
//? fabric {
    private static final OptionIdentifier<Void> sodiumOptionsAPI$DEFAULT_ID = OptionIdentifier.create( "sodium" , "empty");
//?}
//? forge {
    /*private static final OptionIdentifier<Void> sodiumOptionsAPI$DEFAULT_ID = OptionIdentifier.create( "embeddium" , "empty");
*///?}

    @Unique
    private OptionIdentifier<Void> sodiumOptionsAPI$id;

    @Mutable
    @Shadow @Final private ImmutableList<OptionGroup> groups;
    @Mutable
    @Shadow @Final private ImmutableList<Option<?>> options;

    // Embeddium 1.16.5 has two constructors, and one calls the other
    @Inject(method = "<init>*", at = @At("RETURN"))
    private void sodium_options_api$onInit(CallbackInfo ci) {
        if (sodiumOptionsAPI$id != null) return;
        Component name = OldOptions.name((OptionPage) (Object) this);
        sodiumOptionsAPI$id = sodiumOptionsAPI$tryMakeId(name);

        List<OptionGroup> extraGroups = new ArrayList<>();
        OptionPageConstruction.EVENT.invoker().onPageConstruction(sodiumOptionsAPI$id, name, extraGroups);
        if (extraGroups.isEmpty()) return;
        this.groups = ImmutableList.<OptionGroup>builder().addAll(this.groups).addAll(extraGroups).build();
        // what the old screens apply and undo
        ImmutableList.Builder<Option<?>> all = ImmutableList.builder();
        for (OptionGroup group : this.groups) all.addAll(group.getOptions());
        this.options = all.build();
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
        OptionIdentifier<Void> id = OptionIdGenerator.generateId(Texts.keyOrText(name));
        if(id != null) {
            SodiumOptionsAPI.LOGGER.debug("Guessed ID for legacy OptionPage: '{}': {}", name.getString(), id);
            return id;
        } else {
            SodiumOptionsAPI.LOGGER.warn("Id must be specified in OptionPage: '{}'", name.getString());
            return sodiumOptionsAPI$DEFAULT_ID;
        }
    }
}
