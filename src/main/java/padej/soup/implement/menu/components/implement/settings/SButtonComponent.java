package padej.soup.implement.menu.components.implement.settings;

import padej.soup.api.system.localization.LocalizationManager;
import padej.soup.base.util.color.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import padej.soup.api.feature.module.setting.implement.ButtonSetting;
import padej.soup.api.system.font.Fonts;
import padej.soup.base.util.other.StringUtil;
import padej.soup.implement.menu.components.implement.other.ButtonComponent;
import padej.soup.base.util.math.MathUtil;

import static padej.soup.api.system.font.Fonts.Type.INTER_BOLD;

public class SButtonComponent extends AbstractSettingComponent {
    private final ButtonComponent buttonComponent = new ButtonComponent();
    private final ButtonSetting setting;

    public SButtonComponent(ButtonSetting setting) {
        super(setting);
        this.setting = setting;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateVisibilityAnimation();

        boolean isModified = setting.isModified();
        float textOffset = isModified ? ResetIconComponent.getTextOffset() : 0;

        String wrapped = StringUtil.wrap(setting.getLocalizedName(), (int) (width - 89 - textOffset), 14);
        float wrappedHeight = Fonts.getSize(14).getStringHeight(wrapped);
        height = (int) (18 + Math.max(0, (wrappedHeight - 14) / 2));

        int textColor = ColorUtil.multAlpha(ColorUtil.getText(), currentAlpha);

        resetIcon.position(x, y).alpha(currentAlpha).modified(isModified).render(context.getMatrices());

        float textX = x + 9 + textOffset;
        Fonts.getSize(14, INTER_BOLD).drawString(context.getMatrices(), wrapped, textX, y + 9, textColor);

        ((ButtonComponent) buttonComponent.setText(LocalizationManager.getInstance().get("module.setting.button_click"))
                .setRunnable(setting.getRunnable())
                .position(x + width - 9 - buttonComponent.width, y + height / 2 - 6))
                .render(context, mouseX, mouseY, delta);
    }


    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && resetIcon.isHovered(mouseX, mouseY)) {
            setting.reset();
            return true;
        }

        if (buttonComponent.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isHover(double mouseX, double mouseY) {
        if (!setting.isVisible()) {
            return false;
        }
        if (MathUtil.isHovered(mouseX, mouseY, x + width - 9 - buttonComponent.width, y + height / 2 - 6, buttonComponent.width, buttonComponent.height)) {
            return true;
        }
        return MathUtil.isHovered(mouseX, mouseY, x + 9, y + 6, width - buttonComponent.width - 18, height - 12);
    }
}
