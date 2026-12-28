package toni.lib.playtest;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import toni.lib.animation.AnimationTimeline;
import toni.lib.animation.PoseUtils;
import toni.lib.legacy.GuiGraphics;

/** Labelled boxes, each moved by one of PoseUtils' methods (playtest runs only). */
public final class PoseScreen extends Screen {
    private static final int W = 90, H = 24;

    public PoseScreen() {
        super(Component.literal("poses"));
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
        GuiGraphics graphics = new GuiGraphics(pose);
        graphics.fill(0, 0, width, height, 0xff202830);
        box(graphics, "plain", 10, 20, g -> { });
        box(graphics, "Z 30", 110, 20, g -> PoseUtils.applyZRotation(g, 1f, W, H, 30f));
        box(graphics, "Y 60", 210, 20, g -> PoseUtils.applyYRotation(g, 1f, W, H, 60f));
        box(graphics, "X 60", 310, 20, g -> PoseUtils.applyXRotation(g, 1f, W, H, 60f));
        // what a timeline does with an object: centered, 1.5 times as big, tilted
        box(graphics, "timeline", 0, 0, g -> AnimationTimeline.builder(1f).withSize(1.5f).withZRotation(-10f).applyPose(g, W, H));
    }

    private void box(GuiGraphics graphics, String text, int x, int y, Consumer<GuiGraphics> transform) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 100);
        transform.accept(graphics);
        graphics.fill(0, 0, W, H, 0xff3070c0);
        graphics.renderOutline(0, 0, W, H, 0xffffffff);
        graphics.drawString(font, text, 6, 8, 0xffffff);
        graphics.pose().popPose();
    }
}
