package padej.soup.base.util.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import lombok.experimental.UtilityClass;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.implement.features.modules.visuals.Trails;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

@UtilityClass
public class TrailRenderer implements QuickImports {

    private static final ConcurrentLinkedQueue<TrailData> TRAIL_QUEUE = new ConcurrentLinkedQueue<>();
    private static final ConcurrentLinkedQueue<DebugLineData> DEBUG_LINE_QUEUE = new ConcurrentLinkedQueue<>();
    private static final ConcurrentLinkedQueue<TailData> TAIL_QUEUE = new ConcurrentLinkedQueue<>();

    public void queueTrails(MatrixStack stack, List<Trails.Trail> trails, Trails module) {
        if (trails.isEmpty() || trails.size() < 2) return;

        TRAIL_QUEUE.add(new TrailData(
                new Matrix4f(stack.peek().getPositionMatrix()),
                trails,
                module
        ));
    }

    public void queueDebugLines(MatrixStack stack, List<Trails.Trail> trails, Trails module) {
        if (trails.isEmpty() || trails.size() < 2) return;

        DEBUG_LINE_QUEUE.add(new DebugLineData(
                new Matrix4f(stack.peek().getPositionMatrix()),
                trails,
                module
        ));
    }

    public void queueTails(MatrixStack stack, List<Trails.Trail> trails, Trails module) {
        if (trails.isEmpty()) return;

        TAIL_QUEUE.add(new TailData(
                new Matrix4f(stack.peek().getPositionMatrix()),
                trails,
                module
        ));
    }

    public void renderBatches() {
        if (!TRAIL_QUEUE.isEmpty()) {
            renderTrailBatch();
        }

        if (!DEBUG_LINE_QUEUE.isEmpty()) {
            renderDebugLineBatch();
        }

        if (!TAIL_QUEUE.isEmpty()) {
            renderTailBatch();
        }
    }

