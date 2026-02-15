package padej.soup.base.util.render;

import lombok.experimental.UtilityClass;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.entity.PlayerIntersectionUtil;
import padej.soup.base.util.entity.VisibleUtils;
import padej.soup.core.Main;
import padej.soup.core.server.ServerLimitCfg;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import padej.soup.implement.features.modules.hud.TargetHud;

import java.util.List;
import java.util.stream.StreamSupport;

@UtilityClass
public class TargetHudRenderer implements QuickImports {

    public void renderStyleZenith(DrawContext context, LivingEntity target, float x, float y, float width, float height, float health) {
        MatrixStack matrix = context.getMatrices();
        FontRenderer font = Fonts.getSize(18);
        float hp = PlayerIntersectionUtil.getHealth(target);
        float widthHp = 61;
        String stringHp = ServerLimitCfg.showHp(target) ? PlayerIntersectionUtil.getHealthString(hp) : "??";

        blur.render(ShapeProperties.create(matrix, x, y, width, height).round(3).softness(1)
                .thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(TargetHud.getInstance().backAlpha.getValue())).build());

        String displayName = VisibleUtils.getDisplayName(target);

        if (font.getStringWidth(displayName) > 60) {
            ScissorManager scissorManager = Main.getInstance().getScissorManager();
            scissorManager.push(matrix.peek().getPositionMatrix(), x, y, width - 1, height);
            font.drawString(matrix, displayName, x + 34, y + 8, ColorUtil.getText());
            scissorManager.pop();
        } else {
            font.drawString(matrix, displayName, x + 34, y + 8, ColorUtil.getText());
        }

        rectangle.render(ShapeProperties.create(matrix, x + 34, y + 27F, widthHp, 2F)
                .round(0.75F).color(0xFF060712).build());

        rectangle.render(ShapeProperties.create(matrix, x + 34, y + 27F, health, 2F)
                .softness(4).round(1).color(ColorUtil.roundClientColor(0.2F)).build());
        rectangle.render(ShapeProperties.create(matrix, x + 34, y + 27F, health, 2F)
                .round(0.75F).color(ColorUtil.roundClientColor(1)).build());

        float textWidth = Fonts.getSize(14).getStringWidth(stringHp);
        Fonts.getSize(14).drawString(matrix, stringHp, x + MathHelper.clamp(34 + health - textWidth / 2, 34, 95 - textWidth), y + 21, ColorUtil.getText());

