package toni.lib;

import net.minecraft.client.Minecraft;
import toni.lib.platform.Platform;

/** Client-only setup, called by each loader's client entry after {@link TxniLib#init}. Never runs on a dedicated server. */
public final class TxniLibClient {
    private TxniLibClient() {
    }

    public static void init() {
        TxniLib.playtestHook("initClient");
        TxniLib.LOG.info("{} client ready", TxniLib.NAME);
    }
}
