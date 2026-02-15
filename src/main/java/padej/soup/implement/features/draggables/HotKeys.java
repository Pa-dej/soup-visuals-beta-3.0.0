package padej.soup.implement.features.draggables;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.feature.module.Module;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.StringUtil;
import padej.soup.base.util.entity.PlayerIntersectionUtil;
import padej.soup.core.Main;

import java.util.ArrayList;
import java.util.List;

public class HotKeys extends AbstractDraggable {
    private List<Module> keysList = new ArrayList<>();

    public HotKeys() {
        super("HotKeys", 300, 10, 80, 23,true);
    }

    @Override
    public boolean visible() {
        return !keysList.isEmpty() || PlayerIntersectionUtil.isChat(mc.currentScreen);
    }

    @Override
    public void tick() {
        String mode = padej.soup.implement.features.modules.hud.HotKeys.getInstance().mode.getSelected();

        if (mode.equals("Active")) {
            keysList = Main.getInstance().getModuleProvider().getModules().stream()
                .filter(module -> module.getKey() != -1 && module.isCanBind() && module.getAnimation().getOutput().floatValue() > 0)
                .toList();
        } else {
            keysList = Main.getInstance().getModuleProvider().getModules().stream()
                .filter(module -> module.getKey() != -1 && module.isCanBind())
                .toList();
        }
    }

    @Override
    public void drawDraggable(DrawContext e) {
        MatrixStack matrix = e.getMatrices();
        float centerX = getX() + getWidth() / 2F;

        FontRenderer font = Fonts.getSize(15, Fonts.Type.INTER_DEFAULT);
        FontRenderer fontModule = Fonts.getSize(13, Fonts.Type.INTER_DEFAULT);
        FontRenderer fontModuleBold = Fonts.getSize(13, Fonts.Type.INTER_BOLD);

        padej.soup.implement.features.modules.hud.HotKeys hotKeysModule =
            padej.soup.implement.features.modules.hud.HotKeys.getInstance();

        float headerHeight = 16;
        float padding = 5;
        boolean showHeader = hotKeysModule.getShowHeader().isValue();
        boolean darkenHeader = hotKeysModule.getDarkenHeader().isValue();

        float animatedHeight = getAnimatedHeight();

        if (showHeader) {
            int headerColor = darkenHeader ? ColorUtil.getRectDarker(0.9F) : ColorUtil.getRect(0.7F);
            blur.render(ShapeProperties.create(matrix, getX(), getY(), getWidth(), headerHeight)
                    .round(4,0,4,0).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(headerColor).build());

            blur.render(ShapeProperties.create(matrix, getX(), getY() + headerHeight, getWidth(), animatedHeight - headerHeight)
                    .round(0,4,0,4).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());
        } else {
            blur.render(ShapeProperties.create(matrix, getX(), getY(), getWidth(), animatedHeight)
                    .round(4).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());
        }

        if (showHeader) {
            font.drawString(matrix, getName(), (int) (getX() + padding), (int) (getY() + 6.5F), ColorUtil.getText());

            float iconSize = 8;
            float iconPadding = 4;

            padej.soup.implement.features.modules.hud.Icons iconsModule =
                padej.soup.implement.features.modules.hud.Icons.getInstance();

            int iconColor;
            if (!iconsModule.getColoredIcons().isValue()) {
                iconColor = ColorUtil.getText();
            } else if (iconsModule.getIconGradient().isValue()) {
                iconColor = ColorUtil.fade(8);
            } else {
                iconColor = ColorUtil.getClientColor();
            }

            image.setTexture("textures/keys.png")
                    .render(ShapeProperties.create(matrix, getX() + getWidth() - iconSize - iconPadding, getY() + 4, iconSize, iconSize)
                            .color(iconColor)
                            .build());
        }

        int offset = showHeader ? (int) (headerHeight + 7) : 7;
        int maxWidth = 80;

        String mode = padej.soup.implement.features.modules.hud.HotKeys.getInstance().mode.getSelected();

        for (Module module : keysList) {
            String bind = StringUtil.getBindName(module.getKey());
            float centerY = getY() + offset;
            boolean isActive = module.getAnimation().getOutput().floatValue() > 0;
            float animation = module.getAnimation().getOutput().floatValue();

            FontRenderer currentFont;
            if (mode.equals("All") && isActive) {
                currentFont = fontModuleBold;
            } else {
                currentFont = fontModule;
            }

            float width = currentFont.getStringWidth(module.getVisibleName() + " - " + bind) + 15;

            if (mode.equals("Active")) {
                MathUtil.scale(matrix, centerX, centerY, 1, animation, () -> {
                    currentFont.drawString(matrix, module.getVisibleName(), getX() + 6, centerY + 1, ColorUtil.getText());
                    fontModule.drawString(matrix, " - " + bind, getX() + 6 + currentFont.getStringWidth(module.getVisibleName()), centerY + 1, ColorUtil.getText());
                });
                offset += (int) (animation * 11);
            } else {
                currentFont.drawString(matrix, module.getVisibleName(), getX() + 6, centerY + 1, ColorUtil.getText());
                fontModule.drawString(matrix, " - " + bind, getX() + 6 + currentFont.getStringWidth(module.getVisibleName()), centerY + 1, ColorUtil.getText());
                offset += 11;
            }

            maxWidth = (int) Math.max(width, maxWidth);
        }

        setWidth(maxWidth);
        setHeight(mode.equals("Active") ? (int) getAnimatedHeight() : offset);
    }

    private float getAnimatedHeight() {
        padej.soup.implement.features.modules.hud.HotKeys hotKeysModule =
            padej.soup.implement.features.modules.hud.HotKeys.getInstance();
        String mode = hotKeysModule.mode.getSelected();

        if (!mode.equals("Active")) {
            return getHeight();
        }

        float headerHeight = 16;
        boolean showHeader = hotKeysModule.getShowHeader().isValue();
        float animatedOffset = showHeader ? (headerHeight + 7) : 7;

        for (Module module : keysList) {
            float animation = module.getAnimation().getOutput().floatValue();
            animatedOffset += animation * 11;
        }

        return animatedOffset;
    }
}