        if (VisibleUtils.shouldShowSkin(target)) {
            renderFace(context, target, x + 5, y + 5.5F, 3, 25);
        } else if (VisibleUtils.isPartiallyVisible(target)) {
            renderBlurFace(context, target, x + 5, y + 5.5F, 3, 25);
        }
        if (ServerLimitCfg.showItems()) {
            TargetHudRenderer.renderArmorStyleZenith(context, target, x, y, width);
        }
    }

    public void renderArmorStyleZenith(DrawContext context, LivingEntity target, float x, float y, float hudWidth) {
        List<ItemStack> items = StreamSupport.stream(target.getEquippedItems().spliterator(), false)
                .filter(s -> !s.isEmpty()).toList();

        if (!items.isEmpty()) {
            MatrixStack matrix = context.getMatrices();
            float armorX = x + hudWidth / 2F - items.size() * 5.5F;
            float armorY = y - 13;
            float itemX = -10.5F;

            matrix.push();
            matrix.translate(armorX, armorY, -200);
            blur.render(ShapeProperties.create(matrix, 0, 0, items.size() * 11, 11).round(2.5F).softness(1)
                    .thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(TargetHud.getInstance().backAlpha.getValue())).build());

            for (ItemStack stack : items) {
                Render2DUtil.defaultDrawStack(context, stack, itemX += 11, 0.5F, false, ServerLimitCfg.showItemsOverlay(), 0.5F);
            }
            matrix.pop();
        }
    }

    public void renderStyleAres(DrawContext context, LivingEntity target, float x, float y, float width, float height, float health) {
        MatrixStack matrix = context.getMatrices();
        FontRenderer font = Fonts.getSize(18, Fonts.Type.INTER_BOLD);
        float hp = PlayerIntersectionUtil.getHealth(target);
        float widthHp = 68;
        String stringHp = "HP: " + (ServerLimitCfg.showHp(target) ? PlayerIntersectionUtil.getHealthString(hp) : "??");

        float healthBarWidth = health * widthHp / 61f;

        blur.render(ShapeProperties.create(matrix, x, y, width, height).round(7).softness(1)
                .thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(TargetHud.getInstance().backAlpha.getValue())).build());

        String displayName = VisibleUtils.getDisplayName(target);

        if (font.getStringWidth(displayName) > 60) {
            ScissorManager scissorManager = Main.getInstance().getScissorManager();
            scissorManager.push(matrix.peek().getPositionMatrix(), x, y, width - 1, height);
            font.drawString(matrix, displayName, x + 48, y + 8, ColorUtil.getText());
            scissorManager.pop();
        } else {
            font.drawString(matrix, displayName, x + 48, y + 7, ColorUtil.getText());
        }

        float barX = x + 48;
        float barY = y + 32;
        float barHeight = 9;
        rectangle.render(ShapeProperties.create(matrix, barX, barY, widthHp, barHeight)
                .round(1.5f).color(ColorUtil.getMainGuiColor()).build());

        rectangle.render(ShapeProperties.create(matrix, barX - 1, barY - 1, healthBarWidth + 2, barHeight + 2).softness(10).round(2)
                .color(ColorUtil.roundClientColor(0.2F)).build());
        rectangle.render(ShapeProperties.create(matrix, barX, barY, healthBarWidth, barHeight).round(2)
                .color(ColorUtil.roundClientColor(1)).build());

        Fonts.getSize(16, Fonts.Type.INTER_BOLD).drawString(matrix, stringHp, x + 48, y + 20.5f, ColorUtil.getText());

        if (VisibleUtils.shouldShowSkin(target)) {
            renderFace(context, target, x + 3, y + 3, 6, 40);
        } else if (VisibleUtils.isPartiallyVisible(target)) {
            renderBlurFace(context, target, x + 3, y + 3, 6, 40);
        }
    }

    private void renderFace(DrawContext context, LivingEntity target, float x, float y, float round, float size) {
        EntityRenderer<? super LivingEntity, ?> baseRenderer = mc.getEntityRenderDispatcher().getRenderer(target);
        if (!(baseRenderer instanceof LivingEntityRenderer<?, ?, ?>)) {
            return;
        }

        LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?> renderer =
                (LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>) baseRenderer;
        LivingEntityRenderState state = renderer.getAndUpdateRenderState(target, tickCounter.getTickDelta(false));
        Identifier textureLocation = renderer.getTexture(state);

        float hurtScale = 1.0f;
        if (target.hurtTime > 0) {
            float hurtProgress = target.hurtTime / 10.0f;
            hurtScale = (float) (1.0f - (0.075f * Math.sin(hurtProgress * Math.PI)));
        }

        MatrixStack matrix = context.getMatrices();
        matrix.push();

        float centerX = x + size / 2f;
        float centerY = y + size / 2f;
        matrix.translate(centerX, centerY, 0);
        matrix.scale(hurtScale, hurtScale, 1.0f);
        matrix.translate(-centerX, -centerY, 0);

        Render2DUtil.drawHead(context, textureLocation, x, y, size, round,
                ColorUtil.getRect(1), ColorUtil.multRed(-1, 1 + target.hurtTime / 4F));

        matrix.pop();
    }

    private void renderBlurFace(DrawContext context, LivingEntity target, float x, float y, float round, float size) {
        MatrixStack matrix = context.getMatrices();

        float hurtScale = 1.0f;
        if (target.hurtTime > 0) {
            float hurtProgress = target.hurtTime / 10.0f;
            hurtScale = (float) (1.0f - (0.075f * Math.sin(hurtProgress * Math.PI)));
        }

        matrix.push();

        float centerX = x + size / 2f;
        float centerY = y + size / 2f;
        matrix.translate(centerX, centerY, 0);
        matrix.scale(hurtScale, hurtScale, 1.0f);
        matrix.translate(-centerX, -centerY, 0);

        int blurColor = ColorUtil.multRed(ColorUtil.getRect(0.2F), 1 + target.hurtTime / 4F);
        blur.render(ShapeProperties.create(matrix, x, y, size, size)
                .round(round)
                .softness(1)
                .thickness(2)
                .color(blurColor)
                .outlineColor(ColorUtil.getOutline())
                .build());

        matrix.pop();
    }
}