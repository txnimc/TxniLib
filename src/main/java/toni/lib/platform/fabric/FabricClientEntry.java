package toni.lib.platform.fabric;

//? fabric {
import toni.lib.TxniLibClient;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TxniLibClient.init();
    }
}
//?}
