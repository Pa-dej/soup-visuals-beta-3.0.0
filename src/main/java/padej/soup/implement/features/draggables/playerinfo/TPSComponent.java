package padej.soup.implement.features.draggables.playerinfo;

import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.world.ServerUtil;
import net.minecraft.client.util.math.MatrixStack;

public class TPSComponent implements PlayerInfoComponent, QuickImports {
    private float tpsValue = 20.0f;
    private float smoothedWidth = 0;

    @Override
    public void tick() {
        tpsValue = (float) MathUtil.interpolate(tpsValue, ServerUtil.TPS);
    }

    @Override
    public float render(MatrixStack matrix, float x, float y, float height, FontRenderer font) {
        String tps = MathUtil.round(tpsValue, 0.1F) + " TPS";
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        float yIconOffset = 4;
        float xIconOffset = -1;

        if (shouldShowIcons()) {
            image.setTexture("textures/tps.png")
                    .render(ShapeProperties.create(matrix, x + xIconOffset, y + yIconOffset, iconSize, iconSize)
                            .color(getIconColor())
                            .build());
        }

        font.drawString(matrix, tps, x + iconOffset, y + 6.5F, ColorUtil.getText());

        return iconOffset + font.getStringWidth(tps);
    }

    @Override
    public float getWidth(FontRenderer font, float height) {
        String tps = MathUtil.round(tpsValue, 0.1F) + " TPS";
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        return iconOffset + font.getStringWidth(tps);
    }

    @Override
    public float getSmoothedWidth(FontRenderer font, float height) {
        float targetWidth = getWidth(font, height);
        smoothedWidth = (float) MathUtil.interpolate(smoothedWidth, targetWidth);
        return smoothedWidth;
    }

    @Override
    public String getName() {
        return "TPS";
    }
}
