package toni.lib;

import net.minecraft.client.Minecraft;
import toni.lib.platform.Platform;
import toni.lib.playtest.PlaytestChecks;
import toni.lib.selftest.SelfTest;

/** Client-only setup, called by each loader's client entry after {@link TxniLib#init}. Never runs on a dedicated server. */
public final class TxniLibClient {
    private TxniLibClient() {
    }

    public static void init() {
        // Checks a playtest script can run with `java <name>` (dev/playtest/README.md). Registering is free; they only
        // run during a playtest. They use the library the way a mod built on it does (selftest/SelfTest).
        PlaytestChecks.register("mod_loaded", () -> PlaytestChecks.result(Platform.get() != null,
            "platform " + (Platform.get() == null ? "missing" : Platform.get().loader())));
        if (SelfTest.ENABLED) {
            SelfTest.initClient();
            PlaytestChecks.registerWithArgument("ping_send", arg -> {
                int value = Integer.parseInt(arg.trim());
                var server = Minecraft.getInstance().getSingleplayerServer();
                if (server == null) return PlaytestChecks.result(false, "no integrated server");
                server.execute(() -> new SelfTest.Ping(value).sendToAll(server));
                return PlaytestChecks.result(true, "sent " + value);
            });
            PlaytestChecks.registerWithArgument("ping_received", arg -> PlaytestChecks.result(
                SelfTest.lastPing == Integer.parseInt(arg.trim()), "last ping " + SelfTest.lastPing));
            PlaytestChecks.register("config_spec", () -> {
                try {
                    return PlaytestChecks.result(true, SelfTest.buildConfig());
                } catch (Throwable t) {
                    return PlaytestChecks.result(false, t.toString());
                }
            });
            PlaytestChecks.register("fade_alpha", () -> {
                int start = SelfTest.fadeAlpha(0f), half = SelfTest.fadeAlpha(0.5f), end = SelfTest.fadeAlpha(2f);
                return PlaytestChecks.result(start <= 10 && half > 100 && half < 160 && end == 255,
                    "alpha " + start + " / " + half + " / " + end);
            });
            PlaytestChecks.register("resource", () -> PlaytestChecks.result(
                "txnilib:selftest minecraft:stone".equals(SelfTest.resource()), SelfTest.resource()));
        }
        TxniLib.LOG.info("{} client ready", TxniLib.NAME);
    }
}
