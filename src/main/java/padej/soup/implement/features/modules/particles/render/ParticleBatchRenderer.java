package padej.soup.implement.features.modules.particles.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import padej.soup.api.feature.module.IParticleModule;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.particle.ParticleColorUtil;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ArrayBlockingQueue;

public class ParticleBatchRenderer implements QuickImports {
    private static final int MATRIX_POOL_SIZE = 256;
    private static final Queue<Matrix4f> MATRIX_POOL = new ArrayBlockingQueue<>(MATRIX_POOL_SIZE);

    static {
        for (int i = 0; i < MATRIX_POOL_SIZE; i++) {
            MATRIX_POOL.offer(new Matrix4f());
        }
    }

    private static final Queue<TexturedParticleData> TEXTURED_PARTICLES = new ConcurrentLinkedQueue<>();
    private static final Queue<CubeParticleData> CUBE_PARTICLES = new ConcurrentLinkedQueue<>();
    private static final Queue<PyramidParticleData> PYRAMID_PARTICLES = new ConcurrentLinkedQueue<>();
    private static final Queue<TextParticleData> TEXT_PARTICLES = new ConcurrentLinkedQueue<>();
    private static final Queue<BloomParticleData> BLOOM_PARTICLES = new ConcurrentLinkedQueue<>();
    private static final Queue<FireflyTrailData> FIREFLY_TRAILS = new ConcurrentLinkedQueue<>();
    private static final Queue<BubbleParticleData> BUBBLE_PARTICLES = new ConcurrentLinkedQueue<>();
    private static final Queue<GhostParticleData> GHOST_PARTICLES = new ConcurrentLinkedQueue<>();

    private static final Map<Identifier, List<TexturedParticleData>> TEXTURED_GROUPS = new HashMap<>();
    private static final Map<Identifier, List<AmbientTexturedParticleData>> AMBIENT_GROUPS = new HashMap<>();
    private static final Map<Identifier, List<BubbleParticleData>> BUBBLE_GROUPS = new HashMap<>();
    private static final Map<String, List<GhostParticleData>> GHOST_GROUPS = new HashMap<>();

    private static final float SQRT_3 = (float) Math.sqrt(3);
    private static final float SQRT_6 = (float) Math.sqrt(6);

    private static Matrix4f acquireMatrix(Matrix4f source) {
        Matrix4f matrix = MATRIX_POOL.poll();
        if (matrix == null) {
            matrix = new Matrix4f();
        }
        return matrix.set(source);
    }

    private static void releaseMatrix(Matrix4f matrix) {
        if (MATRIX_POOL.size() < MATRIX_POOL_SIZE) {
            MATRIX_POOL.offer(matrix);
        }
    }

    private static void clearGroupLists(Map<?, List<?>> groups) {
        groups.values().forEach(List::clear);
        groups.clear();
    }

    public static void queueTexturedParticle(MatrixStack matrices, Identifier texture, float size,
                                             float alpha, int color, boolean useVertexGradient,
                                             int[] gradientColors, IParticleModule module) {
        TEXTURED_PARTICLES.add(new TexturedParticleData(
                acquireMatrix(matrices.peek().getPositionMatrix()),
                texture, size, alpha, color, useVertexGradient, gradientColors, module
        ));
    }


    public static void queueCubeParticle(MatrixStack matrices, float size, float alpha, int color) {
        CUBE_PARTICLES.add(new CubeParticleData(
                acquireMatrix(matrices.peek().getPositionMatrix()),
                size, alpha, color
        ));
    }

    public static void queuePyramidParticle(MatrixStack matrices, float size, float alpha, int color) {
        PYRAMID_PARTICLES.add(new PyramidParticleData(
                acquireMatrix(matrices.peek().getPositionMatrix()),
                size, alpha, color
        ));
    }

    public static void queueTextParticle(MatrixStack matrices, String text, int color) {
        TEXT_PARTICLES.add(new TextParticleData(
                acquireMatrix(matrices.peek().getPositionMatrix()),
                text, color
        ));
    }

    public static void queueBloomParticle(MatrixStack matrices, float size, float alpha,
                                          boolean useVertexGradient, int[] gradientColors,
                                          IParticleModule module, int colorOffset) {
        BLOOM_PARTICLES.add(new BloomParticleData(
                acquireMatrix(matrices.peek().getPositionMatrix()),
                size, alpha, useVertexGradient, gradientColors, module, colorOffset
        ));
    }

