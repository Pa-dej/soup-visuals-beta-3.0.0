package padej.soup.base.util.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import lombok.experimental.UtilityClass;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.implement.features.modules.particles.render.ParticleBatchRenderer;
import padej.soup.api.feature.module.ITargetRenderModule;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4i;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.util.Objects;

@UtilityClass
public class TargetRenderer implements QuickImports {

    private float espValue = 1f, espSpeed = 1f, prevEspValue, circleStep, prevCircleStep;
    private boolean flipSpeed;
    private long lastUpdateTick = -1;

    public Color topLeft = null;
    public Color topRight = null;
    public Color bottomRight = null;
    public Color bottomLeft = null;

    private int getGradientColor(int index, float red, ITargetRenderModule module) {
        int[] customColors = module.getCustomColors();
        if (customColors != null && customColors.length > 0) {
            int colorIndex = index % customColors.length;
            return ColorUtil.gradientToRed(customColors[colorIndex], red);
        }
        return ColorUtil.gradientToRed(ColorUtil.fade(index * 4), red);
    }

    private int interpolateColor(int color1, int color2, float factor) {
        int a1 = (color1 >> 24) & 0xFF;
        int r1 = (color1 >> 16) & 0xFF;
        int g1 = (color1 >> 8) & 0xFF;
        int b1 = color1 & 0xFF;

        int a2 = (color2 >> 24) & 0xFF;
        int r2 = (color2 >> 16) & 0xFF;
        int g2 = (color2 >> 8) & 0xFF;
        int b2 = color2 & 0xFF;

        int a = (int) (a1 + (a2 - a1) * factor);
        int r = (int) (r1 + (r2 - r1) * factor);
        int g = (int) (g1 + (g2 - g1) * factor);
        int b = (int) (b1 + (b2 - b1) * factor);

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private int getGhostGradientColor(float ghostPosition, float red, ITargetRenderModule module) {
        int[] customColors = module.getCustomColors();
        if (customColors != null && customColors.length > 0) {
            if (customColors.length == 1) {
                return ColorUtil.gradientToRed(customColors[0], red);
            }

            float normalizedPosition = Math.max(0.0f, Math.min(1.0f, ghostPosition));

            float totalSegments = customColors.length - 1;
            float scaledPosition = normalizedPosition * totalSegments;

            int segmentIndex = Math.min((int) Math.floor(scaledPosition), customColors.length - 2);
            float localPosition = scaledPosition - segmentIndex;

            int color1 = customColors[segmentIndex];
            int color2 = customColors[segmentIndex + 1];

            int interpolated = interpolateColor(color1, color2, localPosition);
            return ColorUtil.gradientToRed(interpolated, red);
        }

        float colorIndex = ghostPosition * 180.0f;
        return ColorUtil.gradientToRed(ColorUtil.fade((int) colorIndex), red);
    }

    private int getCircleGradientColor(int segmentIndex, int totalSegments, float red, ITargetRenderModule module) {
        int[] customColors = module.getCustomColors();
        if (customColors != null && customColors.length > 0) {
            float degreesPerColor = 360.0f / customColors.length;
            float currentDegree = (float) segmentIndex * 360.0f / totalSegments;

            int colorIndex1 = (int) (currentDegree / degreesPerColor) % customColors.length;
            int colorIndex2 = (colorIndex1 + 1) % customColors.length;

            float factor = (currentDegree % degreesPerColor) / degreesPerColor;

            int color1 = customColors[colorIndex1];
            int color2 = customColors[colorIndex2];

            int interpolated = interpolateColor(color1, color2, factor);
            return ColorUtil.gradientToRed(interpolated, red);
        }

        return ColorUtil.gradientToRed(ColorUtil.fade(segmentIndex * 4), red);
    }


    public void drawLegacy(LivingEntity target, float animation, float red, ITargetRenderModule module) {
        float size = (2.2F - animation) * module.getLegacySize();

        Camera camera = mc.getEntityRenderDispatcher().camera;
        Vec3d targetPos;

        if (module.isOptimalAim()) {
            Vec3d closestPoint = MathUtil.closestPointToBox(target.getBoundingBox());
            targetPos = closestPoint.subtract(camera.getPos());
        } else {
            targetPos = MathUtil.interpolate(target).subtract(camera.getPos());
        }

        MatrixStack matrix = new MatrixStack();
        matrix.push();

        matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));
        matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(camera.getYaw() + 180.0F));

        if (module.isOptimalAim()) {
            matrix.translate(targetPos.x, targetPos.y, targetPos.z);
        } else {
            matrix.translate(targetPos.x, targetPos.y + target.getBoundingBox().getLengthY() / 2, targetPos.z);
        }

        matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-camera.getYaw()));
        matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));

        if (!module.isStaticMode()) {
            matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathUtil.interpolate(prevEspValue, espValue)));
        } else {
            matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-90));
        }

        MatrixStack.Entry entry = matrix.peek().copy();
        Render3DUtil.drawTexture(entry,
                module.getLegacyTexture(),
                -size / 2, -size / 2, size, size,
                new Vector4i(
                        ColorUtil.multAlpha(getGradientColor(22, red, module), animation),
                        ColorUtil.multAlpha(getGradientColor(0, red, module), animation),
                        ColorUtil.multAlpha(getGradientColor(45, red, module), animation),
                        ColorUtil.multAlpha(getGradientColor(67, red, module), animation)
                ), !Objects.requireNonNull(mc.player).canSee(target));

        matrix.pop();
    }

    public void drawCircle(MatrixStack matrix, LivingEntity target, float animation, float red, ITargetRenderModule module) {
        double cs = MathUtil.interpolate(prevCircleStep, circleStep);
        Vec3d targetPos = MathUtil.interpolate(target);

        GL11.glEnable(GL11.GL_POLYGON_SMOOTH);

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);

        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_CONSTANT_ALPHA);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);

        for (int i = 0, size = 90; i <= size; i++) {
            float width = target.getWidth() * 0.9F;
            float height = target.getHeight();
            double yAnim = MathUtil.absSinAnimation(cs) * height;
            double yAnim2 = MathUtil.absSinAnimation(cs - 0.45) * height;
            Vec3d cosSin = MathUtil.cosSin(i, size, width);
            Vec3d nextCosSin = MathUtil.cosSin(i + 1, size, width);
            int color = getCircleGradientColor(i, size, red, module);

            Render3DUtil.vertexLine(matrix, buffer,
                    targetPos.add(cosSin.x, cosSin.y + yAnim, cosSin.z),
                    targetPos.add(cosSin.x, cosSin.y + yAnim2, cosSin.z),
                    ColorUtil.multAlpha(color, 0.6F * animation),
                    ColorUtil.multAlpha(color, 0));

            Render3DUtil.drawLine(
                    targetPos.add(cosSin.x, cosSin.y + yAnim, cosSin.z),
                    targetPos.add(nextCosSin.x, nextCosSin.y + yAnim, nextCosSin.z),
                    ColorUtil.multAlpha(color, animation), 3, true);
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.depthMask(true);
        RenderSystem.disableDepthTest();

        GL11.glDisable(GL11.GL_POLYGON_SMOOTH);
    }

    public void drawGhosts(LivingEntity target, float animation, float red, float speed, float length,
                           float radiusModifier, float endSize, float startSize, float subdivisions, ITargetRenderModule module) {

        Camera camera = mc.getEntityRenderDispatcher().camera;
        Vec3d vec = MathUtil.interpolate(target).subtract(camera.getPos());
        double interpolate = MathUtil.interpolate(mc.player.age - 1, mc.player.age);
        float halfHeight = target.getHeight() / 2 + 0.1F;
        float width = target.getWidth();

        boolean isSpiral = module.getGhostsTrajectory().isSelected("Spiral");
        boolean isDefault = module.getGhostsTrajectory().isSelected("Standard");
        int ghostsCount = (int) module.getGhostsCount().getValue();

        int baseGhostLength = Math.round(10 * length);
        int subdivisionsInt = Math.round(subdivisions);
        double phaseShiftStep = Math.toRadians(360.0 / ghostsCount);

        for (int j = 0; j < ghostsCount; j++) {
            double phaseShift = phaseShiftStep * j;

            double cosX = 0, sinX = 0, cosY = 0, sinY = 0, cosZ = 0, sinZ = 0;
            if (!isSpiral && !isDefault) {
                double angleX = phaseShiftStep * j + interpolate * 0.02;
                double angleY = phaseShiftStep * j * 1.618 + interpolate * 0.024;
                double angleZ = phaseShiftStep * j * 2.618 + interpolate * 0.016;
                cosX = Math.cos(angleX);
                sinX = Math.sin(angleX);
                cosY = Math.cos(angleY);
                sinY = Math.sin(angleY);
                cosZ = Math.cos(angleZ);
                sinZ = Math.sin(angleZ);
            }

            for (int i = 0; i < baseGhostLength; i++) {
                for (int sub = 0; sub < subdivisionsInt; sub++) {
                    float t = (float) sub / subdivisionsInt;
                    float currentStep = i + t;
                    float ghostPosition = 1.0f - (currentStep / baseGhostLength);

                    double radians;
                    double sinQuad;

                    if (isSpiral) {
                        radians = ((currentStep / 2F + interpolate * speed) * baseGhostLength + Math.toDegrees(phaseShift)) * Math.PI / 180.0;
                        sinQuad = Math.sin((interpolate * 2.5f * speed + currentStep * (j + halfHeight)) * 2 * Math.PI / 180.0) / 2;
                    } else if (isDefault) {
                        int ghostIndexOnOrbit = j / 3;
                        int ghostsPerOrbit = (ghostsCount + 2) / 3;
                        double orbitPhaseShift = (ghostIndexOnOrbit * Math.PI * 2.0) / ghostsPerOrbit;

                        radians = (interpolate * speed + currentStep * 0.5) * 0.3 + orbitPhaseShift;
                        sinQuad = 0;
                    } else {
                        double baseAngle = (interpolate * speed + currentStep * 0.5) * 0.15;
                        radians = baseAngle + phaseShift;
                        sinQuad = 0;
                    }

                    MatrixStack matrices = new MatrixStack();
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(camera.getYaw() + 180.0F));

                    if (isSpiral) {
                        matrices.translate(
                                vec.x + Math.cos(radians) * width * radiusModifier,
                                (vec.y + halfHeight + sinQuad),
                                vec.z + Math.sin(radians) * width * radiusModifier
                        );
                    } else if (isDefault) {

                        double radius = width * radiusModifier * 0.7;
                        double s = Math.sin(radians) * radius;
                        double c = Math.cos(radians) * radius;

                        double offsetX = 0, offsetY = 0, offsetZ = 0;

                        switch (j % 3) {
                            case 0:
                                offsetX = s;
                                offsetY = c;
                                offsetZ = -c;
                                break;
                            case 1:
                                offsetX = -s;
                                offsetY = s;
                                offsetZ = -c;
                                break;
                            case 2:
                                offsetX = s;
                                offsetY = -c;
                                offsetZ = -c;
                                break;
                        }

                        matrices.translate(
                                vec.x + offsetX,
                                vec.y + halfHeight + offsetY,
                                vec.z + offsetZ
                        );
                    } else {
                        double orbitRadius = width * radiusModifier;

                        double orbitAngle = radians * 2.0 + (j * 1.0);

                        double baseX = Math.cos(orbitAngle) * orbitRadius;
                        double baseY = Math.sin(orbitAngle) * orbitRadius;
                        double baseZ = 0;

                        double tempY = baseY * cosX - baseZ * sinX;
                        double tempZ = baseY * sinX + baseZ * cosX;
                        baseY = tempY;
                        baseZ = tempZ;

                        double tempX = baseX * cosY + baseZ * sinY;
                        tempZ = -baseX * sinY + baseZ * cosY;
                        baseX = tempX;

                        tempX = baseX * cosZ - baseY * sinZ;
                        tempY = baseX * sinZ + baseY * cosZ;

                        double orbitX = tempX;
                        double orbitY = tempY;
                        double orbitZ = tempZ;

                        matrices.translate(
                                vec.x + orbitX,
                                vec.y + halfHeight + orbitY,
                                vec.z + orbitZ
                        );
                    }

                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-camera.getYaw()));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));

                    float trailGradient = 1.0f - (currentStep / baseGhostLength);

                    int color = ColorUtil.multAlpha(
                            getGhostGradientColor(ghostPosition, red, module),
                            trailGradient * animation
                    );

                    float baseScale = endSize + (startSize - endSize) * ghostPosition;
                    float scale = baseScale * animation;

                    ParticleBatchRenderer.queueGhost(
                            matrices.peek().getPositionMatrix().get(new Matrix4f()),
                            module.getGhostTexture(),
                            scale,
                            color,
                            module.getGhostsBlend().getSelected()
                    );
                }
            }
        }
    }

    public void updateAnimations(float speedModifier) {
        long currentTick = mc.world != null ? mc.world.getTime() : 0;
        if (lastUpdateTick == currentTick) {
            return;
        }
        lastUpdateTick = currentTick;

        prevEspValue = espValue;
        espValue += espSpeed * speedModifier;

        if (espSpeed > 25) {
            flipSpeed = true;
        }

        if (espSpeed < -25) {
            flipSpeed = false;
        }

        espSpeed = flipSpeed ? espSpeed - (0.5f * speedModifier) : espSpeed + (0.5f * speedModifier);

        prevCircleStep = circleStep;
        circleStep += 0.15f * speedModifier;
    }
}