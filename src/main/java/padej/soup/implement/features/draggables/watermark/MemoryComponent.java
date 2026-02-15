package padej.soup.implement.features.draggables.watermark;

import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import net.minecraft.client.util.math.MatrixStack;

public class MemoryComponent implements WatermarkComponent, QuickImports {
    private float smoothedWidth = 0;

    @Override
    public float render(MatrixStack matrix, float x, float y, float height, FontRenderer font) {
        Runtime runtime = Runtime.getRuntime();
        long usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;
        long maxMemory = runtime.maxMemory() / 1024 / 1024;
        int percentage = (int) ((usedMemory * 100) / maxMemory);

        String memoryText = percentage + "%";
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        float yIconOffset = 4;
        float xIconOffset = -1;

        if (shouldShowIcons()) {
            image.setTexture("textures/ram.png")
                    .render(ShapeProperties.create(matrix, x + xIconOffset, y + yIconOffset, iconSize, iconSize)
                            .color(getIconColor())
                            .build());
        }

        font.drawString(matrix, memoryText, x + iconOffset, y + 6.5F, ColorUtil.getText());

        return iconOffset + font.getStringWidth(memoryText);
    }

    @Override
    public float getWidth(FontRenderer font, float height) {
        Runtime runtime = Runtime.getRuntime();
        long usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;
        long maxMemory = runtime.maxMemory() / 1024 / 1024;
        int percentage = (int) ((usedMemory * 100) / maxMemory);

        int digitCount = String.valueOf(percentage).length();
        String widestMemory = "8".repeat(digitCount) + "%";

        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        return iconOffset + font.getStringWidth(widestMemory);
    }

    @Override
    public float getSmoothedWidth(FontRenderer font, float height) {
        return getWidth(font, height);
    }

    @Override
    public String getName() {
        return "Memory";
    }

    @Override
    public boolean hasSeparator() {
        return false;
    }
}
