package toni.lib.playtest;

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

import toni.lib.networking.codecs.StreamCodec;

/**
 * TxniLib using its own API the way a mod built on it does, so the playtests have something to check. Lives in the
 * playtest source set: {@code TxniLib.playtestHook} calls it in playtest runs, the release jar does not have it.
 */
public final class SelfTest {
    /** The value of the last ping the client received, or -1. */
    public static volatile int lastPing = -1;

    /** The value of the last pong the server received from a client, or -1. */
    public static volatile int lastPong = -1;

    private SelfTest() {
    }

    /** Both sides, at mod init. */
    public static void init() {
        new Ping(0).registerType();
        new Pong(0).registerServerType();
        new Pong(0).registerServerHandler((packet, player) -> lastPong = packet.value);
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

    /** Client to server. */
    public static final class Pong extends ToniPacket<Pong> {
        public static final StreamCodec<FriendlyByteBuf, Pong> PONG_CODEC =
            StreamCodec.of((buf, packet) -> buf.writeVarInt(packet.value), buf -> new Pong(buf.readVarInt()));

        public final int value;

        public Pong(int value) {
            super(TxniLib.MOD_ID, "selftest_pong", PONG_CODEC);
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

    /**
     * Loads the test config from a file of its own in the config folder, changes a value, saves, and loads it again
     * the way a mod does when the game starts; returns a description. Throws when something is off.
     */
    public static String buildConfig() throws java.io.IOException {
        java.nio.file.Path file = PlatformUtils.configDir().resolve("txnilib-selftest.toml");
        java.nio.file.Files.deleteIfExists(file);
        TestConfig config = ConfigBase.load(file, TestConfig::new);
        if (config.number.get() != 3 || !config.flag.get()) throw new IllegalStateException("defaults not set");
        config.number.set(7);
        config.easing.set(EasingType.Linear);
        config.save();
        TestConfig again = ConfigBase.load(file, TestConfig::new);
        String text = java.nio.file.Files.readString(file);
        java.nio.file.Files.writeString(file, "[general]\n\tnumber = 99\n\tratio = 1\n\teasing = \"linear\" # a comment\n"
            + "\tname = 'x # \\u'\n\tnames = [\"one\",\n\t\t\"two\"]\n");
        TestConfig edited = ConfigBase.load(file, TestConfig::new);
        String corrected = java.nio.file.Files.readString(file);
        if (edited.number.get() != 3 || edited.ratio.getF() != 1f || edited.easing.get() != EasingType.Linear || !edited.names.get().equals(List.of("one", "two"))
            || !corrected.contains("number = 3") || !corrected.contains("flag = true"))
            throw new IllegalStateException("a file edited by hand is not read or corrected: " + corrected);
        java.nio.file.Files.deleteIfExists(file);
        if (again.number.get() != 7 || again.easing.get() != EasingType.Linear || !again.names.get().equals(List.of("a", "b")))
            throw new IllegalStateException("values not read back: " + text);
        if (!text.contains("[general]")) throw new IllegalStateException("no [general] table: " + text);
        return "saved and read back " + file.getFileName() + " (" + text.length() + " chars)";
    }

    /** A timeline that fades in over the first second: returns the alpha (0-255) at the given time. */
    public static int fadeAlpha(float time) {
        AnimationTimeline timeline = AnimationTimeline.builder(2f).fadein(1f, EasingType.Linear)
            .transition(Binding.Size, 0f, 2f, 1f, 2f, EasingType.Linear);
        timeline.advancePlayhead(time);
        return timeline.getColor() >>> 24;
    }

    /** A timeline sent through a buffer, as Immersive Messages does: the state after it, or null when the copy differs. */
    public static String timelineCopy() {
        AnimationTimeline timeline = AnimationTimeline.builder(4f).fadein(1f).fadeout(1f).transition(Binding.Size, 0.5f, 1.5f, 1f, 2f, EasingType.EaseInCubic).waveEffect().withColor(255, 10, 20, 30);
        timeline.advancePlayhead(0.55f);
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        timeline.encode(buf);
        AnimationTimeline copy = AnimationTimeline.decode(buf);
        String a = state(timeline), b = state(copy);
        return a.equals(b) && buf.readableBytes() == 0 ? a : null;
    }

    private static String state(AnimationTimeline timeline) {
        toni.lib.animation.AnimationKeyframe key = timeline.getKeyframe();
        return key.alpha + " " + key.size + " " + key.rotZ + " " + Integer.toHexString(timeline.getColor());
    }

    /** Puts a modifier on an attribute and takes it off again: its UUID, or null when that did not work. */
    public static String modifier(net.minecraft.world.entity.ai.attributes.AttributeInstance attribute) {
        toni.lib.modifiers.ModifierDefinition modifier = new toni.lib.modifiers.ModifierDefinition(TxniLib.MOD_ID, "selftest");
        double before = attribute.getValue();
        modifier.addPermanentModifier(attribute, 2);
        String id = attribute.getModifiers().stream().filter(m -> m.getName().equals("selftest")).map(m -> m.getId().toString()).findFirst().orElse(null);
        double with = attribute.getValue();
        modifier.removeModifier(attribute);
        return with == before + 2 && attribute.getValue() == before ? id : null;
    }

    public static String resource() {
        return VersionUtils.resource(TxniLib.MOD_ID, "selftest").toString() + " " + VersionUtils.resource("minecraft:stone");
    }
}
