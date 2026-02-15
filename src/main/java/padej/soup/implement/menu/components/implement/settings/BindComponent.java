package padej.soup.implement.menu.components.implement.settings;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.ColorHelper;
import org.lwjgl.glfw.GLFW;
import padej.soup.api.feature.module.setting.implement.BindSetting;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.StringUtil;

import static padej.soup.api.system.font.Fonts.Type.INTER_BOLD;

public class BindComponent extends AbstractSettingComponent {
    private final BindSetting setting;
    private boolean binding;

    public BindComponent(BindSetting setting) {
        super(setting);
        this.setting = setting;
    }


    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateVisibilityAnimation();

        boolean isModified = setting.isModified();
        float textOffset = isModified ? ResetIconComponent.getTextOffset() : 0;

        MatrixStack matrix = context.getMatrices();

        String bindName = StringUtil.getBindName(setting.getKey());
        String name = binding ? "(" + bindName + ") ..." : bindName;
        float stringWidth = Fonts.getSize(13, INTER_BOLD).getStringWidth(name) - 2;

        String wrapped = StringUtil.wrap(setting.getLocalizedName(), (int) (width - 74 - textOffset), 14);
        float wrappedHeight = Fonts.getSize(14).getStringHeight(wrapped);
        height = (int) (18 + Math.max(0, (wrappedHeight - 14) / 2));

        rectangle.render(ShapeProperties.create(matrix, x + width - stringWidth - 17, y + height / 2 - 5.75f, stringWidth + 10, 11.5f)
                .round(2).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getGuiRectColor(1F)).build());

        int bindingColor = ColorHelper.getArgb(255, 135, 136, 148);

        int textColor = ColorUtil.multAlpha(ColorUtil.getText(), currentAlpha);

        Fonts.getSize(13, INTER_BOLD).drawString(matrix, name, x + width - 12 - stringWidth - 1, y + height / 2 - 1 + 0.25f, bindingColor);

        resetIcon.position(x, y).alpha(currentAlpha).modified(isModified).render(matrix);

        float textX = x + 9 + textOffset;
        Fonts.getSize(14, INTER_BOLD).drawString(matrix, wrapped, textX, y + 9, textColor);
    }


    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && resetIcon.isHovered(mouseX, mouseY)) {
            setting.reset();
            return true;
        }

        if (button == 0 && MathUtil.isHovered(mouseX, mouseY, x, y, width, height)) {
            binding = !binding;
            return true;
        }

        if (binding && button > 1) {
            setting.setKey(button);
            binding = false;
            return true;
        }

        if (binding && button == 0) {
            binding = false;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isHover(double mouseX, double mouseY) {
        if (!setting.isVisible()) {
            return false;
        }
        return MathUtil.isHovered(mouseX, mouseY, x, y, width, height);
    }
    
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (binding) {
            int key = keyCode == GLFW.GLFW_KEY_DELETE ? -1 : keyCode;
            setting.setKey(key);
            binding = false;
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
