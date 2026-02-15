package padej.soup.implement.features.draggables.watermark;

import padej.soup.api.system.font.FontRenderer;
import padej.soup.base.util.color.ColorUtil;
import net.minecraft.client.util.math.MatrixStack;

public class ClientNameComponent implements WatermarkComponent {
    private static final String CLIENT_NAME = "SOUP";

    @Override
    public float render(MatrixStack matrix, float x, float y, float height, FontRenderer font) {
        font.drawAnimatedGradientString(matrix, CLIENT_NAME, x, y + 6.5F,
                ColorUtil.darker(ColorUtil.getClientColor()), ColorUtil.lighter(ColorUtil.getClientColor()));

        return font.getStringWidth(CLIENT_NAME);
    }

    @Override
    public float getWidth(FontRenderer font, float height) {
        return font.getStringWidth(CLIENT_NAME);
    }

    @Override
    public String getName() {
        return "Client Name";
    }
}
