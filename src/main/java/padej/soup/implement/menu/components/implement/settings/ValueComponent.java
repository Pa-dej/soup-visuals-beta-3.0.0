package padej.soup.implement.menu.components.implement.settings;

import lombok.Getter;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.StringUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

import static padej.soup.api.system.font.Fonts.Type.INTER_BOLD;

public class ValueComponent extends AbstractSettingComponent {
    public static final int SLIDER_WIDTH = 45;

    private final ValueSetting setting;

    private boolean dragging;
    private double animation;
    private float previousValue;
    @Getter
    private boolean isSliderHovered = false;

    public ValueComponent(ValueSetting setting) {
        super(setting);
        this.setting = setting;
        this.previousValue = setting.getValue();
    }

    @Override
    public void tick() {
        super.tick();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateVisibilityAnimation();

        boolean isModified = setting.isModified();
        float textOffset = isModified ? ResetIconComponent.getTextOffset() : 0;

        MatrixStack matrix = context.getMatrices();

        String wrapped = StringUtil.wrap(setting.getLocalizedName(), (int) (width - 68 - textOffset), 14);
        float wrappedHeight = Fonts.getSize(14).getStringHeight(wrapped);
        height = (int) (24 + Math.max(0, (wrappedHeight - 14) / 2));

        isSliderHovered = MathUtil.isHovered(mouseX, mouseY, x + width - SLIDER_WIDTH - 9, y + height - 15 - 2, SLIDER_WIDTH, 6);

        String value = String.valueOf(setting.getValue());

        int valueColor = ColorUtil.multAlpha(ColorUtil.getClientColor(), currentAlpha);
        int textColor = ColorUtil.multAlpha(ColorUtil.getText(), currentAlpha);

        Fonts.getSize(12, INTER_BOLD).drawString(matrix, value, x + width - 9 - Fonts.getSize(12).getStringWidth(value), y + 3, valueColor);

        changeValue(getDifference(mouseX, matrix));

        resetIcon.position(x, y).alpha(currentAlpha).modified(isModified).render(matrix);

        float textX = x + 9 + textOffset;
        Fonts.getSize(14, INTER_BOLD).drawString(matrix, wrapped, textX, y + 9, textColor);
    }

    @Override
    public boolean isHover(double mouseX, double mouseY) {
        if (!setting.isVisible()) {
            return false;
        }
        if (MathUtil.isHovered(mouseX, mouseY, x + width - SLIDER_WIDTH - 9, y + height - 15 - 2, SLIDER_WIDTH, 6)) {
            return true;
        }
        return MathUtil.isHovered(mouseX, mouseY, x + 9, y + 6, width - SLIDER_WIDTH - 18, height - 12);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && resetIcon.isHovered(mouseX, mouseY)) {
            setting.reset();
            return true;
        }

        boolean wasClicked = MathUtil.isHovered(mouseX, mouseY, x + width - SLIDER_WIDTH - 9, y + height - 15 - 2, SLIDER_WIDTH, 6) && button == 0;
        if (wasClicked) {
            SoundManager.playSound(SoundManager.CLICK);
            dragging = true;
            return true;
        }
        dragging = false;
        return super.mouseClicked(mouseX, mouseY, button);
    }


    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private float getDifference(int mouseX, MatrixStack matrix) {
        float percentValue = SLIDER_WIDTH * (setting.getValue() - setting.getMin()) / (setting.getMax() - setting.getMin()),
                difference = MathHelper.clamp(mouseX - (x + width - SLIDER_WIDTH - 9), 0, SLIDER_WIDTH);

        animation = MathUtil.interpolate(animation, percentValue);

        int bgColor = ColorUtil.multAlpha(0x2D2E414D, currentAlpha);
        int sliderColor = ColorUtil.multAlpha(ColorUtil.getClientColor(), currentAlpha);
        int sliderDarkColor = ColorUtil.multAlpha(new Color(ColorUtil.getClientColor()).darker().getRGB(), currentAlpha);
        int thumbBg = ColorUtil.multAlpha(ColorUtil.getMainGuiColor(), currentAlpha);

        float sliderY = y + height - 15;
        rectangle.render(ShapeProperties.create(matrix, x + width - SLIDER_WIDTH - 9, sliderY, SLIDER_WIDTH, 1)
                .color(bgColor).build());

        rectangle.render(ShapeProperties.create(matrix, x + width - SLIDER_WIDTH - 9, sliderY, (float) animation, 1)
                .color(sliderColor, sliderColor, sliderDarkColor, sliderDarkColor).build());

        float v = MathHelper.clamp((float) (x + width - SLIDER_WIDTH + animation), 0, x + width - 4);
        rectangle.render(ShapeProperties.create(matrix, v - 10, sliderY - 2.5F, 6, 6)
                .round(3).color(thumbBg).build());

        rectangle.render(ShapeProperties.create(matrix, v - 8.8F, sliderY - 1.5F, 4, 4)
                .round(2).color(sliderColor).build());

        return difference;
    }


    private void changeValue(float difference) {
        BigDecimal bd = BigDecimal.valueOf((difference / SLIDER_WIDTH) * (setting.getMax() - setting.getMin()) + setting.getMin())
                .setScale(2, RoundingMode.HALF_UP);

        if (dragging) {
            float value = difference == 0 ? setting.getMin() : bd.floatValue();
            if (setting.isInteger()) value = (int) value;

            if (value != previousValue) {
                SoundManager.playSound(SoundManager.SLIDER_STEP, 1.0f, 1.0f);
                previousValue = value;
            }

            setting.setValue(value);
        }
    }
}
