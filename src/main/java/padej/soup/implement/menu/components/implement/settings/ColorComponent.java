package padej.soup.implement.menu.components.implement.settings;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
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

public class ColorComponent extends AbstractSettingComponent {
    private final ColorSetting setting;

    public ColorComponent(ColorSetting setting) {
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

        String wrapped = StringUtil.wrap(setting.getLocalizedName(), (int) (width - 29 - textOffset), 14);
        float wrappedHeight = Fonts.getSize(14).getStringHeight(wrapped);
        height = (int) (18 + Math.max(0, (wrappedHeight - 14) / 2));

        int textColor = ColorUtil.multAlpha(ColorUtil.getText(), currentAlpha);

        resetIcon.position(x, y).alpha(currentAlpha).modified(isModified).render(matrix);

        float textX = x + 9 + textOffset;
        Fonts.getSize(14, INTER_BOLD).drawString(matrix, wrapped, textX, y + 9, textColor);

        rectangle.render(ShapeProperties.create(matrix, x + width - 15.5f, y + height / 2 - 3.5f, 7, 7)
                .round(3.5F).color(setting.getColor()).build());

        rectangle.render(ShapeProperties.create(matrix, x + width - 15.5f, y + height / 2 - 3.5f, 7, 7)
                .round(3.5F).thickness(2).softness(1).outlineColor(ColorUtil.getOutline()).color(0).build());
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

        if (MathUtil.isHovered(mouseX, mouseY, x + width - 15.5f, y + height / 2 - 3.5f, 7, 7) && button == 0) {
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

                AbstractWindow colorWindow = new ColorWindow(setting)
                        .position(windowX, windowY)
                        .size(windowWidth, windowHeight)
                        .draggable(true);

                windowManager.add(colorWindow);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isHover(double mouseX, double mouseY) {
        if (!setting.isVisible()) {
            return false;
        }
        if (MathUtil.isHovered(mouseX, mouseY, x + width - 15.5f, y + height / 2 - 3.5f, 7, 7)) {
            return true;
        }
        if (MathUtil.isHovered(mouseX, mouseY, x + 9, y + 6, width - 24.5f, height - 12)) {
            return true;
        }
        return false;
    }
}
