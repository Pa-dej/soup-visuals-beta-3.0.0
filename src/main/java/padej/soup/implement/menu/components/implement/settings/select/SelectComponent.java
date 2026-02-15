package padej.soup.implement.menu.components.implement.settings.select;

import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.StringUtil;
import padej.soup.implement.menu.components.implement.settings.AbstractSettingComponent;
import padej.soup.implement.menu.components.implement.settings.ResetIconComponent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

import static padej.soup.api.system.font.Fonts.Type.INTER_BOLD;

public class SelectComponent extends AbstractSettingComponent {
    private final List<SelectedButton> selectedButtons = new ArrayList<>();

    private static final List<SelectComponent> openDropdowns = new ArrayList<>();

    private final SelectSetting setting;
    private boolean open;

    private float dropdownListX,
            dropDownListY,
            dropDownListWidth,
            dropDownListHeight;

    private final Animation alphaAnimation = new DecelerateAnimation()
            .setMs(300).setValue(1);

    private final Animation slideAnimation = new DecelerateAnimation()
            .setMs(250).setValue(1);

    public SelectComponent(SelectSetting setting) {
        super(setting);
        this.setting = setting;

        alphaAnimation.setDirection(Direction.BACKWARDS);
        slideAnimation.setDirection(Direction.BACKWARDS);

        for (String s : setting.getList()) {
            selectedButtons.add(new SelectedButton(setting, s));
        }
    }

    private void setOpen(boolean open) {
        if (this.open == open) return;

        this.open = open;
        if (open) {
            closeAllDropdowns();
            openDropdowns.add(this);
        } else {
            openDropdowns.remove(this);
        }
    }

    public static void closeAllDropdowns() {
        for (SelectComponent dropdown : new ArrayList<>(openDropdowns)) {
            dropdown.open = false;
        }
        openDropdowns.clear();
    }

