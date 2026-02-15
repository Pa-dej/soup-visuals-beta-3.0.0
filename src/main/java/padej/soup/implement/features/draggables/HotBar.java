package padej.soup.implement.features.draggables;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Arm;
import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.render.Render2DUtil;
import padej.soup.base.util.color.ColorUtil;

import java.util.Objects;
import java.util.stream.IntStream;

public class HotBar extends AbstractDraggable {
    private float selectItemX;

    public HotBar() {
        super("HotBar", 0, 50, 182, 22,false);
    }

    @Override
    public void drawDraggable(DrawContext context) {
        MatrixStack matrix = context.getMatrices();
        PlayerInventory inventory = Objects.requireNonNull(mc.player).getInventory();
        ItemStack offHand = mc.player.getOffHandStack();

        selectItemX = MathUtil.interpolateSmooth(1, selectItemX, inventory.selectedSlot * 20);
        setX((mc.getWindow().getScaledWidth() - getWidth()) / 2);
        setY(mc.getWindow().getScaledHeight() - 27);

        blur.render(ShapeProperties.create(matrix, getX() - 0.5F, getY() - 0.5F, getWidth() + 1,23F)
                .round(3).thickness(2).softness(1).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());

        rectangle.render(ShapeProperties.create(matrix, getX() + selectItemX + 1,getY() + 1,20,20)
                .round(2.25F).thickness(3).outlineColor(ColorUtil.getClientColor()).color(ColorUtil.getRect(0)).build());

        IntStream.range(0,9).forEach(i -> {
            float slotX = getX() + i * 20 + 2;
            float slotY = getY() + 2;
            drawStack(context, inventory.main.get(i), slotX, slotY, false);

            if (padej.soup.implement.features.modules.hud.HotBar.getInstance().getShowBinds().isValue()) {
                drawHotbarBind(context, i, slotX, slotY);
            }
        });
        if (!offHand.isEmpty()) drawStack(context, offHand, getX() + (Objects.requireNonNull(mc.player).getMainArm().equals(Arm.RIGHT) ? -28 : 198), getY() + 2, true);
        if (!mc.player.isSpectator() && !mc.player.isCreative()) drawExperienceBar(matrix);
        drawOverlayInfo(matrix);
    }

    public void drawExperienceBar(MatrixStack matrix) {
        Fonts.getSize(16).drawCenteredString(matrix, mc.player.experienceLevel + "", window.getScaledWidth() / 2F, getY() - 9.5F, ColorUtil.GREEN);
    }

    public void drawOverlayInfo(MatrixStack matrix) {
        float scaledWidth = (float) mc.getWindow().getScaledWidth() / 2;
        float heightStart = mc.getWindow().getScaledHeight() - 75;
        float paddingX = 4;
        float paddingY = 3;
        FontRenderer font = Fonts.getSize(14, Fonts.Type.INTER_DEFAULT);

        if (mc.inGameHud.heldItemTooltipFade > 0 && mc.inGameHud.currentStack != null) {
            float alpha = ((float) mc.inGameHud.heldItemTooltipFade * 256.0F / 10.0F) / 255;

            Text text = mc.inGameHud.currentStack.getName();
            float width = font.getStringWidth(text);
            int x = (int) (scaledWidth - width / 2);
            MathUtil.setAlpha(alpha, () -> {
                blur.render(ShapeProperties.create(matrix,x - paddingX,heightStart - paddingY,width + paddingX * 2, font.getStringHeight(text) / 2.15F + paddingY * 2)
                        .round(2.5F).color(ColorUtil.getRect(0.7F)).build());
                font.drawText(matrix, text, x, heightStart + 2.5F);
            });
        }
        if (mc.inGameHud.overlayRemaining > 0 && mc.inGameHud.overlayMessage != null && !mc.inGameHud.overlayMessage.getString().isEmpty()) {
            float alpha = ((float) mc.inGameHud.overlayRemaining * 256.0F / 10.0F) / 255;

            Text text = mc.inGameHud.overlayMessage;
            float width = font.getStringWidth(text);
            int x = (int) (scaledWidth - width / 2);
            MathUtil.setAlpha(alpha, () -> {
                blur.render(ShapeProperties.create(matrix,x - paddingX,heightStart - paddingY - 17,width + paddingX * 2, font.getStringHeight(text) / 2.15F + paddingY * 2)
                        .round(2.5F).color(ColorUtil.getRect(0.7F)).build());
                font.drawText(matrix, text, x, heightStart - 14.5F);
            });
        }
    }

    public void drawStack(DrawContext context, ItemStack stack, float x, float y, boolean offHand) {
        if (offHand) blur.render(ShapeProperties.create(context.getMatrices(), x - 2.5F, y - 2.5F, 23, 23)
                .round(3).thickness(2).softness(1).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());
        Render2DUtil.defaultDrawStack(context, stack, x, y, false, true, 1);
    }

    private void drawHotbarBind(DrawContext context, int slotIndex, float x, float y) {
        if (mc.options.hotbarKeys == null || mc.options.hotbarKeys.length <= slotIndex) {
            return;
        }

        KeyBinding keyBinding = mc.options.hotbarKeys[slotIndex];
        String keyName = keyBinding.getBoundKeyLocalizedText().getString();

        if (keyName == null || keyName.isEmpty() || keyName.equalsIgnoreCase("NONE")) {
            return;
        }

        keyName = convertRussianToEnglish(keyName);

        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(0.0f, 0.0f, 250.0f);

        FontRenderer font = Fonts.getSize(12, Fonts.Type.SF_BOLD);

        float textX = x + 1.0f;
        float textY = y + 2.0f;

        font.drawString(matrices, keyName, textX, textY, ColorUtil.getDescription());

        matrices.pop();
    }

    private String convertRussianToEnglish(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        String russian = "йцукенгшщзхъфывапролджэячсмитьбю.ЙЦУКЕНГШЩЗХЪФЫВАПРОЛДЖЭЯЧСМИТЬБЮ,";
        String english = "qwertyuiop[]asdfghjkl;'zxcvbnm,./QWERTYUIOP{}ASDFGHJKL:\"ZXCVBNM<>?";

        StringBuilder result = new StringBuilder();
        for (char c : text.toCharArray()) {
            int index = russian.indexOf(c);
            if (index != -1) {
                result.append(english.charAt(index));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
}