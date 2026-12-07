package toni.lib.selftest;

import net.minecraft.network.FriendlyByteBuf;
import toni.lib.TxniLib;
import toni.lib.animation.AnimationTimeline;
import toni.lib.animation.Binding;
import toni.lib.animation.easing.EasingType;
import toni.lib.config.ConfigBase;
import toni.lib.networking.ToniPacket;
import toni.lib.utils.PlatformUtils;
import toni.lib.utils.VersionUtils;

import java.util.List;

//? if >=1.21 {
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.common.ModConfigSpec;
//?} else {
/*import toni.lib.networking.codecs.StreamCodec;
import net.minecraftforge.common.ForgeConfigSpec;
*///?}

/**
 * TxniLib using its own API the way a mod built on it does, so the playtests have something to check. Only switched
 * on inside a playtest run (dev/playtest): in normal play nothing here is registered or loaded.
 */
public final class SelfTest {
    public static final boolean ENABLED = System.getProperty(TxniLib.MOD_ID + ".playtest.pidfile") != null
        || System.getProperty(TxniLib.MOD_ID + ".playtest.out") != null;

    /** The value of the last ping the client received, or -1. */
    public static volatile int lastPing = -1;

    private SelfTest() {
    }

    /** Both sides, at mod init. */
    public static void init() {
        new Ping(0).registerType();
        TxniLib.LOG.info("[selftest] ping packet registered, fabric={} forge={} neo={} dedicated={}", PlatformUtils.isFabric(),
            PlatformUtils.isForge(), PlatformUtils.isNeo(), PlatformUtils.isDedicatedServer());
    }

    /** Client only, at client init. */
    public static void initClient() {
        new Ping(0).registerClientHandler((packet, player) -> {
            if (player != null) lastPing = packet.value;
        });
    }

    public static final class Ping extends ToniPacket<Ping> {
        public static final StreamCodec<FriendlyByteBuf, Ping> PING_CODEC =
            StreamCodec.of((buf, packet) -> buf.writeVarInt(packet.value), buf -> new Ping(buf.readVarInt()));

        public final int value;

        public Ping(int value) {
            super(TxniLib.MOD_ID, "selftest_ping", PING_CODEC);
            this.value = value;
        }
    }

    /** A config with one value of every kind, built into a spec the way a mod does before registering it. */
    public static final class TestConfig extends ConfigBase {
        public final ConfigGroup general = group(0, "general", "General settings");
        public final ConfigBool flag = b(true, "flag", "A flag");
        public final ConfigInt number = i(3, 0, 10, "number", "A number");
        public final ConfigFloat ratio = f(0.5f, 0f, 1f, "ratio", "A ratio");
        public final ConfigEnum<EasingType> easing = e(EasingType.EaseOutSine, "easing", "An enum");
        public final ConfigString name = s("txni", "name", "A string");
        public final ConfigStringList names = list(List.of("a", "b"), "names", "A list");

        @Override
        public String getName() {
            return "selftest";
        }
    }

    /** Builds the test config's spec; returns a description of the result. Throws if the config classes are missing. */
    public static String buildConfig() {
        TestConfig config = new TestConfig();
        //? if >=1.21 {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        //?} else {
        /*ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        *///?}
        config.registerAll(builder);
        config.specification = builder.build();
        return config.specification.getClass().getName();
    }

    /** A timeline that fades in over the first second: returns the alpha (0-255) at the given time. */
    public static int fadeAlpha(float time) {
        AnimationTimeline timeline = AnimationTimeline.builder(2f).fadein(1f, EasingType.Linear)
            .transition(Binding.Size, 0f, 2f, 1f, 2f, EasingType.Linear);
        timeline.advancePlayhead(time);
        return timeline.getColor() >>> 24;
    }

    public static String resource() {
        return VersionUtils.resource(TxniLib.MOD_ID, "selftest").toString() + " " + VersionUtils.resource("minecraft:stone");
    }
}
