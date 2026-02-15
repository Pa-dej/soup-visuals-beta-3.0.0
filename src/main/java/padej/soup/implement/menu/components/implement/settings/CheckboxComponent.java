package padej.soup.implement.menu.components.implement.settings;

import padej.soup.base.util.color.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.system.font.Fonts;
import padej.soup.base.util.other.StringUtil;
import padej.soup.implement.menu.components.implement.other.CheckComponent;
import padej.soup.base.util.math.MathUtil;

import static padej.soup.api.system.font.Fonts.Type.INTER_BOLD;

public class CheckboxComponent extends AbstractSettingComponent {
    private final CheckComponent checkComponent = new CheckComponent();
    private final BooleanSetting setting;

    public CheckboxComponent(BooleanSetting setting) {
        super(setting);
        this.setting = setting;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateVisibilityAnimation();

        boolean isModified = setting.isModified();
        float textOffset = isModified ? ResetIconComponent.getTextOffset() : 0;

        String wrapped = StringUtil.wrap(setting.getLocalizedName(), (int) (width - 30 - textOffset), 14);
        float wrappedHeight = Fonts.getSize(14).getStringHeight(wrapped);
        height = (int) (18 + Math.max(0, (wrappedHeight - 14) / 2));

        int textColor = ColorUtil.multAlpha(ColorUtil.getText(), currentAlpha);

        resetIcon.position(x, y).alpha(currentAlpha).modified(isModified).render(context.getMatrices());

        float textX = x + 9 + textOffset;
        Fonts.getSize(14, INTER_BOLD).drawString(context.getMatrices(), wrapped, textX, y + 9, textColor);

        ((CheckComponent) checkComponent.position(x + width - 16, y + height / 2 - 3.5F))
                .setRunnable(() -> setting.setValue(!setting.isValue()))
                .setState(setting.isValue())
                .render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && resetIcon.isHovered(mouseX, mouseY)) {
            setting.reset();
            return true;
        }

        if (checkComponent.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isHover(double mouseX, double mouseY) {
        if (!setting.isVisible()) {
            return false;
        }
        if (MathUtil.isHovered(mouseX, mouseY, x + 9, y + 7, 7, 7)) {
            return true;
        }
        return MathUtil.isHovered(mouseX, mouseY, x + 20, y + 7.5F, width - 20, 14);
    }
}
