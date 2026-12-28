package toni.lib.animation;

import toni.lib.legacy.GuiGraphicsExtractor;
import org.joml.Quaternionf;

/**
 * Moves the GUI pose for an animated object. Since 26.1 the GUI pose is 2D ({@code GuiGraphicsExtractor}): rotation
 * around Z is a real rotation, rotation around X / Y is drawn as the flat squash it projects to, and Z positions
 * do nothing. Before 26.1 the class is {@code GuiGraphics} with a 3D pose.
 */
public class PoseUtils {

    public static void applyScale(GuiGraphicsExtractor context, float scale) {
        context.pose().translate(context.guiWidth() / scale, context.guiHeight() / scale,0f);
        context.pose().scale(scale, scale, scale);
        context.pose().translate(context.guiWidth() / (-scale * scale), context.guiHeight() / (-scale * scale),0f);
    }

    public static void applyYRotation(GuiGraphicsExtractor context, float scale, float objectWidth, float objectHeight, float rotY) {
        float d2r = (float) Math.PI / 180;
        var width = objectWidth / 2f;
        var height = objectHeight / 2f;

        var quat = new Quaternionf().rotationXYZ(0 * d2r, rotY * d2r, 0 * d2r);
        context.pose().translate(width, height, 0);
        context.pose().mulPose(quat);
        context.pose().translate(-width, -height, 0);
    }

    public static void applyXRotation(GuiGraphicsExtractor context, float scale, float objectWidth, float objectHeight, float rotX) {
        float d2r = (float) Math.PI / 180;
        var width = objectWidth / 2f;
        var height = objectHeight / 2f;

        var quat = new Quaternionf().rotationXYZ(rotX * d2r, d2r, 0 * d2r);
        context.pose().translate(width, height, 0);
        context.pose().mulPose(quat);
        context.pose().translate(-width, -height, 0);
    }

    public static void applyZRotation(GuiGraphicsExtractor context, float scale, float objectWidth, float objectHeight, float rotX) {
        float d2r = (float) Math.PI / 180;
        var width = objectWidth / 2f;
        var height = objectHeight / 2f;

        var quat = new Quaternionf().rotationXYZ(0 * d2r, d2r, rotX * d2r);
        context.pose().translate(width, height, 0);
        context.pose().mulPose(quat);
        context.pose().translate(-width, -height, 0);
    }

    public static void applyPosition(GuiGraphicsExtractor context, float scale, float objectWidth, float objectHeight, float posX, float posY, float posZ) {
        var centerX = (posX / scale) + (context.guiWidth() - (objectWidth * scale)) / (2f * scale);
        var centerY = (posY / scale) + (context.guiHeight() - (objectHeight * scale)) / (2f * scale);

        context.pose().translate(centerX, centerY, posZ);
    }
}
