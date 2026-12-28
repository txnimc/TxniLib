package toni.lib.playtest;

import toni.lib.*;
import net.minecraft.client.Minecraft;
import toni.lib.platform.Platform;
import ol1v3.comparator.api.CheckSet;

/** TxniLib's playtest checks (`java <name>` in dev/playtest scripts). Only part of dev runs, never of the release jar. */
public final class Checks implements CheckSet {
    private static final String UUID = "a4b25c1f-2672-43fe-b4f4-faaf8ea235ee";

    @Override
    public void register() {
            ol1v3.comparator.api.Checks.registerWithArgument("ping_send", arg -> {
                int value = Integer.parseInt(arg.trim());
                var server = Minecraft.getInstance().getSingleplayerServer();
                if (server == null) return ol1v3.comparator.api.Checks.result(false, "no integrated server");
                server.execute(() -> new SelfTest.Ping(value).sendToAll(server));
                return ol1v3.comparator.api.Checks.result(true, "sent " + value);
            });
            ol1v3.comparator.api.Checks.registerWithArgument("ping_received", arg -> ol1v3.comparator.api.Checks.result(
                SelfTest.lastPing == Integer.parseInt(arg.trim()), "last ping " + SelfTest.lastPing));
            ol1v3.comparator.api.Checks.registerWithArgument("pong_send", arg -> {
                SelfTest.Pong pong = new SelfTest.Pong(Integer.parseInt(arg.trim()));
                boolean can = pong.canSendToServer();
                pong.sendToServer();
                return ol1v3.comparator.api.Checks.result(can, can ? "sent " + pong.value : "the server does not take the packet");
            });
            ol1v3.comparator.api.Checks.registerWithArgument("pong_received", arg -> ol1v3.comparator.api.Checks.result(
                SelfTest.lastPong == Integer.parseInt(arg.trim()), "last pong " + SelfTest.lastPong));
            ol1v3.comparator.api.Checks.register("ping_can_send", () -> {
                var server = Minecraft.getInstance().getSingleplayerServer();
                var player = server.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
                boolean can = new SelfTest.Ping(0).canSend(player);
                return ol1v3.comparator.api.Checks.result(can, "server can send to the client: " + can);
            });
            ol1v3.comparator.api.Checks.register("config_spec", () -> {
                try {
                    return ol1v3.comparator.api.Checks.result(true, SelfTest.buildConfig());
                } catch (Throwable t) {
                    return ol1v3.comparator.api.Checks.result(false, t.toString());
                }
            });
            ol1v3.comparator.api.Checks.register("fade_alpha", () -> {
                int start = SelfTest.fadeAlpha(0f), half = SelfTest.fadeAlpha(0.5f), end = SelfTest.fadeAlpha(2f);
                return ol1v3.comparator.api.Checks.result(start <= 10 && half > 100 && half < 160 && end == 255,
                    "alpha " + start + " / " + half + " / " + end);
            });
            ol1v3.comparator.api.Checks.register("timeline_copy", () -> {
                String state = SelfTest.timelineCopy();
                return ol1v3.comparator.api.Checks.result(state != null, "through a buffer: " + state);
            });
            ol1v3.comparator.api.Checks.register("modifier", () -> {
                String id = SelfTest.modifier(Minecraft.getInstance().player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH));
                // the UUID the same modifier gets on 1.20.1
                return ol1v3.comparator.api.Checks.result(UUID.equals(id), "modifier " + id);
            });
            ol1v3.comparator.api.Checks.register("color", () -> {
                int mid = toni.lib.utils.ColorUtils.lerp(0.5f, 0xff000000, 0xffff8040), dark = toni.lib.utils.ColorUtils.scaleRGB(0xffff8040, 0.5f);
                return ol1v3.comparator.api.Checks.result(mid == 0xff7f4020 && dark == 0xff7f4020, Integer.toHexString(mid) + " " + Integer.toHexString(dark));
            });
            ol1v3.comparator.api.Checks.register("pose_screen", () -> {
                Minecraft.getInstance().setScreen(new PoseScreen());
                return ol1v3.comparator.api.Checks.result(true, "opened");
            });
            ol1v3.comparator.api.Checks.register("resource", () -> ol1v3.comparator.api.Checks.result(
                "txnilib:selftest minecraft:stone".equals(SelfTest.resource()), SelfTest.resource()));
    }
}
