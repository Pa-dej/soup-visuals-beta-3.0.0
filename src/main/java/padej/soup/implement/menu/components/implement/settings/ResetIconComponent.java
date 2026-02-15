package padej.soup.implement.menu.components.implement.settings;

import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import net.minecraft.client.util.math.MatrixStack;

public class ResetIconComponent implements QuickImports {

    private static final float ICON_SIZE = 8.0f;
    private static final float ICON_X_OFFSET = 8.0f;
    private static final float ICON_Y_OFFSET = 6.5f;
    private static final String ICON_TEXTURE = "textures/reset.png";

    private float x, y;
    private float alpha = 1.0f;
    private boolean isModified = false;

    public ResetIconComponent position(float parentX, float parentY) {
        this.x = parentX + ICON_X_OFFSET;
        this.y = parentY + ICON_Y_OFFSET;
        return this;
    }

    public ResetIconComponent alpha(float alpha) {
        this.alpha = alpha;
        return this;
    }

    public ResetIconComponent modified(boolean isModified) {
        this.isModified = isModified;
        return this;
    }

    public void render(MatrixStack matrix) {
        if (!isModified) {
            return;
        }

        int iconColor = ColorUtil.multAlpha(ColorUtil.getText(), alpha);

        image.setTexture(ICON_TEXTURE)
                .render(ShapeProperties.create(matrix, x, y, ICON_SIZE, ICON_SIZE)
                        .color(iconColor)
                        .build());
    }

    public boolean isHovered(double mouseX, double mouseY) {
        if (!isModified) {
            return false;
        }
        return MathUtil.isHovered(mouseX, mouseY, x, y, ICON_SIZE, ICON_SIZE);
    }

    public static float getTextOffset() {
        return ICON_SIZE + 2.0f;
    }

    public static float getXOffset() {
        return ICON_X_OFFSET;
    }

    public static float getYOffset() {
        return ICON_Y_OFFSET;
    }
}
