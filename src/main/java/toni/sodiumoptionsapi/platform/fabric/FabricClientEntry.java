package toni.sodiumoptionsapi.platform.fabric;

//? fabric {
import toni.sodiumoptionsapi.SodiumOptionsAPIClient;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SodiumOptionsAPIClient.init();
    }
}
//?}
