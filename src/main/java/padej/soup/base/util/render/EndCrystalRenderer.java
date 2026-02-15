package padej.soup.base.util.render;

import lombok.experimental.UtilityClass;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.particle.ParticleColorUtil;
import padej.soup.implement.features.modules.other.EndCrystal;
import padej.soup.mixins.accessor.EndCrystalEntityModelAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.List;

@UtilityClass
public class EndCrystalRenderer implements QuickImports {

    public void drawCrystals(WorldRenderContext context, EndCrystal module) {
        if (!module.isEnabled() || mc.world == null) return;

        MatrixStack matrixStack = context.matrixStack();

        VertexConsumerProvider.Immediate vertexConsumers = mc.getBufferBuilders().getEntityVertexConsumers();

        renderPhantomCrystals(matrixStack, vertexConsumers, 15728880, null, module);

        vertexConsumers.draw();
    }

    public void renderCrystal(net.minecraft.client.render.entity.state.EndCrystalEntityRenderState state,
                              MatrixStack matrixStack,
                              int light,
                              net.minecraft.client.render.entity.model.EndCrystalEntityModel model,
                              VertexConsumerProvider vertexConsumerProvider,
                              EndCrystal module) {
        if (module.getCrystalModel() == null) {
            module.setCrystalModel(model);
        }

        matrixStack.push();

        float baseYOffset = -0.5f + module.getYOffset();
        matrixStack.translate(0.0f, baseYOffset, 0.0f);

        matrixStack.translate(0.0f, 0.5f, 0.0f);

        float scale = module.getSize();
        matrixStack.scale(scale, scale, scale);

        matrixStack.translate(0.0f, -0.5f, 0.0f);

        EndCrystalEntityModelAccessor accessor = (EndCrystalEntityModelAccessor) model;
        ModelPart outerGlass = accessor.getOuterGlass();

        float originalAge = state.age;
        state.age *= module.getAnimationSpeed();

        model.setAngles(state);

        state.age = originalAge;

        Vec3d crystalPos = new Vec3d(state.x, state.y, state.z);
        module.trackCrystal(crystalPos, outerGlass.yaw, outerGlass.pivotY);

        RenderLayer renderLayer = RenderLayer.getBeaconBeam(Identifier.ofVanilla("textures/entity/alt_crystal.png"),
                true);

        VertexConsumer vertexConsumer = vertexConsumerProvider.getBuffer(renderLayer);

        ModelPart base = accessor.getBase();
        ModelPart innerGlass = accessor.getInnerGlass();
        ModelPart cube = accessor.getCube();

        int baseOffset = (int) ((state.x + state.y + state.z) * 100) % 360;

        if (module.isVertexMode()) {
            int color = getColor(baseOffset, module);
            base.render(matrixStack, vertexConsumer, light, OverlayTexture.DEFAULT_UV, color);

            if (module.isOuterGlassVisible()) {
                color = getColor(baseOffset + 90, module);
                matrixStack.push();
                outerGlass.rotate(matrixStack);
                outerGlass.renderCuboids(matrixStack.peek(), vertexConsumer, light, OverlayTexture.DEFAULT_UV, color);
                matrixStack.pop();
            }

            if (module.isInnerGlassVisible()) {
                color = getColor(baseOffset + 180, module);
                matrixStack.push();
                outerGlass.rotate(matrixStack);
                innerGlass.rotate(matrixStack);
                innerGlass.renderCuboids(matrixStack.peek(), vertexConsumer, light, OverlayTexture.DEFAULT_UV, color);
                matrixStack.pop();
            }

            if (module.isCubeVisible()) {
                color = getColor(baseOffset + 270, module);
                matrixStack.push();
                outerGlass.rotate(matrixStack);
                innerGlass.rotate(matrixStack);
                cube.rotate(matrixStack);
                cube.renderCuboids(matrixStack.peek(), vertexConsumer, light, OverlayTexture.DEFAULT_UV, color);
                matrixStack.pop();
            }
        } else {
            int color = getColor(baseOffset, module);

            base.visible = true;
            outerGlass.visible = module.isOuterGlassVisible();
            innerGlass.visible = module.isInnerGlassVisible();
            cube.visible = module.isCubeVisible();

            model.render(matrixStack, vertexConsumer, light, OverlayTexture.DEFAULT_UV, color);

            outerGlass.visible = true;
            innerGlass.visible = true;
            cube.visible = true;
        }

        matrixStack.pop();
    }

    public void renderPhantomCrystals(MatrixStack matrixStack,
                                      VertexConsumerProvider vertexConsumerProvider,
                                      int light,
                                      net.minecraft.client.render.entity.model.EndCrystalEntityModel model,
                                      EndCrystal module) {
        List<EndCrystal.PhantomCrystal> phantomCrystals = module.getPhantomCrystals();

        phantomCrystals.removeIf(EndCrystal.PhantomCrystal::isFinished);

        net.minecraft.client.render.entity.model.EndCrystalEntityModel renderModel = model != null ? model : module.getCrystalModel();
        if (renderModel == null) return;

        for (EndCrystal.PhantomCrystal phantom : phantomCrystals) {
            renderPhantomCrystal(phantom, matrixStack, vertexConsumerProvider, light, renderModel, module);
        }
    }