    public static void queueFireflyTrail(Matrix4f matrix, float size, int color) {
        FIREFLY_TRAILS.add(new FireflyTrailData(matrix, size, color));
    }

    public static void queueBubble(MatrixStack matrices, Identifier texture, float scale,
                                   int color1, int color2, int color3, int color4) {
        BUBBLE_PARTICLES.add(new BubbleParticleData(
                acquireMatrix(matrices.peek().getPositionMatrix()),
                texture, scale, color1, color2, color3, color4
        ));
    }

    public static void queueGhost(Matrix4f matrix, Identifier texture, float scale,
                                  int color, String blendMode) {
        GHOST_PARTICLES.add(new GhostParticleData(matrix, texture, scale, color, blendMode));
    }

    public static void renderBatches() {
        if (!BLOOM_PARTICLES.isEmpty()) {
            renderBloomBatch();
        }

        if (!TEXTURED_PARTICLES.isEmpty()) {
            renderTexturedBatch();
        }

        if (!AMBIENT_TEXTURED_PARTICLES.isEmpty()) {
            renderAmbientTexturedBatch();
        }

        if (!FIREFLY_TRAILS.isEmpty()) {
            renderFireflyBatch();
        }

        if (!CUBE_PARTICLES.isEmpty()) {
            renderCubeBatch();
        }

        if (!PYRAMID_PARTICLES.isEmpty()) {
            renderPyramidBatch();
        }

        if (!TEXT_PARTICLES.isEmpty()) {
            renderTextBatch();
        }

        if (!BUBBLE_PARTICLES.isEmpty()) {
            renderBubbleBatch();
        }

        if (!GHOST_PARTICLES.isEmpty()) {
            renderGhostBatch();
        }
    }

    private static void renderTexturedBatch() {
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

        TEXTURED_GROUPS.clear();
        while (!TEXTURED_PARTICLES.isEmpty()) {
            TexturedParticleData data = TEXTURED_PARTICLES.poll();
            TEXTURED_GROUPS.computeIfAbsent(data.texture, k -> new ArrayList<>()).add(data);
        }

        TEXTURED_GROUPS.forEach((texture, particles) -> {
            RenderSystem.setShaderTexture(0, texture);
            BufferBuilder bufferBuilder = Tessellator.getInstance().begin(
                    VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR
            );

            for (TexturedParticleData data : particles) {
                if (data.useVertexGradient && data.gradientColors != null) {
                    int col1 = ParticleColorUtil.getVertexGradientColor(0, data.gradientColors, data.alpha);
                    int col2 = ParticleColorUtil.getVertexGradientColor(90, data.gradientColors, data.alpha);
                    int col3 = ParticleColorUtil.getVertexGradientColor(180, data.gradientColors, data.alpha);
                    int col4 = ParticleColorUtil.getVertexGradientColor(270, data.gradientColors, data.alpha);

                    bufferBuilder.vertex(data.matrix, 0, data.size, 0).texture(0, 1).color(col1);
                    bufferBuilder.vertex(data.matrix, data.size, data.size, 0).texture(1, 1).color(col2);
                    bufferBuilder.vertex(data.matrix, data.size, 0, 0).texture(1, 0).color(col3);
                    bufferBuilder.vertex(data.matrix, 0, 0, 0).texture(0, 0).color(col4);
                } else {
                    bufferBuilder.vertex(data.matrix, 0, data.size, 0).texture(0, 1).color(data.color);
                    bufferBuilder.vertex(data.matrix, data.size, data.size, 0).texture(1, 1).color(data.color);
                    bufferBuilder.vertex(data.matrix, data.size, 0, 0).texture(1, 0).color(data.color);
                    bufferBuilder.vertex(data.matrix, 0, 0, 0).texture(0, 0).color(data.color);
                }
                releaseMatrix(data.matrix);
            }

            BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        });

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
    }

    private static void renderCubeBatch() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        RenderSystem.enableDepthTest();

        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(
                VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR
        );

