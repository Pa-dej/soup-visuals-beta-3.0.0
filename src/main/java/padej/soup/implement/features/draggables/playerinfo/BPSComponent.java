package padej.soup.implement.features.draggables.playerinfo;

import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

public class BPSComponent implements PlayerInfoComponent, QuickImports {
    private float smoothedWidth = 0;

    @Override
    public float render(MatrixStack matrix, float x, float y, float height, FontRenderer font) {
        float bpsValue = mc.player != null ? (float) (getSpeedSqrt(mc.player) * 20.0) : 0;
        String bps = MathUtil.round(bpsValue, 0.1F) + " BPS";
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        float yIconOffset = 4;
        float xIconOffset = -1;

        if (shouldShowIcons()) {
            image.setTexture("textures/bps.png")
                    .render(ShapeProperties.create(matrix, x + xIconOffset, y + yIconOffset, iconSize, iconSize)
                            .color(getIconColor())
                            .build());
        }

        font.drawString(matrix, bps, x + iconOffset, y + 6.5F, ColorUtil.getText());

        return iconOffset + font.getStringWidth(bps);
    }

    @Override
    public float getWidth(FontRenderer font, float height) {
        float bpsValue = mc.player != null ? (float) (getSpeedSqrt(mc.player) * 20.0) : 0;
        String bps = MathUtil.round(bpsValue, 0.1F) + " BPS";
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        return iconOffset + font.getStringWidth(bps);
    }

    @Override
    public float getSmoothedWidth(FontRenderer font, float height) {
        float targetWidth = getWidth(font, height);
        smoothedWidth = MathUtil.interpolate(smoothedWidth, targetWidth);
        return smoothedWidth;
    }

    @Override
    public String getName() {
        return "BPS";
    }

    private double getSpeedSqrt(Entity entity) {
        return Math.sqrt(entity.squaredDistanceTo(new Vec3d(entity.prevX, entity.prevY, entity.prevZ)));
    }
}
