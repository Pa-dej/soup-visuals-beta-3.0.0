package padej.soup.base.util.render;

import lombok.experimental.UtilityClass;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import padej.soup.implement.features.modules.hud.HotBar;

@UtilityClass
public class HotBarStatusRenderer implements QuickImports {

    public void renderHealthBar(DrawContext context, int x, int y, int width, int height, int radius, float health, float maxHealth, float absorption) {
        float healthProgress = Math.min(health / maxHealth, 1.0F);
        int healthFilledWidth = (int)(width * healthProgress);

        MatrixStack matrices = context.getMatrices();
        blur.render(ShapeProperties.create(matrices, x, y, width, height)
                .round(radius).thickness(2).softness(1)
                .outlineColor(ColorUtil.getOutline())
                .color(ColorUtil.getRect(0.7F)).build());

        if (healthFilledWidth > 0) {
            int colorStart = ColorUtil.multDark(0xFFFF3333, 0.6F);
            int colorEnd = 0xFFFF5555;

            if (HotBar.getInstance().getBarsGlow().isValue()) {
                rectangle.render(ShapeProperties.create(matrices, x, y, healthFilledWidth, height)
                        .round(radius)
                        .softness(10)
                        .color(ColorUtil.multAlpha(colorEnd, 0.2F))
                        .build());
            }

            rectangle.render(ShapeProperties.create(matrices, x + 1, y + 1, healthFilledWidth - 2, height - 2)
                    .round(radius - 0.5F)
                    .color(colorStart, colorEnd, colorEnd, colorStart)
                    .build());
        }

        if (absorption > 0) {
            float maxAbsorption = mc.player != null ? mc.player.getMaxAbsorption() : 20.0F;

            float absorptionProgress = maxAbsorption > 0 ? Math.min(absorption / maxAbsorption, 1.0F) : 0;
            int absorptionWidth = (int)(width * absorptionProgress);

            if (absorptionWidth > 0) {
                int absColorStart = ColorUtil.multDark(0xFFFFAA00, 0.6F);
                int absColorEnd = 0xFFFFDD33;

                if (HotBar.getInstance().getBarsGlow().isValue()) {
                    rectangle.render(ShapeProperties.create(matrices, x, y, absorptionWidth, height)
                            .round(radius)
                            .softness(10)
                            .color(ColorUtil.multAlpha(absColorEnd, 0.2F))
                            .build());
                }

                rectangle.render(ShapeProperties.create(matrices, x + 1, y + 1, absorptionWidth - 2, height - 2)
                        .round(radius - 0.5F)
                        .color(absColorStart, absColorEnd, absColorEnd, absColorStart)
                        .build());
            }
        }

        if (HotBar.getInstance().getBarsText().isValue()) {
            float totalHealth = health + absorption;
            String text = String.format("%.1f", totalHealth);
            float textHeight = 12.0F;
            float textY = y + (height - textHeight) / 2.0F;
            Fonts.getSize(12, Fonts.Type.INTER_BOLD)
                    .drawCenteredString(matrices, text, x + width / 2.0F, textY + 5, ColorUtil.getText());
        }

        image.setTexture("textures/hotbar/hp.png")
                .render(ShapeProperties
                        .create(matrices, x + 2, y + 1.5f, 6, 6)
                        .color(ColorUtil.getText())
                        .build()
                );
    }

    public void renderArmorBar(DrawContext context, int x, int y, int width, int height, int radius, float armor) {
        float progress = Math.min(armor / 20.0F, 1.0F);
        int filledWidth = (int)(width * progress);

        MatrixStack matrices = context.getMatrices();
        blur.render(ShapeProperties.create(matrices, x, y, width, height)
                .round(radius).thickness(2).softness(1)
                .outlineColor(ColorUtil.getOutline())
                .color(ColorUtil.getRect(0.7F)).build());

        if (filledWidth > 0) {
            int colorStart = ColorUtil.multDark(0xFF4488FF, 0.6F);
            int colorEnd = 0xFF66AAFF;

            if (HotBar.getInstance().getBarsGlow().isValue()) {
                rectangle.render(ShapeProperties.create(matrices, x, y, filledWidth, height)
                        .round(radius)
                        .softness(10)
                        .color(ColorUtil.multAlpha(colorEnd, 0.2F))
                        .build());
            }

            rectangle.render(ShapeProperties.create(matrices, x + 1, y + 1, filledWidth - 2, height - 2)
                    .round(radius - 0.5F)
                    .color(colorStart, colorEnd, colorEnd, colorStart)
                    .build());
        }

        if (HotBar.getInstance().getBarsText().isValue()) {
            String text = String.format("%.0f", armor);
            float textHeight = 12.0F;
            float textY = y + (height - textHeight) / 2.0F;
            Fonts.getSize(12, Fonts.Type.INTER_BOLD)
                    .drawCenteredString(matrices, text, x + width / 2.0F, textY + 4.5f, ColorUtil.getText());
        }

        image.setTexture("textures/hotbar/armor.png")
                .render(ShapeProperties
                        .create(matrices, x + 2, y + 1.5f, 6, 6)
                        .color(ColorUtil.getText())
                        .build()
                );
    }

