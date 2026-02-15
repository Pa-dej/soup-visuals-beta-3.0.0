package padej.soup.implement.features.draggables;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.other.StopWatch;
import padej.soup.base.util.other.StringUtil;
import padej.soup.base.util.entity.PlayerIntersectionUtil;
import padej.soup.base.util.render.Render2DUtil;
import padej.soup.implement.events.packet.PacketEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CoolDowns extends AbstractDraggable {
    public static CoolDowns getInstance() {
        return Instance.getDraggable(CoolDowns.class);
    }
    public final List<CoolDown> list = new ArrayList<>();

    public CoolDowns() {
        super("CoolDowns", 120, 10, 80, 23,true);
    }

    @Override
    public boolean visible() {
        return !list.isEmpty() || PlayerIntersectionUtil.isChat(mc.currentScreen);
    }

    @Override
    public void tick() {
        list.removeIf(c -> c.anim.isFinished(Direction.BACKWARDS));
        list.stream().filter(c -> !Objects.requireNonNull(mc.player).getItemCooldownManager().isCoolingDown(c.stack)).forEach(coolDown -> coolDown.anim.setDirection(Direction.BACKWARDS));
    }

   @Override
    public void packet(PacketEvent e) {
        // Packet handling removed
    }

    private ItemStack findItemStack(Item item) {
        if (mc.player == null) return item.getDefaultStack();

        if (mc.player.getMainHandStack().getItem().equals(item)) {
            return mc.player.getMainHandStack();
        }

        if (mc.player.getOffHandStack().getItem().equals(item)) {
            return mc.player.getOffHandStack();
        }

        for (ItemStack stack : mc.player.getInventory().main) {
            if (stack.getItem().equals(item)) {
                return stack;
            }
        }

        return item.getDefaultStack();
    }

    @Override
    public void drawDraggable(DrawContext context) {
        MatrixStack matrix = context.getMatrices();

        FontRenderer font = Fonts.getSize(15, Fonts.Type.INTER_DEFAULT);
        FontRenderer fontCoolDown = Fonts.getSize(13, Fonts.Type.INTER_DEFAULT);

        padej.soup.implement.features.modules.hud.CoolDowns coolDownsModule =
            padej.soup.implement.features.modules.hud.CoolDowns.getInstance();

        float headerHeight = 16;
        float padding = 5;
        boolean showHeader = coolDownsModule.getShowHeader().isValue();
        boolean darkenHeader = coolDownsModule.getDarkenHeader().isValue();

        if (showHeader) {
            int headerColor = darkenHeader ? ColorUtil.getRectDarker(0.9F) : ColorUtil.getRect(0.7F);
            blur.render(ShapeProperties.create(matrix, getX(), getY(), getWidth(), headerHeight)
                    .round(4,0,4,0).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(headerColor).build());

            blur.render(ShapeProperties.create(matrix, getX(), getY() + headerHeight, getWidth(), getHeight() - headerHeight)
                    .round(0,4,0,4).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());
        } else {
            blur.render(ShapeProperties.create(matrix, getX(), getY(), getWidth(), getHeight())
                    .round(4).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());
        }

        float centerX = getX() + getWidth() / 2.0F;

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

            image.setTexture("textures/clock.png")
                    .render(ShapeProperties.create(matrix, getX() + getWidth() - iconSize - iconPadding, getY() + 4, iconSize, iconSize)
                            .color(iconColor)
                            .build());
        }

        int offset = showHeader ? (int) (headerHeight + 7) : 7;
        int maxWidth = 80;
        for (CoolDown coolDown : list) {
            float animation = coolDown.anim.getOutput().floatValue();
            float centerY = getY() + offset;
            int time = -coolDown.time.elapsedTime() / 1000;
            Text nameText = coolDown.stack.getName();
            String duration = StringUtil.getDuration(time);

            MathUtil.scale(matrix, centerX, centerY, 1, animation, () -> {
                Render2DUtil.defaultDrawStack(context, coolDown.stack, getX() + 4, centerY - 3, false, false, 0.5F);
                rectangle.render(ShapeProperties.create(matrix, getX() + 15, centerY - 1, 0.5F, 6).color(ColorUtil.getOutline(1,0.5F)).build());

                fontCoolDown.drawText(matrix, nameText, getX() + 18, centerY + 1);

                int durationColor;
                if (time <= 5) {
                    float blinkProgress = MathUtil.blinking(1000, 8);
                    durationColor = ColorUtil.overCol(ColorUtil.getText(), 0xFF55FF55, blinkProgress);
                } else {
                    durationColor = ColorUtil.getText();
                }

                fontCoolDown.drawString(matrix, duration, getX() + getWidth() - 5 - fontCoolDown.getStringWidth(duration), centerY + 1, durationColor);
            });

            int width = (int) (fontCoolDown.getStringWidth(nameText) + fontCoolDown.getStringWidth(duration)) + 30;
            maxWidth = Math.max(width, maxWidth);
            offset += (int) (11 * animation);
        }

        setWidth(maxWidth);
        setHeight(offset);
    }

    public record CoolDown(ItemStack stack, StopWatch time, Animation anim) {}
}