    private void renderTrailBatch() {
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        while (!TRAIL_QUEUE.isEmpty()) {
            TrailData data = TRAIL_QUEUE.poll();
            List<Trails.Trail> trails = data.trails;
            Trails module = data.module;
            Matrix4f matrix = data.matrix;

            float heightPercent = module.getHeight().getValue() / 100f;
            int baseAlpha = (int) (255 * (module.getTrailAlpha().getValue() / 100f));

            for (int i = 0; i < trails.size() - 1; i++) {
                Trails.Trail current = trails.get(i);
                Trails.Trail next = trails.get(i + 1);

                Vec3d currentPos = current.interpolate(tickCounter.getTickDelta(true));
                Vec3d nextPos = next.interpolate(tickCounter.getTickDelta(true));

                float currentAlpha = current.getAlpha();
                float nextAlpha = next.getAlpha();

                float currentAlphaFactor = currentAlpha * baseAlpha;
                float nextAlphaFactor = nextAlpha * baseAlpha;

                float currentProgress = current.getProgress();
                float nextProgress = next.getProgress();
                java.awt.Color currentColor = getAnimatedColor(current, module, currentProgress, 1 - currentProgress);
                java.awt.Color nextColor = getAnimatedColor(next, module, nextProgress, 1 - nextProgress);

                float currentTrailHeight = current.entityHeight * heightPercent;
                float nextTrailHeight = next.entityHeight * heightPercent;

                float currentCenterOffset = current.entityHeight / 2.0f;
                float nextCenterOffset = next.entityHeight / 2.0f;

                float x1 = (float) currentPos.x;
                float y1 = (float) currentPos.y + currentCenterOffset - currentTrailHeight / 2.0f + module.getDown().getValue();
                float z1 = (float) currentPos.z;

                float x2 = (float) nextPos.x;
                float y2 = (float) nextPos.y + nextCenterOffset - nextTrailHeight / 2.0f + module.getDown().getValue();
                float z2 = (float) nextPos.z;

                int currentBottomAlpha, currentMidAlpha, currentTopAlpha;
                int nextBottomAlpha, nextMidAlpha, nextTopAlpha;

                if (module.getStyle().isSelected("Faded")) {
                    currentBottomAlpha = (int) (computeFadedAlpha(0, currentTrailHeight) * (currentAlphaFactor / 255.0f));
                    currentMidAlpha = (int) (computeFadedAlpha(currentTrailHeight / 2.0f, currentTrailHeight) * (currentAlphaFactor / 255.0f));
                    currentTopAlpha = module.getRenderHalf().isValue() ? 0 : (int) (computeFadedAlpha(currentTrailHeight, currentTrailHeight) * (currentAlphaFactor / 255.0f));
                    nextBottomAlpha = (int) (computeFadedAlpha(0, nextTrailHeight) * (nextAlphaFactor / 255.0f));
                    nextMidAlpha = (int) (computeFadedAlpha(nextTrailHeight / 2.0f, nextTrailHeight) * (nextAlphaFactor / 255.0f));
                    nextTopAlpha = module.getRenderHalf().isValue() ? 0 : (int) (computeFadedAlpha(nextTrailHeight, nextTrailHeight) * (nextAlphaFactor / 255.0f));
                } else if (module.getStyle().isSelected("Invert")) {
                    float alphaFactorValue = module.getAlphaFactor().getValue();
                    currentBottomAlpha = (int) (computeFadedAlphaInvert(0, currentTrailHeight, alphaFactorValue) * (currentAlphaFactor / 255.0f));
                    currentMidAlpha = (int) (computeFadedAlphaInvert(currentTrailHeight / 2.0f, currentTrailHeight, alphaFactorValue) * (currentAlphaFactor / 255.0f));
                    currentTopAlpha = module.getRenderHalf().isValue() ? 0 : (int) (computeFadedAlphaInvert(currentTrailHeight, currentTrailHeight, alphaFactorValue) * (currentAlphaFactor / 255.0f));
                    nextBottomAlpha = (int) (computeFadedAlphaInvert(0, nextTrailHeight, alphaFactorValue) * (nextAlphaFactor / 255.0f));
                    nextMidAlpha = (int) (computeFadedAlphaInvert(nextTrailHeight / 2.0f, nextTrailHeight, alphaFactorValue) * (nextAlphaFactor / 255.0f));
                    nextTopAlpha = module.getRenderHalf().isValue() ? 0 : (int) (computeFadedAlphaInvert(nextTrailHeight, nextTrailHeight, alphaFactorValue) * (nextAlphaFactor / 255.0f));
                } else {
                    currentBottomAlpha = (int) currentAlphaFactor;
                    currentMidAlpha = (int) currentAlphaFactor;
                    currentTopAlpha = module.getRenderHalf().isValue() ? 0 : (int) currentAlphaFactor;
                    nextBottomAlpha = (int) nextAlphaFactor;
                    nextMidAlpha = (int) nextAlphaFactor;
                    nextTopAlpha = module.getRenderHalf().isValue() ? 0 : (int) nextAlphaFactor;
                }

                bufferBuilder.vertex(matrix, x1, y1, z1)
                        .color(currentColor.getRed(), currentColor.getGreen(), currentColor.getBlue(), currentBottomAlpha);
                bufferBuilder.vertex(matrix, x2, y2, z2)
                        .color(nextColor.getRed(), nextColor.getGreen(), nextColor.getBlue(), nextBottomAlpha);
                bufferBuilder.vertex(matrix, x2, y2 + nextTrailHeight / 2.0f, z2)
                        .color(nextColor.getRed(), nextColor.getGreen(), nextColor.getBlue(), nextMidAlpha);
                bufferBuilder.vertex(matrix, x1, y1 + currentTrailHeight / 2.0f, z1)
                        .color(currentColor.getRed(), currentColor.getGreen(), currentColor.getBlue(), currentMidAlpha);

                if (!module.getRenderHalf().isValue()) {
                    bufferBuilder.vertex(matrix, x1, y1 + currentTrailHeight / 2.0f, z1)
                            .color(currentColor.getRed(), currentColor.getGreen(), currentColor.getBlue(), currentMidAlpha);
                    bufferBuilder.vertex(matrix, x2, y2 + nextTrailHeight / 2.0f, z2)
                            .color(nextColor.getRed(), nextColor.getGreen(), nextColor.getBlue(), nextMidAlpha);
                    bufferBuilder.vertex(matrix, x2, y2 + nextTrailHeight, z2)
                            .color(nextColor.getRed(), nextColor.getGreen(), nextColor.getBlue(), nextTopAlpha);
                    bufferBuilder.vertex(matrix, x1, y1 + currentTrailHeight, z1)
                            .color(currentColor.getRed(), currentColor.getGreen(), currentColor.getBlue(), currentTopAlpha);
                }
            }
        }

        BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());

