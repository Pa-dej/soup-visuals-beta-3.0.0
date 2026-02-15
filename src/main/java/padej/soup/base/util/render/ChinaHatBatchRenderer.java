package padej.soup.base.util.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ChinaHatBatchRenderer implements QuickImports {
    private static final ConcurrentLinkedQueue<HatRenderData> HAT_QUEUE = new ConcurrentLinkedQueue<>();

    private static final ConcurrentLinkedQueue<OutlineLineData> OUTLINE_QUEUE = new ConcurrentLinkedQueue<>();

    private static final Map<Long, Integer> COLOR_INTERPOLATION_CACHE = new HashMap<>();

    public static final RenderLayer HAT_LAYER = RenderLayer.of(
            "china_hat_batch",
            VertexFormats.POSITION_COLOR,
            VertexFormat.DrawMode.TRIANGLES,
            1536,
            RenderLayer.MultiPhaseParameters.builder()
                    .program(RenderPhase.POSITION_COLOR_PROGRAM)
                    .transparency(RenderPhase.TRANSLUCENT_TRANSPARENCY)
                    .build(false)
    );

    public static void queueHat(MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                                int step, float centerY, float brimY, float radius,
                                float centerAlpha, float edgeAlpha, int[] gradientColors) {
        Matrix4f positionMatrix = new Matrix4f(matrices.peek().getPositionMatrix());

        HAT_QUEUE.add(new HatRenderData(
            positionMatrix, vertexConsumers, step, centerY, brimY, radius, centerAlpha, edgeAlpha, gradientColors
        ));
    }

    public static void renderBatches() {
        if (HAT_QUEUE.isEmpty()) return;

        while (!HAT_QUEUE.isEmpty()) {
            HatRenderData data = HAT_QUEUE.poll();
            renderSingleHat(data);
        }

        renderBatchedOutlines();
    }

    private static void renderSingleHat(HatRenderData data) {
        Matrix4f matrix = data.positionMatrix;
        VertexConsumer vertexConsumer = data.vertexConsumers.getBuffer(ChinaHatBatchRenderer.HAT_LAYER);

        for (int i = 0; i < 360; i += data.step) {
            float angle1 = i * MathHelper.RADIANS_PER_DEGREE;
            float angle2 = (i + data.step) * MathHelper.RADIANS_PER_DEGREE;

            float x1 = MathHelper.sin(angle1) * data.radius;
            float z1 = -MathHelper.cos(angle1) * data.radius;
            float x2 = MathHelper.sin(angle2) * data.radius;
            float z2 = -MathHelper.cos(angle2) * data.radius;

            int color1 = getGradientColor(i, data.gradientColors);
            int color2 = getGradientColor(i + data.step, data.gradientColors);
            int centerColor = getGradientColor(i, data.gradientColors);

            int alphaColor1 = (color1 & 0x00FFFFFF) | ((int) (data.edgeAlpha * 255) << 24);
            int alphaColor2 = (color2 & 0x00FFFFFF) | ((int) (data.edgeAlpha * 255) << 24);
            int alphaCenterColor = (centerColor & 0x00FFFFFF) | ((int) (data.centerAlpha * 255) << 24);

            vertexConsumer.vertex(matrix, 0, data.centerY, 0).color(alphaCenterColor);
            vertexConsumer.vertex(matrix, x1, data.brimY, z1).color(alphaColor1);
            vertexConsumer.vertex(matrix, x2, data.brimY, z2).color(alphaColor2);
        }

        for (int i = 0; i < 360; i += data.step) {
            float angle1 = i * MathHelper.RADIANS_PER_DEGREE;
            float angle2 = (i + data.step) * MathHelper.RADIANS_PER_DEGREE;

            float x1 = MathHelper.sin(angle1) * data.radius;
            float z1 = -MathHelper.cos(angle1) * data.radius;
            float x2 = MathHelper.sin(angle2) * data.radius;
            float z2 = -MathHelper.cos(angle2) * data.radius;

            int color1 = ColorUtil.darker(getGradientColor(i, data.gradientColors), 4);
            int color2 = ColorUtil.darker(getGradientColor(i + data.step, data.gradientColors), 4);
            int centerColor = ColorUtil.darker(getGradientColor(i, data.gradientColors));

            int alphaColor1 = (color1 & 0x00FFFFFF) | ((int) (data.edgeAlpha * 255) << 24);
            int alphaColor2 = (color2 & 0x00FFFFFF) | ((int) (data.edgeAlpha * 255) << 24);
            int alphaCenterColor = (centerColor & 0x00FFFFFF) | ((int) (data.centerAlpha * 255) << 24);

            vertexConsumer.vertex(matrix, x2, data.brimY, z2).color(alphaColor2);
            vertexConsumer.vertex(matrix, x1, data.brimY, z1).color(alphaColor1);
            vertexConsumer.vertex(matrix, 0, data.centerY, 0).color(alphaCenterColor);
        }

        queueOutlineLines(data);
    }

    private static void queueOutlineLines(HatRenderData data) {
        if (mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen
            || mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen) {
            return;
        }

        for (int i = 0; i < 360; i += data.step) {
            float x1 = MathHelper.sin(i * MathHelper.RADIANS_PER_DEGREE) * data.radius;
            float z1 = -MathHelper.cos(i * MathHelper.RADIANS_PER_DEGREE) * data.radius;

            float x2 = MathHelper.sin((i + data.step) * MathHelper.RADIANS_PER_DEGREE) * data.radius;
            float z2 = -MathHelper.cos((i + data.step) * MathHelper.RADIANS_PER_DEGREE) * data.radius;

            Vector3f start = new Vector3f(x1, data.brimY, z1);
            Vector3f end = new Vector3f(x2, data.brimY, z2);

            int color1 = getGradientColor(i, data.gradientColors);
            int color2 = getGradientColor(i + data.step, data.gradientColors);
            int darkerColor1 = ColorUtil.darker(color1) | 0xFF000000;
            int darkerColor2 = ColorUtil.darker(color2) | 0xFF000000;

            OUTLINE_QUEUE.add(new OutlineLineData(data.positionMatrix, start, end, darkerColor1, darkerColor2));
        }
    }

    private static void renderBatchedOutlines() {
        if (OUTLINE_QUEUE.isEmpty()) return;

        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);

        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.setShader(ShaderProgramKeys.RENDERTYPE_LINES);
        RenderSystem.lineWidth(4.0f);

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.LINES, VertexFormats.LINES);

        while (!OUTLINE_QUEUE.isEmpty()) {
            OutlineLineData lineData = OUTLINE_QUEUE.poll();

            MatrixStack tempStack = new MatrixStack();
            tempStack.peek().getPositionMatrix().set(lineData.positionMatrix);
            MatrixStack.Entry entry = tempStack.peek();

            Render3DUtil.vertexLine(entry, buffer, lineData.start, lineData.end, lineData.colorStart, lineData.colorEnd);
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.lineWidth(1.0f);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static int getGradientColor(float angle, int[] customColors) {
        if (customColors != null && customColors.length > 0) {
            float normalizedAngle = angle % 360.0f;
            if (normalizedAngle < 0) normalizedAngle += 360.0f;

            float degreesPerColor = 360.0f / customColors.length;
            int colorIndex1 = (int) (normalizedAngle / degreesPerColor) % customColors.length;
            int colorIndex2 = (colorIndex1 + 1) % customColors.length;

            float factor = (normalizedAngle % degreesPerColor) / degreesPerColor;

            int color1 = customColors[colorIndex1];
            int color2 = customColors[colorIndex2];

            return interpolateColor(color1, color2, factor);
        }

        return ColorUtil.getClientColor();
    }

    private static int interpolateColor(int color1, int color2, float factor) {
        int quantizedFactor = (int) (factor * 100);
        long key = ((long) color1 << 32) | (color2 & 0xFFFFFFFFL) | ((long) quantizedFactor << 48);

        Integer cached = COLOR_INTERPOLATION_CACHE.get(key);
        if (cached != null) {
            return cached;
        }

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

        int result = (a << 24) | (r << 16) | (g << 8) | b;

        if (COLOR_INTERPOLATION_CACHE.size() < 10000) {
            COLOR_INTERPOLATION_CACHE.put(key, result);
        }

        return result;
    }

    private record HatRenderData(Matrix4f positionMatrix, VertexConsumerProvider vertexConsumers,
                                 int step, float centerY, float brimY, float radius,
                                 float centerAlpha, float edgeAlpha, int[] gradientColors) {
    }

    private record OutlineLineData(Matrix4f positionMatrix, Vector3f start, Vector3f end,
                                   int colorStart, int colorEnd) {
    }
}