    private void renderPhantomCrystal(EndCrystal.PhantomCrystal phantom,
                                      MatrixStack matrixStack,
                                      VertexConsumerProvider vertexConsumerProvider,
                                      int light,
                                      net.minecraft.client.render.entity.model.EndCrystalEntityModel model,
                                      EndCrystal module) {
        if (phantom.isFinished()) return;

        matrixStack.push();

        Vec3d cameraPos = mc.gameRenderer.getCamera().getPos();
        matrixStack.translate(
                phantom.pos.x - cameraPos.x,
                phantom.pos.y - cameraPos.y,
                phantom.pos.z - cameraPos.z
        );

        double animationProgress = phantom.animation.getOutput();

        float alphaFade = 1.0f - (float) animationProgress;

        float scaleMultiplier = module.getBreakScaleMultiplier();
        float baseScale = module.getSize();
        float totalScale = baseScale * (1.0f + scaleMultiplier * (float) animationProgress);

        float baseYOffset = -0.5f + module.getYOffset();
        matrixStack.translate(0.0f, baseYOffset, 0.0f);

        matrixStack.translate(0.0f, 0.5f, 0.0f);

        matrixStack.scale(totalScale, totalScale, totalScale);

        matrixStack.translate(0.0f, -0.5f, 0.0f);

        EndCrystalEntityModelAccessor accessor = (EndCrystalEntityModelAccessor) model;
        ModelPart outerGlass = accessor.getOuterGlass();

        outerGlass.pivotY = phantom.outerGlassPivotY;
        outerGlass.yaw = phantom.outerGlassYaw;

        RenderLayer renderLayer = RenderLayer.getBeaconBeam(Identifier.ofVanilla("textures/entity/alt_crystal.png"),
                true);

        VertexConsumer vertexConsumer = vertexConsumerProvider.getBuffer(renderLayer);

        ModelPart base = accessor.getBase();
        ModelPart innerGlass = accessor.getInnerGlass();
        ModelPart cube = accessor.getCube();

        int baseOffset = (int) ((phantom.pos.x + phantom.pos.y + phantom.pos.z) * 100) % 360;

        if (module.isVertexMode()) {
            int color = applyAlphaFade(getColor(baseOffset, module), alphaFade);
            base.render(matrixStack, vertexConsumer, light, OverlayTexture.DEFAULT_UV, color);

            if (module.isOuterGlassVisible()) {
                color = applyAlphaFade(getColor(baseOffset + 90, module), alphaFade);
                matrixStack.push();
                outerGlass.rotate(matrixStack);
                outerGlass.renderCuboids(matrixStack.peek(), vertexConsumer, light, OverlayTexture.DEFAULT_UV, color);
                matrixStack.pop();
            }

            if (module.isInnerGlassVisible()) {
                color = applyAlphaFade(getColor(baseOffset + 180, module), alphaFade);
                matrixStack.push();
                outerGlass.rotate(matrixStack);
                innerGlass.rotate(matrixStack);
                innerGlass.renderCuboids(matrixStack.peek(), vertexConsumer, light, OverlayTexture.DEFAULT_UV, color);
                matrixStack.pop();
            }

            if (module.isCubeVisible()) {
                color = applyAlphaFade(getColor(baseOffset + 270, module), alphaFade);
                matrixStack.push();
                outerGlass.rotate(matrixStack);
                innerGlass.rotate(matrixStack);
                cube.rotate(matrixStack);
                cube.renderCuboids(matrixStack.peek(), vertexConsumer, light, OverlayTexture.DEFAULT_UV, color);
                matrixStack.pop();
            }
        } else {
            int color = applyAlphaFade(getColor(baseOffset, module), alphaFade);

            base.visible = true;
            outerGlass.visible = module.isOuterGlassVisible();
            innerGlass.visible = module.isInnerGlassVisible();
            cube.visible = module.isCubeVisible();

            model.render(matrixStack, vertexConsumer, light, OverlayTexture.DEFAULT_UV, color);

            outerGlass.visible = true;
            innerGlass.visible = true;
            cube.visible = true;
        }

        matrixStack.pop();
    }

    private int getColor(int angleOffset, EndCrystal module) {
        if (module.isSyncMode()) {
            return ColorUtil.getClientColor();
        } else {
            int[] colors = module.getCustomColors();
            if (colors == null || colors.length == 0) {
                return 0xFFFFFFFF;
            }

            if (module.isWaveMode()) {
                return ParticleColorUtil.getWaveColor(colors, 1.0f);
            } else if (module.isVertexMode()) {
                return ParticleColorUtil.getVertexGradientColor(angleOffset, colors, 1.0f);
            }

            return colors[0];
        }
    }

    private int applyAlphaFade(int color, float fade) {
        int alpha = (color >> 24) & 0xFF;
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;

        int newAlpha = (int) (alpha * Math.max(0.0f, Math.min(1.0f, fade)));

        return (newAlpha << 24) | (red << 16) | (green << 8) | blue;
    }
}