    public void renderHungerBar(DrawContext context, int x, int y, int width, int height, int radius, float food, float saturation) {
        float totalFood = food + saturation;
        float progress = Math.min(totalFood / 40.0F, 1.0F);
        int filledWidth = (int)(width * progress);

        MatrixStack matrices = context.getMatrices();
        blur.render(ShapeProperties.create(matrices, x, y, width, height)
                .round(radius).thickness(2).softness(1)
                .outlineColor(ColorUtil.getOutline())
                .color(ColorUtil.getRect(0.7F)).build());

        if (filledWidth > 0) {
            int colorStart = ColorUtil.multDark(0xFFFF8800, 0.6F);
            int colorEnd = 0xFFFFAA33;

            float barX = x + width - filledWidth;

            if (HotBar.getInstance().getBarsGlow().isValue()) {
                rectangle.render(ShapeProperties.create(matrices, barX, y, filledWidth, height)
                        .round(radius)
                        .softness(10)
                        .color(ColorUtil.multAlpha(colorEnd, 0.2F))
                        .build());
            }

            rectangle.render(ShapeProperties.create(matrices, barX + 1, y + 1, filledWidth - 2, height - 2)
                    .round(radius - 0.5F)
                    .color(colorEnd, colorStart, colorStart, colorEnd)
                    .build());
        }

        if (HotBar.getInstance().getBarsText().isValue()) {
            String text = String.format("%.0f", totalFood);
            float textHeight = 12.0F;
            float textY = y + (height - textHeight) / 2.0F;
            Fonts.getSize(12, Fonts.Type.INTER_BOLD)
                    .drawCenteredString(matrices, text, x + width / 2.0F, textY + 5, ColorUtil.getText());
        }

        image.setTexture("textures/hotbar/food.png")
                .render(ShapeProperties
                        .create(matrices, x + width - 8, y + 1.5f, 6, 6)
                        .color(ColorUtil.getText())
                        .build()
                );
    }

    public void renderAirBar(DrawContext context, int x, int y, int width, int height, int radius, float air, float maxAir) {
        float progress = Math.min(air / maxAir, 1.0F);
        int filledWidth = (int)(width * progress);

        MatrixStack matrices = context.getMatrices();
        blur.render(ShapeProperties.create(matrices, x, y, width, height)
                .round(radius).thickness(2).softness(1)
                .outlineColor(ColorUtil.getOutline())
                .color(ColorUtil.getRect(0.7F)).build());

        if (filledWidth > 0) {
            int colorStart = ColorUtil.multDark(0xFF00AAFF, 0.6F);
            int colorEnd = 0xFF33CCFF;

            float barX = x + width - filledWidth;

            if (HotBar.getInstance().getBarsGlow().isValue()) {
                rectangle.render(ShapeProperties.create(matrices, barX, y, filledWidth, height)
                        .round(radius)
                        .softness(10)
                        .color(ColorUtil.multAlpha(colorEnd, 0.2F))
                        .build());
            }

            rectangle.render(ShapeProperties.create(matrices, barX + 1, y + 1, filledWidth - 2, height - 2)
                    .round(radius - 0.5F)
                    .color(colorEnd, colorStart, colorStart, colorEnd)
                    .build());
        }

        if (HotBar.getInstance().getBarsText().isValue()) {
            String text = String.format("%.0f", air);
            float textHeight = 12.0F;
            float textY = y + (height - textHeight) / 2.0F;
            Fonts.getSize(12, Fonts.Type.INTER_BOLD)
                    .drawCenteredString(matrices, text, x + width / 2.0F, textY + 4.5f, ColorUtil.getText());
        }

        image.setTexture("textures/hotbar/air.png")
                .render(ShapeProperties
                        .create(matrices, x + width - 8, y + 1.5f, 6, 6)
                        .color(ColorUtil.getText())
                        .build()
                );
    }

    public void renderExperienceBar(DrawContext context, int x, int y, int width, int height, int radius, float experience, int experienceLevel) {
        float progress = Math.min(experience, 1.0F);
        int filledWidth = (int)(width * progress);

        MatrixStack matrices = context.getMatrices();

        if (filledWidth > 0) {
            int colorStart = ColorUtil.multDark(0xFF00FF00, 0.6F);
            int colorEnd = 0xFF55FF55;

            if (HotBar.getInstance().getBarsGlow().isValue()) {
                rectangle.render(ShapeProperties.create(matrices, x, y, filledWidth, height)
                        .round(radius)
                        .softness(3)
                        .color(ColorUtil.multAlpha(colorEnd, 0.2F))
                        .build());
            }

            rectangle.render(ShapeProperties.create(matrices, x + 1, y + 1, filledWidth - 2, height - 2)
                    .round(radius - 0.5F)
                    .color(colorStart, colorEnd, colorEnd, colorStart)
                    .build());
        }
    }
}
