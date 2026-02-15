package padej.soup.base.util.render;

import lombok.experimental.UtilityClass;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.other.StopWatch;
import padej.soup.base.util.animation.ThreeStageAnimation;
import padej.soup.implement.features.modules.particles.HitBubbles;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector4i;

@UtilityClass
public class HitBubblesRenderer implements QuickImports {

    public void renderBubble(Vec3d pos, float yaw, float pitch, StopWatch timer, float rotationAngle, HitBubbles module, ThreeStageAnimation animation) {
        if (animation == null) return;

        double elapsedSeconds = timer.elapsedTime() / 1000.0;
        if (animation.isFinished(elapsedSeconds)) return;

        double animationValue = animation.getValue(elapsedSeconds);
        float alpha = calculateAlpha(animationValue, module);
        float scale = calculateScale(animationValue, module);

        Vector4i colors = getBubbleColors(alpha, module);

        MatrixStack matrix = new MatrixStack();
        matrix.push();

        Camera cam = mc.getEntityRenderDispatcher().camera;
        Vec3d targetPos = pos.subtract(cam.getPos());

        matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(cam.getPitch()));
        matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(cam.getYaw() + 180.0F));

        matrix.translate(targetPos.x, targetPos.y, targetPos.z);

        matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
        matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));

        matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotationAngle));

        MatrixStack.Entry entry = matrix.peek().copy();

        float size = 2.0f * scale;

        Render3DUtil.drawTexture(entry, module.getBubbleTexture(),
                -size / 2, -size / 2, size, size, colors, true);

        matrix.pop();
    }

    private Vector4i getBubbleColors(float alpha, HitBubbles module) {
        if (module.getColorMode().isSelected("Custom")) {
            int[] colors = module.getCustomColors();
            if (colors != null && colors.length > 0) {
                String animType = module.colorAnimation.getSelected();

                if ("Wave".equals(animType)) {
                    int color = getWaveColor(colors, alpha);
                    return new Vector4i(color, color, color, color);
                } else if ("Vertexes".equals(animType)) {
                    return getVertexColors(colors, alpha);
                }
            }
        }

        int playerColor = ColorUtil.multAlpha(ColorUtil.getClientColor(), alpha);
        return new Vector4i(playerColor, playerColor, playerColor, playerColor);
    }

    private int getWaveColor(int[] colors, float alpha) {
        if (colors.length == 1) {
            return ColorUtil.multAlpha(colors[0], alpha);
        }

        if (colors.length == 2) {
            int angle = (int) ((System.currentTimeMillis() / 8) % 360);
            angle = angle >= 180 ? 360 - angle : angle;
            return ColorUtil.multAlpha(ColorUtil.overCol(colors[0], colors[1], angle / 180f), alpha);
        } else {
            float timeProgress = (float) ((System.currentTimeMillis() / 10) % (colors.length * 360L)) / 360.0f;

            int index1 = (int) Math.floor(timeProgress) % colors.length;
            int index2 = (index1 + 1) % colors.length;
            float lerp = timeProgress - (int) Math.floor(timeProgress);

            return ColorUtil.multAlpha(ColorUtil.overCol(colors[index1], colors[index2], lerp), alpha);
        }
    }

    private Vector4i getVertexColors(int[] colors, float alpha) {
        if (colors.length == 1) {
            int color = ColorUtil.multAlpha(colors[0], alpha);
            return new Vector4i(color, color, color, color);
        }

        int color1 = getVertexGradientColor(0, colors, alpha);
        int color2 = getVertexGradientColor(90, colors, alpha);
        int color3 = getVertexGradientColor(180, colors, alpha);
        int color4 = getVertexGradientColor(270, colors, alpha);

        return new Vector4i(color1, color2, color3, color4);
    }

    private int getVertexGradientColor(int angleOffset, int[] colors, float alpha) {
        if (colors.length == 1) {
            return ColorUtil.multAlpha(colors[0], alpha);
        }

        int angle = (int) ((System.currentTimeMillis() / 8 + angleOffset) % 360);

        if (colors.length == 2) {
            angle = angle >= 180 ? 360 - angle : angle;
            return ColorUtil.multAlpha(ColorUtil.overCol(colors[0], colors[1], angle / 180f), alpha);
        } else {
            float progress = angle / 360.0f;
            float colorIndex = progress * colors.length;
            int index1 = (int) colorIndex % colors.length;
            int index2 = (index1 + 1) % colors.length;
            float lerp = colorIndex - (int) colorIndex;

            return ColorUtil.multAlpha(ColorUtil.overCol(colors[index1], colors[index2], lerp), alpha);
        }
    }

    private float calculateAlpha(double animationValue, HitBubbles module) {
        String animType = module.animationType.getSelected();

        if ("Scale".equals(animType)) {
            return 1.0f;
        }

        return (float) Math.max(0.0, Math.min(1.0, animationValue));
    }

    private float calculateScale(double animationValue, HitBubbles module) {
        String animType = module.animationType.getSelected();

        if ("Fade".equals(animType)) {
            return module.scale.getValue();
        }

        float scaleFactor = (float) Math.max(0.0, Math.min(1.0, animationValue));
        return module.scale.getValue() * scaleFactor;
    }
}
