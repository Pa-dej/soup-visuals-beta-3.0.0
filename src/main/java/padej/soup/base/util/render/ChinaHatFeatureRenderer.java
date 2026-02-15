package padej.soup.base.util.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import padej.soup.api.repository.friend.FriendUtils;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.entity.VisibleUtils;
import padej.soup.core.server.ServerConfigManager;
import padej.soup.implement.features.modules.visuals.ChinaHat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class ChinaHatFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> implements QuickImports {
    private static final java.util.Map<Integer, PlayerEntity> PLAYER_CACHE = new java.util.HashMap<>();
    private static long lastCacheUpdate = 0;
    private static final long CACHE_REFRESH_MS = 1000;

    public ChinaHatFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        if (!ChinaHat.getInstance().isEnabled()) return;

        long currentTime = System.currentTimeMillis();
        if (currentTime - lastCacheUpdate > CACHE_REFRESH_MS) {
            updatePlayerCache();
            lastCacheUpdate = currentTime;
        }

        PlayerEntity player = null;

        if (state.id == mc.player.getId()) {
            player = mc.player;
        } else {
            if (!ChinaHat.getInstance().getRenderOnFriends().isValue()) return;

            player = PLAYER_CACHE.get(state.id);
            if (player == null) return;
        }

        if (player == null) return;

        VisibleUtils.VisibilityLevel level =
            VisibleUtils.getVisibilityLevel(player);
        if (!ServerConfigManager.showChinaHat(level.name())) return;

        matrices.push();

        PlayerEntityModel playerModel = this.getContextModel();
        ModelPart head = playerModel.getHead();

        head.rotate(matrices);

        ItemStack headItem = player.getEquippedStack(EquipmentSlot.HEAD);
        float offset = headItem.isEmpty() ? -0.72f : -0.78f;

        matrices.translate(0, offset, 0);

        float rotationSpeed = ChinaHat.getInstance().getRotationSpeed().getValue();
        if (rotationSpeed != 0.0f) {
            float rotationAngle = (System.currentTimeMillis() % 360000L) / 1000.0f * rotationSpeed * 360.0f;
            matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(rotationAngle));
        }

        renderHatGeometry(matrices, vertexConsumers);

        matrices.pop();
    }

    private void renderHatGeometry(MatrixStack matrices, VertexConsumerProvider vertexConsumers) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        ChinaHat module = ChinaHat.getInstance();

        VertexConsumer vertexConsumer = vertexConsumers.getBuffer(ChinaHatBatchRenderer.HAT_LAYER);

        int step = 9;
        float centerY = 0.0f;
        float brimY = 0.3f;
        float radius = 0.65f;

        for (int i = 0; i < 360; i += step) {
            float angle1 = i * MathHelper.RADIANS_PER_DEGREE;
            float angle2 = (i + step) * MathHelper.RADIANS_PER_DEGREE;

            float x1 = MathHelper.sin(angle1) * radius;
            float z1 = -MathHelper.cos(angle1) * radius;
            float x2 = MathHelper.sin(angle2) * radius;
            float z2 = -MathHelper.cos(angle2) * radius;

            int color1 = getHatGradientColor(i, module);
            int color2 = getHatGradientColor(i + step, module);
            int centerColor = getHatGradientColor(i, module);

            int alphaColor1 = (color1 & 0x00FFFFFF) | ((int) (module.getEdgeAlpha().getValue() * 255) << 24);
            int alphaColor2 = (color2 & 0x00FFFFFF) | ((int) (module.getEdgeAlpha().getValue() * 255) << 24);
            int alphaCenterColor = (centerColor & 0x00FFFFFF) | ((int) (module.getCenterAlpha().getValue() * 255) << 24);

            vertexConsumer.vertex(matrix, 0, centerY, 0).color(alphaCenterColor);
            vertexConsumer.vertex(matrix, x1, brimY, z1).color(alphaColor1);
            vertexConsumer.vertex(matrix, x2, brimY, z2).color(alphaColor2);
        }

        for (int i = 0; i < 360; i += step) {
            float angle1 = i * MathHelper.RADIANS_PER_DEGREE;
            float angle2 = (i + step) * MathHelper.RADIANS_PER_DEGREE;

            float x1 = MathHelper.sin(angle1) * radius;
            float z1 = -MathHelper.cos(angle1) * radius;
            float x2 = MathHelper.sin(angle2) * radius;
            float z2 = -MathHelper.cos(angle2) * radius;

            int color1 = ColorUtil.darker(getHatGradientColor(i, module), 4);
            int color2 = ColorUtil.darker(getHatGradientColor(i + step, module), 4);
            int centerColor = ColorUtil.darker(getHatGradientColor(i, module));

            int alphaColor1 = (color1 & 0x00FFFFFF) | ((int) (module.getEdgeAlpha().getValue() * 255) << 24);
            int alphaColor2 = (color2 & 0x00FFFFFF) | ((int) (module.getEdgeAlpha().getValue() * 255) << 24);
            int alphaCenterColor = (centerColor & 0x00FFFFFF) | ((int) (module.getCenterAlpha().getValue() * 255) << 24);

            vertexConsumer.vertex(matrix, x2, brimY, z2).color(alphaColor2);
            vertexConsumer.vertex(matrix, x1, brimY, z1).color(alphaColor1);
            vertexConsumer.vertex(matrix, 0, centerY, 0).color(alphaCenterColor);
        }

        renderHatOutline(matrices, module, step, radius, brimY);
    }

    private void renderHatOutline(MatrixStack matrices, ChinaHat module, int step, float radius, float brimY) {
        if (mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen
                || mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen) {
            return;
        }

        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);

        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.setShader(ShaderProgramKeys.RENDERTYPE_LINES);
        RenderSystem.lineWidth(4.0f);

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.LINES, VertexFormats.LINES);
        MatrixStack.Entry entry = matrices.peek();

        for (int i = 0; i < 360; i += step) {
            float x1 = MathHelper.sin(i * MathHelper.RADIANS_PER_DEGREE) * radius;
            float z1 = -MathHelper.cos(i * MathHelper.RADIANS_PER_DEGREE) * radius;

            float x2 = MathHelper.sin((i + step) * MathHelper.RADIANS_PER_DEGREE) * radius;
            float z2 = -MathHelper.cos((i + step) * MathHelper.RADIANS_PER_DEGREE) * radius;

            Vector3f start = new Vector3f(x1, brimY, z1);
            Vector3f end = new Vector3f(x2, brimY, z2);

            int color1 = getHatGradientColor(i, module);
            int color2 = getHatGradientColor(i + step, module);
            int darkerColor1 = ColorUtil.darker(color1) | 0xFF000000;
            int darkerColor2 = ColorUtil.darker(color2) | 0xFF000000;

            Render3DUtil.vertexLine(entry, buffer, start, end, darkerColor1, darkerColor2);
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.lineWidth(1.0f);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private int getHatGradientColor(float angle, ChinaHat module) {
        int[] customColors = module.getCustomColors();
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

    private static void updatePlayerCache() {
        PLAYER_CACHE.clear();
        if (mc.world != null) {
            for (PlayerEntity player : mc.world.getPlayers()) {
                if (FriendUtils.isFriend(player)) {
                    PLAYER_CACHE.put(player.getId(), player);
                }
            }
        }
    }

}
