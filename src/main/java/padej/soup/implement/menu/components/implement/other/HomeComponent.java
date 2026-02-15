package padej.soup.implement.menu.components.implement.other;

import lombok.Setter;
import lombok.experimental.Accessors;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.implement.menu.MenuScreen;
import padej.soup.implement.menu.components.AbstractComponent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

@Setter
@Accessors(chain = true)
public class HomeComponent extends AbstractComponent {
    private final Animation hoverAnimation = new DecelerateAnimation().setMs(200).setValue(0.15f);
    private final Animation selectAnimation = new DecelerateAnimation().setMs(200).setValue(1);

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MatrixStack matrix = context.getMatrices();

        float componentWidth = 17;
        float componentHeight = 17;

        boolean isHomeSelected = MenuScreen.INSTANCE.getCategory() == ModuleCategory.HOME;

        boolean isHovered = MathUtil.isHovered(mouseX, mouseY, x, y, componentWidth, componentHeight);
        hoverAnimation.setDirection(isHovered ? Direction.FORWARDS : Direction.BACKWARDS);

        selectAnimation.setDirection(isHomeSelected ? Direction.FORWARDS : Direction.BACKWARDS);

        float hoverScale = 1.0f + hoverAnimation.getOutput().floatValue();
        float selectProgress = selectAnimation.getOutput().floatValue();

        float centerX = x + componentWidth / 2.0f;
        float centerY = y + componentHeight / 2.0f;

        MathUtil.scale(matrix, centerX, centerY, hoverScale, () -> {
            int outlineColor = ColorUtil.overCol(ColorUtil.getOutline(), ColorUtil.getClientColor(), selectProgress);
            int iconColor = ColorUtil.overCol(ColorUtil.getDescription(), ColorUtil.getClientColor(), selectProgress);

            rectangle.render(ShapeProperties.create(matrix, x, y, componentWidth, componentHeight)
                    .round(3).thickness(2).softness(1)
                    .outlineColor(outlineColor)
                    .color(ColorUtil.getGuiRectColor(0.5F))
                    .build());

            float iconSize = 7;
            float iconX = x + (componentWidth - iconSize) / 2.0f;
            float iconY = y + (componentHeight - iconSize) / 2.0f;

            image.setTexture("textures/home.png")
                    .render(ShapeProperties.create(matrix, iconX, iconY, iconSize, iconSize)
                            .color(iconColor)
                            .build());
        });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && MathUtil.isHovered(mouseX, mouseY, x, y, 17, 17)) {
            MenuScreen.INSTANCE.setCategory(ModuleCategory.HOME);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
