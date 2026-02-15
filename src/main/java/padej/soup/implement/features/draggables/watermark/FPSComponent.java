package padej.soup.implement.features.draggables.watermark;

import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import net.minecraft.client.util.math.MatrixStack;

public class FPSComponent implements WatermarkComponent, QuickImports {
    private int fpsCount = 0;
    private float smoothedWidth = 0;

    @Override
    public void tick() {
        fpsCount = (int) MathUtil.interpolate(fpsCount, mc.getCurrentFps());
    }

    @Override
    public float render(MatrixStack matrix, float x, float y, float height, FontRenderer font) {
        String fps = fpsCount + " FPS";
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        float yIconOffset = 4;
        float xIconOffset = -1;

        if (shouldShowIcons()) {
            image.setTexture("textures/frame.png")
                    .render(ShapeProperties.create(matrix, x + xIconOffset, y + yIconOffset, iconSize, iconSize)
                            .color(getIconColor())
                            .build());
        }

        font.drawString(matrix, fps, x + iconOffset, y + 6.5F, ColorUtil.getText());

        return iconOffset + font.getStringWidth(fps);
    }

    @Override
    public float getWidth(FontRenderer font, float height) {
        int digitCount = String.valueOf(fpsCount).length();
        String widestFps = "8".repeat(digitCount) + " FPS";

        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        return iconOffset + font.getStringWidth(widestFps) - 1;
    }

    @Override
    public float getSmoothedWidth(FontRenderer font, float height) {
        return getWidth(font, height);
    }

    @Override
    public String getName() {
        return "FPS";
    }

    @Override
    public boolean hasSeparator() {
        return false;
    }
}