        RenderSystem.disableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private void renderDebugLineBatch() {
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);

        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.setShader(ShaderProgramKeys.RENDERTYPE_LINES);

        while (!DEBUG_LINE_QUEUE.isEmpty()) {
            DebugLineData data = DEBUG_LINE_QUEUE.poll();
            List<Trails.Trail> trails = data.trails;
            Trails module = data.module;

            RenderSystem.lineWidth(module.getLineWidth().getValue());

            float heightPercent = module.getHeight().getValue() / 100f;

            BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.LINES, VertexFormats.LINES);

            MatrixStack tempStack = new MatrixStack();
            tempStack.peek().getPositionMatrix().set(data.matrix);
            MatrixStack.Entry entry = tempStack.peek();

            for (int i = 0; i < trails.size() - 1; i++) {
                Trails.Trail current = trails.get(i);
                Trails.Trail next = trails.get(i + 1);

                Vec3d currentPos = current.interpolate(tickCounter.getTickDelta(true));
                Vec3d nextPos = next.interpolate(tickCounter.getTickDelta(true));

                float currentAlpha = current.getAlpha();
                float nextAlpha = next.getAlpha();

                float currentTrailHeight = current.entityHeight * heightPercent;
                float nextTrailHeight = next.entityHeight * heightPercent;

                float currentCenterOffset = current.entityHeight / 2.0f;
                float nextCenterOffset = next.entityHeight / 2.0f;

                float currentBottomY = currentCenterOffset - currentTrailHeight / 2.0f + module.getDown().getValue();
                float currentTopY = currentCenterOffset + currentTrailHeight / 2.0f + module.getDown().getValue();
                float nextBottomY = nextCenterOffset - nextTrailHeight / 2.0f + module.getDown().getValue();
                float nextTopY = nextCenterOffset + nextTrailHeight / 2.0f + module.getDown().getValue();

                float currentProgress = current.getProgress();
                float nextProgress = next.getProgress();
                java.awt.Color currentColor = getAnimatedColor(current, module, currentProgress, 1 - currentProgress);
                java.awt.Color nextColor = getAnimatedColor(next, module, nextProgress, 1 - nextProgress);

                float avgAlpha = (currentAlpha + nextAlpha) / 2.0f;

                int avgR = (currentColor.getRed() + nextColor.getRed()) / 2;
                int avgG = (currentColor.getGreen() + nextColor.getGreen()) / 2;
                int avgB = (currentColor.getBlue() + nextColor.getBlue()) / 2;
                int avgA = (int) (avgAlpha * 255);
                int avgColor = (avgA << 24) | (avgR << 16) | (avgG << 8) | avgB;

                Vec3d bottomStart = new Vec3d(currentPos.x, currentPos.y + currentBottomY, currentPos.z);
                Vec3d bottomEnd = new Vec3d(nextPos.x, nextPos.y + nextBottomY, nextPos.z);
                Render3DUtil.vertexLine(entry, buffer, bottomStart.toVector3f(), bottomEnd.toVector3f(), avgColor, avgColor);

                if (!module.getRenderHalf().isValue()) {
                    Vec3d topStart = new Vec3d(currentPos.x, currentPos.y + currentTopY, currentPos.z);
                    Vec3d topEnd = new Vec3d(nextPos.x, nextPos.y + nextTopY, nextPos.z);
                    Render3DUtil.vertexLine(entry, buffer, topStart.toVector3f(), topEnd.toVector3f(), avgColor, avgColor);
                }
            }

