package padej.soup.implement.menu.components.implement.settings;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import padej.soup.api.feature.module.setting.implement.MultiColorSetting;
import padej.soup.api.feature.module.setting.implement.ColorSetting;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.StringUtil;
import padej.soup.implement.menu.components.implement.window.AbstractWindow;
import padej.soup.implement.menu.components.implement.window.implement.settings.color.ColorWindow;
import padej.soup.api.system.sound.SoundManager;

import static padej.soup.api.system.font.Fonts.Type.*;

public class MultiColorComponent extends AbstractSettingComponent {
    private final MultiColorSetting setting;

    public MultiColorComponent(MultiColorSetting setting) {
        super(setting);
        this.setting = setting;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateVisibilityAnimation();

        boolean isModified = setting.isModified();
        float textOffset = isModified ? ResetIconComponent.getTextOffset() : 0;

        if (!setting.isVisible()) {
            return;
        }

        MatrixStack matrix = context.getMatrices();

        int colorCount = setting.getColorCount();
        String wrapped = StringUtil.wrap(setting.getLocalizedName(), (int) (width - colorCount * 9 - 18 - textOffset), 14);
        float wrappedHeight = Fonts.getSize(14).getStringHeight(wrapped);
        height = (int) (18 + Math.max(0, (wrappedHeight - 14) / 2));

        int textColor = ColorUtil.multAlpha(ColorUtil.getText(), currentAlpha);
        int descColor = ColorUtil.multAlpha(ColorUtil.getDescription(), currentAlpha);

        resetIcon.position(x, y).alpha(currentAlpha).modified(isModified).render(matrix);

        float textX = x + 9 + textOffset;
        Fonts.getSize(14, INTER_BOLD).drawString(matrix, wrapped, textX, y + 9, textColor);

        for (int i = 0; i < colorCount; i++) {
            ColorSetting colorSetting = setting.getColor(i);
            if (colorSetting != null) {
                float colorX = x + width - 15.5f - ((colorCount - 1 - i) * 9);
                float colorY = y + height / 2 - 3.5f;

                rectangle.render(ShapeProperties.create(matrix, colorX, colorY, 7, 7)
                        .round(3.5F).color(colorSetting.getColor()).build());

                rectangle.render(ShapeProperties.create(matrix, colorX, colorY, 7, 7)
                        .round(3.5F).thickness(2).softness(1).outlineColor(ColorUtil.getOutline()).color(0).build());
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!setting.isVisible()) {
            return false;
        }

        if (button == 0 && resetIcon.isHovered(mouseX, mouseY)) {
            setting.reset();
            return true;
        }

        int colorCount = setting.getColorCount();

        for (int i = 0; i < colorCount; i++) {
            float colorX = x + width - 15.5f - ((colorCount - 1 - i) * 9);
            float colorY = y + height / 2 - 3.5f;

            if (MathUtil.isHovered(mouseX, mouseY, colorX, colorY, 7, 7)) {
                if (button == 0) {
                    setting.setSelectedColorIndex(i);
                    ColorSetting selectedColor = setting.getColor(i);

                    if (selectedColor != null) {
                        AbstractWindow existingWindow = null;

                        for (AbstractWindow window : windowManager.getWindows()) {
                            if (window instanceof ColorWindow) {
                                existingWindow = window;
                                break;
                            }
                        }

                        if (existingWindow != null) {
                            SoundManager.playSound(SoundManager.CLOSE_GUI, 1.0f, 1.5f);
                            windowManager.delete(existingWindow);
                        } else {
                            SoundManager.playSound(SoundManager.OPEN_GUI, 1.0f, 1.5f);

                            int windowWidth = 150;
                            int windowHeight = 165;

                            int windowX = (int) (mouseX + 10);
                            int windowY = (int) (mouseY + 10);

                            int screenWidth = mc.getWindow().getScaledWidth();
                            int screenHeight = mc.getWindow().getScaledHeight();

                            windowX = Math.max(0, Math.min(windowX, screenWidth - windowWidth));
                            windowY = Math.max(0, Math.min(windowY, screenHeight - windowHeight));

                            AbstractWindow colorWindow = new ColorWindow(selectedColor)
                                    .position(windowX, windowY)
                                    .size(windowWidth, windowHeight)
                                    .draggable(true);

                            windowManager.add(colorWindow);
                        }
                    }
                    return true;
                } else if (button == 1) {
                    setting.setSelectedColorIndex(i);
                    SoundManager.playSound(SoundManager.CLICK, 1.0f, 1.0f);
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isHover(double mouseX, double mouseY) {
        if (!setting.isVisible()) {
            return false;
        }

        int colorCount = setting.getColorCount();
        for (int i = 0; i < colorCount; i++) {
            float colorX = x + width - 15.5f - ((colorCount - 1 - i) * 9);
            float colorY = y + height / 2 - 3.5f;
            if (MathUtil.isHovered(mouseX, mouseY, colorX, colorY, 7, 7)) {
                return true;
            }
        }
        if (MathUtil.isHovered(mouseX, mouseY, x + 9, y + 6, width - colorCount * 9 - 18, height - 12)) {
            return true;
        }
        return false;
    }
}