    public static void handleGlobalClick(double mouseX, double mouseY) {
        for (SelectComponent dropdown : new ArrayList<>(openDropdowns)) {
            if (!dropdown.isHover(mouseX, mouseY)) {
                dropdown.setOpen(false);
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateVisibilityAnimation();

        boolean isModified = setting.isModified();
        float textOffset = isModified ? ResetIconComponent.getTextOffset() : 0;

        MatrixStack matrices = context.getMatrices();
        Matrix4f positionMatrix = matrices.peek().getPositionMatrix();

        String wrapped = StringUtil.wrap(setting.getLocalizedName(), (int) (width - 89 - textOffset), 14);
        float wrappedHeight = Fonts.getSize(14).getStringHeight(wrapped);
        height = (int) (18 + Math.max(0, (wrappedHeight - 14) / 2));

        List<String> fullSettingsList = setting.getList();

        this.dropdownListX = x + width - 75 + 2 + 5;
        this.dropDownListY = y + height + 2;
        this.dropDownListWidth = 66 - 5;
        this.dropDownListHeight = fullSettingsList.size() * 12;

        alphaAnimation.setDirection(open ? Direction.FORWARDS : Direction.BACKWARDS);
        slideAnimation.setDirection(open ? Direction.FORWARDS : Direction.BACKWARDS);

        renderSelected(matrices);
        if (!alphaAnimation.isFinished(Direction.BACKWARDS)) renderSelectList(context, mouseX, mouseY, delta);

        int textColor = ColorUtil.multAlpha(ColorUtil.getText(), currentAlpha);
        int descColor = ColorUtil.multAlpha(ColorUtil.getDescription(), currentAlpha);

        resetIcon.position(x, y).alpha(currentAlpha).modified(isModified).render(matrices);

        float textX = x + 9 + textOffset;
        Fonts.getSize(14, INTER_BOLD).drawString(matrices, wrapped, textX, y + 9, textColor);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (resetIcon.isHovered(mouseX, mouseY)) {
                setting.reset();
                return true;
            }

            float buttonY = y + height / 2 - 7;
            if (MathUtil.isHovered(mouseX, mouseY, x + width - 75 + 2, buttonY, 66, 14)) {
                SoundManager.playSound(SoundManager.CLICK);
                setOpen(!open);
                return true;
            } else if (open && !isHoveredList(mouseX, mouseY)) {
                setOpen(false);
                return true;
            }

            if (open) {
                for (SelectedButton selectedButton : selectedButtons) {
                    if (selectedButton.mouseClicked(mouseX, mouseY, button)) {
                        return true;
                    }
                }
                if (isHoveredList(mouseX, mouseY)) {
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }


    @Override
    public boolean isHover(double mouseX, double mouseY) {
        float buttonY = y + height / 2 - 7;
        if (MathUtil.isHovered(mouseX, mouseY, x + width - 75 + 2, buttonY, 66, 14)) {
            return true;
        }
        if (MathUtil.isHovered(mouseX, mouseY, x + 9, y + 6, width - 75 - 9, height - 12)) {
            return true;
        }
        return open && isHoveredList(mouseX, mouseY);
    }


    private void renderSelected(MatrixStack matrices) {
        float buttonY = y + height / 2 - 7;
        rectangle.render(ShapeProperties.create(matrices, x + width - 75 + 2 + 5, buttonY, 66 - 5, 14)
                .round(2).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getGuiRectColor(1)).build());

        String selectedName = String.join(", ", setting.getSelected());

        Fonts.getSize(12, INTER_BOLD).drawString(matrices, selectedName, x + width - 75 + 3 + 2 + 5, buttonY + 6, ColorUtil.getText());

        rectangle.render(ShapeProperties.create(matrices, x + width - 20 + 2, buttonY + 1, 10, 12)
                .round(3).color(ColorUtil.getGuiRectColor(0), ColorUtil.getGuiRectColor(0), ColorUtil.getGuiRectColor(1), ColorUtil.getGuiRectColor(1)).build());
    }

    private void renderSelectList(DrawContext context, int mouseX, int mouseY, float delta) {
        float opacity = alphaAnimation.getOutput().floatValue();
        float slideProgress = slideAnimation.getOutput().floatValue();

        float animatedHeight = dropDownListHeight * slideProgress;
        float animatedY = dropDownListY;

        context.getMatrices().push();

        rectangle.render(ShapeProperties.create(context.getMatrices(), dropdownListX, animatedY, dropDownListWidth, animatedHeight)
                .round(3).thickness(2).outlineColor(ColorUtil.getOutline(opacity, 1)).color(ColorUtil.getGuiRectColor(opacity)).build());

        float offset = dropDownListY;
        int visibleButtons = Math.max(1, (int) (selectedButtons.size() * slideProgress));

        for (int i = 0; i < Math.min(visibleButtons, selectedButtons.size()); i++) {
            SelectedButton button = selectedButtons.get(i);
            button.x = dropdownListX;
            button.y = offset;
            button.width = dropDownListWidth;
            button.height = 12;

            button.setAlpha(opacity);

            if (offset + 12 <= animatedY + animatedHeight) {
                button.render(context, mouseX, mouseY, delta);
            }
            offset += 12;
        }

        context.getMatrices().pop();
    }

    public void renderTooltips(DrawContext context) {
    }


    private boolean isHoveredList(double mouseX, double mouseY) {
        float slideProgress = slideAnimation.getOutput().floatValue();
        float animatedHeight = dropDownListHeight * slideProgress;
        return MathUtil.isHovered(mouseX, mouseY, dropdownListX, dropDownListY - 16, dropDownListWidth, animatedHeight + 16);
    }

    public float getExpandedHeight() {
        if (!open || slideAnimation.getOutput().floatValue() < 0.01f) {
            return height;
        }
        float slideProgress = slideAnimation.getOutput().floatValue();
        float dropdownHeight = dropDownListHeight * slideProgress;
        return height + 2 + dropdownHeight;
    }
}