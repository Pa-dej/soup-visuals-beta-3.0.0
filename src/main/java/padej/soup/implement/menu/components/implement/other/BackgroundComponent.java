package padej.soup.implement.menu.components.implement.other;

import lombok.Setter;
import lombok.experimental.Accessors;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.implement.menu.MenuScreen;
import padej.soup.implement.menu.components.AbstractComponent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

@Setter
@Accessors(chain = true)
public class BackgroundComponent extends AbstractComponent {
    private SearchComponent searchComponent;

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MatrixStack matrix = context.getMatrices();

        rectangle.render(ShapeProperties.create(matrix, x, y, width, height)
                .round(4).softness(1).thickness(2)
                .outlineColor(ColorUtil.getOutline())
                .color(ColorUtil.getMainGuiColor())
                .build());

        rectangle.render(ShapeProperties.create(context.getMatrices(), x + 32, y + 28, 1.0f, 207)
                .color(ColorUtil.getOutline(0.5F, 1)).build());

        rectangle.render(ShapeProperties.create(context.getMatrices(), x + 1, y + 27, 321, 1.0f)
                .color(ColorUtil.getOutline(0.5F, 1)).build());

        float categoryOffsetX = 0;
        if (searchComponent != null) {
            float searchProgress = searchComponent.getAnimationProgress();
            categoryOffsetX = searchProgress * 61;
        }

        String title = MenuScreen.INSTANCE.getCategory().getReadableName();
        float titleWidth = Fonts.getSize(14).getStringWidth(title);
        float backgroundWidth = titleWidth + 8;
        float backgroundX = x + 60 + categoryOffsetX;

        rectangle.render(ShapeProperties.create(context.getMatrices(), backgroundX, y + 5, backgroundWidth, 17)
                .round(3).thickness(2).softness(1)
                .outlineColor(ColorUtil.getOutline()).color(ColorUtil.getGuiRectColor(0.5F))
                .build());

        float centeredX = backgroundX + 4;

        Fonts.getSize(14).drawString(matrix, title, centeredX, y + 12, ColorUtil.getDescription());
    }
}