        while (!CUBE_PARTICLES.isEmpty()) {
            CubeParticleData data = CUBE_PARTICLES.poll();
            float r = ((data.color >> 16) & 0xFF) / 255f;
            float g = ((data.color >> 8) & 0xFF) / 255f;
            float b = (data.color & 0xFF) / 255f;
            float a = ((data.color >> 24) & 0xFF) / 255f;
            float half = data.size / 2f;

            bufferBuilder.vertex(data.matrix, -half, -half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, -half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, -half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, -half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, -half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, -half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, -half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, -half, -half).color(r, g, b, a);

            bufferBuilder.vertex(data.matrix, -half, half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, half, -half).color(r, g, b, a);

            bufferBuilder.vertex(data.matrix, -half, -half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, -half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, -half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, -half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, half, half).color(r, g, b, a);

            bufferBuilder.vertex(data.matrix, -half, -half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, -half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, -half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, half, -half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, -half, -half, half).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, half, half, -half).color(r, g, b, a);

            releaseMatrix(data.matrix);
        }

        BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
    }

    private static void renderPyramidBatch() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        RenderSystem.enableDepthTest();

        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(
                VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR
        );

        while (!PYRAMID_PARTICLES.isEmpty()) {
            PyramidParticleData data = PYRAMID_PARTICLES.poll();
            float r = ((data.color >> 16) & 0xFF) / 255f;
            float g = ((data.color >> 8) & 0xFF) / 255f;
            float b = (data.color & 0xFF) / 255f;
            float a = ((data.color >> 24) & 0xFF) / 255f;

            float v1x = 0f, v1y = 0f, v1z = data.size * SQRT_6 / 4f;
            float v2x = -data.size / 2f, v2y = -data.size * SQRT_3 / 6f, v2z = -data.size * SQRT_6 / 12f;
            float v3x = data.size / 2f, v3y = -data.size * SQRT_3 / 6f, v3z = -data.size * SQRT_6 / 12f;
            float v4x = 0f, v4y = data.size * SQRT_3 / 3f, v4z = -data.size * SQRT_6 / 12f;

            bufferBuilder.vertex(data.matrix, v2x, v2y, v2z).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, v3x, v3y, v3z).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, v3x, v3y, v3z).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, v4x, v4y, v4z).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, v4x, v4y, v4z).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, v2x, v2y, v2z).color(r, g, b, a);

            bufferBuilder.vertex(data.matrix, v1x, v1y, v1z).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, v2x, v2y, v2z).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, v1x, v1y, v1z).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, v3x, v3y, v3z).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, v1x, v1y, v1z).color(r, g, b, a);
            bufferBuilder.vertex(data.matrix, v4x, v4y, v4z).color(r, g, b, a);

            releaseMatrix(data.matrix);
        }

        BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
    }

    private static void renderTextBatch() {
        while (!TEXT_PARTICLES.isEmpty()) {
            TextParticleData data = TEXT_PARTICLES.poll();
            float textX = -mc.textRenderer.getWidth(data.text) / 2f;
            mc.textRenderer.draw(data.text, textX, 0, data.color, false, data.matrix,
                    mc.getBufferBuilders().getEntityVertexConsumers(),
                    net.minecraft.client.font.TextRenderer.TextLayerType.NORMAL, 0, 0xF000F0);
            releaseMatrix(data.matrix);
        }
    }

    private static void renderBloomBatch() {
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.setShaderTexture(0, Identifier.of("textures/particles/bloom/bloom_small.png"));
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(
                VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR
        );

        while (!BLOOM_PARTICLES.isEmpty()) {
            BloomParticleData data = BLOOM_PARTICLES.poll();

            if (data.useVertexGradient && data.gradientColors != null) {
                int col1 = ParticleColorUtil.getVertexGradientColor(data.colorOffset + 0, data.gradientColors, data.alpha);
                int col2 = ParticleColorUtil.getVertexGradientColor(data.colorOffset + 90, data.gradientColors, data.alpha);
                int col3 = ParticleColorUtil.getVertexGradientColor(data.colorOffset + 180, data.gradientColors, data.alpha);
                int col4 = ParticleColorUtil.getVertexGradientColor(data.colorOffset + 270, data.gradientColors, data.alpha);

                bufferBuilder.vertex(data.matrix, 0, data.size, 0).texture(0, 1).color(col1);
                bufferBuilder.vertex(data.matrix, data.size, data.size, 0).texture(1, 1).color(col2);
                bufferBuilder.vertex(data.matrix, data.size, 0, 0).texture(1, 0).color(col3);
                bufferBuilder.vertex(data.matrix, 0, 0, 0).texture(0, 0).color(col4);
            } else {
                int color;
                if (data.module.getColorMode().isSelected("Sync")) {
                    color = ColorUtil.multAlpha(ColorUtil.getClientColor(), data.alpha);
                } else {
                    int[] colors = data.module.getCustomColors();
                    if (colors != null && colors.length > 0) {
                        color = ParticleColorUtil.getWaveColor(colors, data.alpha, data.colorOffset);
                    } else {
                        color = ColorUtil.multAlpha(0xFFFFFFFF, data.alpha);
                    }
                }

                bufferBuilder.vertex(data.matrix, 0, data.size, 0).texture(0, 1).color(color);
                bufferBuilder.vertex(data.matrix, data.size, data.size, 0).texture(1, 1).color(color);
                bufferBuilder.vertex(data.matrix, data.size, 0, 0).texture(1, 0).color(color);
                bufferBuilder.vertex(data.matrix, 0, 0, 0).texture(0, 0).color(color);
            }
            releaseMatrix(data.matrix);
        }

        BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
    }

    private static void renderAmbientTexturedBatch() {
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

        AMBIENT_GROUPS.clear();
        while (!AMBIENT_TEXTURED_PARTICLES.isEmpty()) {
            AmbientTexturedParticleData data = AMBIENT_TEXTURED_PARTICLES.poll();
            AMBIENT_GROUPS.computeIfAbsent(data.texture, k -> new ArrayList<>()).add(data);
        }

        AMBIENT_GROUPS.forEach((texture, particles) -> {
            RenderSystem.setShaderTexture(0, texture);
            BufferBuilder bufferBuilder = Tessellator.getInstance().begin(
                    VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR
            );

            for (AmbientTexturedParticleData data : particles) {
                if (data.useVertexGradient && data.gradientColors != null) {
                    int col1 = ParticleColorUtil.getVertexGradientColor(0, data.gradientColors, data.alpha);
                    int col2 = ParticleColorUtil.getVertexGradientColor(90, data.gradientColors, data.alpha);
                    int col3 = ParticleColorUtil.getVertexGradientColor(180, data.gradientColors, data.alpha);
                    int col4 = ParticleColorUtil.getVertexGradientColor(270, data.gradientColors, data.alpha);

                    bufferBuilder.vertex(data.matrix, 0, data.size, 0).texture(0, 1).color(col1);
                    bufferBuilder.vertex(data.matrix, data.size, data.size, 0).texture(1, 1).color(col2);
                    bufferBuilder.vertex(data.matrix, data.size, 0, 0).texture(1, 0).color(col3);
                    bufferBuilder.vertex(data.matrix, 0, 0, 0).texture(0, 0).color(col4);
                } else {
                    bufferBuilder.vertex(data.matrix, 0, data.size, 0).texture(0, 1).color(data.color);
                    bufferBuilder.vertex(data.matrix, data.size, data.size, 0).texture(1, 1).color(data.color);
                    bufferBuilder.vertex(data.matrix, data.size, 0, 0).texture(1, 0).color(data.color);
                    bufferBuilder.vertex(data.matrix, 0, 0, 0).texture(0, 0).color(data.color);
                }
                releaseMatrix(data.matrix);
            }

            BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        });

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
    }

    private static void renderFireflyBatch() {
        RenderSystem.setShaderTexture(0, Identifier.of("textures/particles/firefly.png"));
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(
                VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR
        );

        while (!FIREFLY_TRAILS.isEmpty()) {
            FireflyTrailData data = FIREFLY_TRAILS.poll();

            bufferBuilder.vertex(data.matrix, 0, -data.size, 0).texture(0f, 1f).color(data.color);
            bufferBuilder.vertex(data.matrix, -data.size, -data.size, 0).texture(1f, 1f).color(data.color);
            bufferBuilder.vertex(data.matrix, -data.size, 0, 0).texture(1f, 0).color(data.color);
            bufferBuilder.vertex(data.matrix, 0, 0, 0).texture(0, 0).color(data.color);
        }

        BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());

        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
    }

    public static void queueAmbientTexturedParticle(MatrixStack matrices, Identifier texture, float size,
                                                    float alpha, int color, boolean useVertexGradient,
                                                    int[] gradientColors, IParticleModule module) {
        AMBIENT_TEXTURED_PARTICLES.add(new AmbientTexturedParticleData(
                acquireMatrix(matrices.peek().getPositionMatrix()),
                texture, size, alpha, color, useVertexGradient, gradientColors, module
        ));
    }

    private static final Queue<AmbientTexturedParticleData> AMBIENT_TEXTURED_PARTICLES = new ConcurrentLinkedQueue<>();

    private record TexturedParticleData(Matrix4f matrix, Identifier texture, float size, float alpha,
                                        int color, boolean useVertexGradient, int[] gradientColors,
                                        IParticleModule module) {
    }

    private record AmbientTexturedParticleData(Matrix4f matrix, Identifier texture, float size, float alpha,
                                               int color, boolean useVertexGradient, int[] gradientColors,
                                               IParticleModule module) {
    }

    private record CubeParticleData(Matrix4f matrix, float size, float alpha, int color) {
    }

    private record PyramidParticleData(Matrix4f matrix, float size, float alpha, int color) {
    }

    private record TextParticleData(Matrix4f matrix, String text, int color) {
    }

    private record BloomParticleData(Matrix4f matrix, float size, float alpha,
                                     boolean useVertexGradient, int[] gradientColors,
                                     IParticleModule module, int colorOffset) {
    }

    private record FireflyTrailData(Matrix4f matrix, float size, int color) {
    }

    private record BubbleParticleData(Matrix4f matrix, Identifier texture, float scale,
                                      int color1, int color2, int color3, int color4) {
    }

    private record GhostParticleData(Matrix4f matrix, Identifier texture, float scale,
                                     int color, String blendMode) {
    }

    private static void renderBubbleBatch() {
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

        BUBBLE_GROUPS.clear();
        while (!BUBBLE_PARTICLES.isEmpty()) {
            BubbleParticleData data = BUBBLE_PARTICLES.poll();
            BUBBLE_GROUPS.computeIfAbsent(data.texture, k -> new ArrayList<>()).add(data);
        }

        BUBBLE_GROUPS.forEach((texture, bubbles) -> {
            RenderSystem.setShaderTexture(0, texture);
            BufferBuilder bufferBuilder = Tessellator.getInstance().begin(
                    VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR
            );

            for (BubbleParticleData data : bubbles) {
                float half = data.scale / 2f;

                bufferBuilder.vertex(data.matrix, -half, half, 0).texture(0, 1).color(data.color1);
                bufferBuilder.vertex(data.matrix, half, half, 0).texture(1, 1).color(data.color2);
                bufferBuilder.vertex(data.matrix, half, -half, 0).texture(1, 0).color(data.color3);
                bufferBuilder.vertex(data.matrix, -half, -half, 0).texture(0, 0).color(data.color4);
                releaseMatrix(data.matrix);
            }

            BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        });

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
    }

    private static void renderGhostBatch() {
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

        GHOST_GROUPS.clear();
        while (!GHOST_PARTICLES.isEmpty()) {
            GhostParticleData data = GHOST_PARTICLES.poll();
            String key = data.texture.toString() + "|" + data.blendMode;
            GHOST_GROUPS.computeIfAbsent(key, k -> new ArrayList<>()).add(data);
        }

        GHOST_GROUPS.forEach((key, ghosts) -> {
            if (ghosts.isEmpty()) return;

            GhostParticleData firstGhost = ghosts.getFirst();
            RenderSystem.setShaderTexture(0, firstGhost.texture);

            switch (firstGhost.blendMode) {
                case "Smoke" ->
                        RenderSystem.blendFunc(GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE_MINUS_SRC_COLOR);
                case "Plasma" ->
                        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
                case null, default -> RenderSystem.defaultBlendFunc();
            }

            BufferBuilder bufferBuilder = Tessellator.getInstance().begin(
                    VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR
            );

            for (GhostParticleData data : ghosts) {
                float half = data.scale / 2f;

                bufferBuilder.vertex(data.matrix, -half, half, 0).texture(0, 1).color(data.color);
                bufferBuilder.vertex(data.matrix, half, half, 0).texture(1, 1).color(data.color);
                bufferBuilder.vertex(data.matrix, half, -half, 0).texture(1, 0).color(data.color);
                bufferBuilder.vertex(data.matrix, -half, -half, 0).texture(0, 0).color(data.color);
            }

            BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        });

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
    }
}
