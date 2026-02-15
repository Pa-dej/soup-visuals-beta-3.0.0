package padej.soup.implement.features.draggables;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.entity.PlayerIntersectionUtil;
import padej.soup.base.util.render.Render2DUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

public class Inventory extends AbstractDraggable {
    List<ItemStack> stacks = new ArrayList<>();

    public Inventory() {
        super("Inventory", 390, 10, 123, 60,true);
    }

    @Override
    public boolean visible() {
        return !stacks.stream().filter(stack -> !stack.isEmpty()).toList().isEmpty() || PlayerIntersectionUtil.isChat(mc.currentScreen);
    }

    @Override
    public void tick() {
        stacks = IntStream.range(9, 36).mapToObj(i -> mc.player.inventory.getStack(i)).toList();
    }

    @Override
    public void drawDraggable(DrawContext context) {
        MatrixStack matrix = context.getMatrices();

        padej.soup.implement.features.modules.hud.Inventory inventoryModule =
            padej.soup.implement.features.modules.hud.Inventory.getInstance();

        float headerHeight = 16;
        float padding = 5;
        boolean showHeader = inventoryModule.getShowHeader().isValue();
        boolean darkenHeader = inventoryModule.getDarkenHeader().isValue();

        int itemsPerRow = 9;
        int totalItems = 27;
        int itemSize = 13;
        int itemPadding = 4;
        int rows = (int) Math.ceil((double) totalItems / itemsPerRow);

        float contentHeight = rows * itemSize + itemPadding * 2;

        float totalHeight = showHeader ? (headerHeight + contentHeight) : contentHeight;

        if (showHeader) {
            int headerColor = darkenHeader ? ColorUtil.getRectDarker(0.9F) : ColorUtil.getRect(0.7F);
            blur.render(ShapeProperties.create(matrix, getX(), getY(), getWidth(), headerHeight)
                    .round(4,0,4,0).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(headerColor).build());
            blur.render(ShapeProperties.create(matrix, getX(), getY() + headerHeight, getWidth(), contentHeight)
                    .quality(25).round(0,4,0,4).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());
        } else {
            blur.render(ShapeProperties.create(matrix, getX(), getY(), getWidth(), contentHeight)
                    .quality(25).round(4).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());
        }

        if (showHeader) {
            Fonts.getSize(15, Fonts.Type.INTER_DEFAULT).drawString(matrix, getName(), (int) (getX() + padding), (int) (getY() + 6.5F), ColorUtil.getText());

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

            image.setTexture("textures/inv.png")
                    .render(ShapeProperties.create(matrix, getX() + getWidth() - iconSize - iconPadding, getY() + 4, iconSize, iconSize)
                            .color(iconColor)
                            .build());
        }

        int offsetY = showHeader ? (int) (headerHeight + itemPadding) : itemPadding;
        int offsetX = itemPadding;
        for (ItemStack stack : stacks) {
            Render2DUtil.defaultDrawStack(context, stack, getX() + offsetX, getY() + offsetY, false, true, 0.5F);

            offsetX += itemSize;
            if (offsetX > getWidth() - itemSize) {
                offsetY += itemSize;
                offsetX = itemPadding;
            }
        }

        setHeight((int) totalHeight);
    }
}