            BufferRenderer.drawWithGlobalProgram(buffer.end());
        }

        RenderSystem.disableDepthTest();
        RenderSystem.lineWidth(1.0f);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private void renderTailBatch() {
        Camera camera = mc.gameRenderer.getCamera();

        RenderSystem.setShaderTexture(0, Identifier.of("textures/particles/firefly.png"));
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

        float alpha = 1.0f;

        while (!TAIL_QUEUE.isEmpty()) {
            TailData data = TAIL_QUEUE.poll();
            List<Trails.Trail> trails = data.trails;
            Trails module = data.module;

            for (Trails.Trail ctx : trails) {
                MatrixStack matrices = new MatrixStack();
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(camera.getYaw() + 180.0F));

                Vec3d pos = ctx.interpolate(tickCounter.getTickDelta(true));
                Vec3d cameraPos = camera.getPos();
                matrices.translate(pos.x - cameraPos.x, pos.y - cameraPos.y + 0.9f, pos.z - cameraPos.z);

                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-camera.getYaw()));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()));
                Matrix4f matrix = matrices.peek().getPositionMatrix();

                float sc = 0.6f;
                float animAlpha = alpha * ctx.getAlpha();

                if (module.getColorMode().isSelected("Custom")) {
                    int[] colors = module.getCustomColors();
                    if (colors != null && colors.length > 0) {
                        if (module.getColorAnimation().isSelected("Wave")) {
                            int color = getWaveColor(colors, module, animAlpha);
                            bufferBuilder.vertex(matrix, -sc, sc, 0).texture(0f, 1f).color(color);
                            bufferBuilder.vertex(matrix, sc, sc, 0).texture(1f, 1f).color(color);
                            bufferBuilder.vertex(matrix, sc, -sc, 0).texture(1f, 0).color(color);
                            bufferBuilder.vertex(matrix, -sc, -sc, 0).texture(0, 0).color(color);
                        } else {
                            int color1 = getVertexGradientColor(0, colors, module, animAlpha);
                            int color2 = getVertexGradientColor(90, colors, module, animAlpha);
                            int color3 = getVertexGradientColor(180, colors, module, animAlpha);
                            int color4 = getVertexGradientColor(270, colors, module, animAlpha);

                            bufferBuilder.vertex(matrix, -sc, sc, 0).texture(0f, 1f).color(color1);
                            bufferBuilder.vertex(matrix, sc, sc, 0).texture(1f, 1f).color(color2);
                            bufferBuilder.vertex(matrix, sc, -sc, 0).texture(1f, 0).color(color3);
                            bufferBuilder.vertex(matrix, -sc, -sc, 0).texture(0, 0).color(color4);
                        }
                    } else {
                        int col = ctx.color().getRGB();
                        int animatedAlpha = (int) (animAlpha * 255);
                        int finalColor = ColorUtil.replAlpha(col, animatedAlpha);
                        bufferBuilder.vertex(matrix, -sc, sc, 0).texture(0f, 1f).color(finalColor);
                        bufferBuilder.vertex(matrix, sc, sc, 0).texture(1f, 1f).color(finalColor);
                        bufferBuilder.vertex(matrix, sc, -sc, 0).texture(1f, 0).color(finalColor);
                        bufferBuilder.vertex(matrix, -sc, -sc, 0).texture(0, 0).color(finalColor);
                    }
                } else {
                    java.awt.Color col = ctx.color();
                    float colorFactor = ctx.getProgress();
                    col = interpolateColor(col, java.awt.Color.WHITE, (float) Math.pow(1f - colorFactor, 2f));
                    int animatedAlpha = (int) (animAlpha * 255);
                    int finalColor = ColorUtil.replAlpha(col.getRGB(), animatedAlpha);

                    bufferBuilder.vertex(matrix, -sc, sc, 0).texture(0f, 1f).color(finalColor);
                    bufferBuilder.vertex(matrix, sc, sc, 0).texture(1f, 1f).color(finalColor);
                    bufferBuilder.vertex(matrix, sc, -sc, 0).texture(1f, 0).color(finalColor);
                    bufferBuilder.vertex(matrix, -sc, -sc, 0).texture(0, 0).color(finalColor);
                }
            }
        }
        BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private int getWaveColor(int[] colors, Trails module, float alpha) {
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

    private int getVertexGradientColor(int angleOffset, int[] colors, Trails module, float alpha) {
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

    private java.awt.Color interpolateColor(java.awt.Color c1, java.awt.Color c2, float percent) {
        int r = (int) (c1.getRed() + (c2.getRed() - c1.getRed()) * percent);
        int g = (int) (c1.getGreen() + (c2.getGreen() - c1.getGreen()) * percent);
        int b = (int) (c1.getBlue() + (c2.getBlue() - c1.getBlue()) * percent);
        return new java.awt.Color(r, g, b);
    }

    private int computeFadedAlpha(float yOffset, float height) {
        float yRelative = yOffset / height;
        if (yRelative <= 0.5f) {
            return (int) ((1.0f - yRelative / 0.5f) * 255);
        } else {
            return (int) (((yRelative - 0.5f) / 0.5f) * 255);
        }
    }

    private int computeFadedAlphaInvert(float yOffset, float height, float alphaFactorPercent) {
        float yRelative = yOffset / height;
        int alphaFactor = (int) (255 * (alphaFactorPercent / 100.0f));
        if (yRelative <= 0.5f) {
            return (int) (alphaFactor + (yRelative / 0.5f) * (255 - alphaFactor));
        } else {
            return (int) (255 - ((yRelative - 0.5f) / 0.5f) * (255 - alphaFactor));
        }
    }

    private java.awt.Color getAnimatedColor(Trails.Trail trail, Trails module, float x, float y) {
        if (module.getColorMode().isSelected("Custom")) {
            int[] colors = module.getCustomColors();
            if (colors != null && colors.length > 0) {
                if (module.getColorAnimation().isSelected("Wave")) {
                    int color = getWaveColor(colors, module, 1.0f);
                    return new java.awt.Color(color, true);
                } else {
                    float progress = x;
                    float colorIndex = progress * colors.length;
                    int index1 = Math.min((int) colorIndex, colors.length - 1);
                    int index2 = Math.min(index1 + 1, colors.length - 1);
                    float lerp = colorIndex - (int) colorIndex;

                    int color = ColorUtil.overCol(colors[index1], colors[index2], lerp);
                    return new java.awt.Color(color, true);
                }
            }
            return trail.color();
        }

        java.awt.Color c1 = TargetRenderer.topLeft;
        java.awt.Color c2 = TargetRenderer.topRight;
        java.awt.Color c3 = TargetRenderer.bottomRight;
        java.awt.Color c4 = TargetRenderer.bottomLeft;

        if (c1 == null) c1 = new java.awt.Color(ColorUtil.getClientColor());
        if (c2 == null) c2 = c1;
        if (c3 == null) c3 = c1;
        if (c4 == null) c4 = c1;

        java.awt.Color top = lerpColor(c1, c2, x);
        java.awt.Color bottom = lerpColor(c4, c3, x);

        return lerpColor(top, bottom, y);
    }

    private java.awt.Color lerpColor(java.awt.Color a, java.awt.Color b, float t) {
        int r = (int) (a.getRed() + (b.getRed() - a.getRed()) * t);
        int g = (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int b_ = (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t);
        return new java.awt.Color(r, g, b_);
    }

    private record TrailData(Matrix4f matrix, List<Trails.Trail> trails, Trails module) {
    }

    private record DebugLineData(Matrix4f matrix, List<Trails.Trail> trails, Trails module) {
    }

    private record TailData(Matrix4f matrix, List<Trails.Trail> trails, Trails module) {
    }
}
