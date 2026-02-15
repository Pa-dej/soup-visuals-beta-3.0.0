package padej.soup.implement.features.draggables.playerinfo;

import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import padej.soup.base.util.math.MathUtil;

public class XYZComponent implements PlayerInfoComponent, QuickImports {
    private BlockPos lastPos = BlockPos.ORIGIN;
    private float smoothedWidth = 0;

    @Override
    public void tick() {
        if (mc.player != null) {
            lastPos = mc.player.getBlockPos();
        }
    }

    @Override
    public float render(MatrixStack matrix, float x, float y, float height, FontRenderer font) {
        String xyz = lastPos.getX() + ", " + lastPos.getY() + ", " + lastPos.getZ();
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        float yIconOffset = 4;
        float xIconOffset = -1;

        if (shouldShowIcons()) {
            image.setTexture("textures/xyz.png")
                    .render(ShapeProperties.create(matrix, x + xIconOffset, y + yIconOffset, iconSize, iconSize)
                            .color(getIconColor())
                            .build());
        }

        font.drawString(matrix, xyz, x + iconOffset, y + 6.5F, ColorUtil.getText());

        return iconOffset + font.getStringWidth(xyz);
    }

    @Override
    public float getWidth(FontRenderer font, float height) {
        String xyz = lastPos.getX() + ", " + lastPos.getY() + ", " + lastPos.getZ();
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        return iconOffset + font.getStringWidth(xyz);
    }

    @Override
    public float getSmoothedWidth(FontRenderer font, float height) {
        float targetWidth = getWidth(font, height);
        smoothedWidth = (float) MathUtil.interpolate(smoothedWidth, targetWidth);
        return smoothedWidth;
    }

    @Override
    public String getName() {
        return "XYZ";
    }
}
