package toni.lib;

import toni.lib.platform.Platform;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Common entry point. Every loader's entry class (platform/<loader>) calls {@link #init} first, on the client and on
 * a dedicated server. TxniLib is a library: it does nothing by itself, other mods call into the packages next to
 * this class (utils, config, networking, animation, modifiers).
 */
public final class TxniLib {
    public static final String MOD_ID = "txnilib";
    public static final String NAME = "TxniLib";
    public static final Logger LOG = LogManager.getLogger(NAME);

    // the names TxniLib 1.x had, which mods built on it use
    public static final String ID = MOD_ID;
    public static final String MODNAME = NAME;
    public static final Logger LOGGER = LOG;

    private TxniLib() {
    }

    public static void init(Platform platform) {
        Platform.set(platform);
        playtestHook("init");
        LOG.info("{} loaded on {}", NAME, platform.loader());
    }

    /**
     * Playtest runs only (dev/playtest): calls the playtest source set's {@code SelfTest}, which has to register its
     * packet while the mod loads. That class is never part of the release jar.
     */
    static void playtestHook(String method) {
        if (System.getProperty("comparator.playtest.mod") == null) return;
        try {
            Class.forName("toni.lib.playtest.SelfTest").getMethod(method).invoke(null);
        } catch (ClassNotFoundException ignored) {
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
