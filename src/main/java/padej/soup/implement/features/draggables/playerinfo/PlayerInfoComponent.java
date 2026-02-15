package padej.soup.implement.features.draggables.playerinfo;

import padej.soup.api.system.font.FontRenderer;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.implement.features.modules.hud.Icons;
import net.minecraft.client.util.math.MatrixStack;

public interface PlayerInfoComponent {
    default boolean shouldShowIcons() {
        return Icons.getInstance().getShowIcons().isValue();
    }

    default int getIconColor() {
        Icons icons = Icons.getInstance();

        if (!icons.getColoredIcons().isValue()) {
            return ColorUtil.getText();
        }

        if (icons.getIconGradient().isValue()) {
            return ColorUtil.fade(8);
        }

        return ColorUtil.getClientColor();
    }

    float render(MatrixStack matrix, float x, float y, float height, FontRenderer font);

    float getWidth(FontRenderer font, float height);

    default float getSmoothedWidth(FontRenderer font, float height) {
        return getWidth(font, height);
    }

    default void tick() {}

    String getName();

    default boolean hasSeparator() {
        return true;
    }
}
