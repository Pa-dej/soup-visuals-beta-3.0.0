package padej.soup.implement.menu.components.implement.settings;

import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.system.font.Fonts;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.StringUtil;
import padej.soup.implement.menu.components.implement.other.CheckComponent;
import padej.soup.implement.menu.components.implement.other.SettingComponent;
import padej.soup.implement.menu.components.implement.window.AbstractWindow;
import padej.soup.implement.menu.components.implement.window.implement.settings.group.GroupWindow;
import net.minecraft.client.gui.DrawContext;

import static padej.soup.api.system.font.Fonts.Type.INTER_BOLD;

public class GroupComponent extends AbstractSettingComponent {
    private final CheckComponent checkComponent = new CheckComponent();
    private final SettingComponent settingComponent = new SettingComponent();

    private final GroupSetting setting;

    public GroupComponent(GroupSetting setting) {
        super(setting);
        this.setting = setting;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateVisibilityAnimation();

        boolean isModified = setting.isModified();
        float textOffset = isModified ? ResetIconComponent.getTextOffset() : 0;

        String wrapped = StringUtil.wrap(setting.getLocalizedName(), (int) (width - 42 - textOffset), 14);
        float wrappedHeight = Fonts.getSize(14).getStringHeight(wrapped);
        height = (int) (18 + Math.max(0, (wrappedHeight - 14) / 2));

        int textColor = ColorUtil.multAlpha(ColorUtil.getText(), currentAlpha);

        resetIcon.position(x, y).alpha(currentAlpha).modified(isModified).render(context.getMatrices());

        float textX = x + 9 + textOffset;
        Fonts.getSize(14, INTER_BOLD).drawString(context.getMatrices(), wrapped, textX, y + 9, textColor);

        boolean isWindowOpen = isGroupWindowOpen();

        if (setting.isCheckbox()) {
            ((CheckComponent) checkComponent.position(x + width - 15, y + height / 2 - 3.5F))
                    .setRunnable(() -> setting.setValue(!setting.isValue()))
                    .setState(setting.isValue())
                    .render(context, mouseX, mouseY, delta);

            ((SettingComponent) settingComponent.position(x + width - 27, y + height / 2 - 2))
                    .setRunnable(() -> spawnWindow(mouseX, mouseY))
                    .setWindowOpen(isWindowOpen)
                    .render(context, mouseX, mouseY, delta);
        } else {
            ((SettingComponent) settingComponent.position(x + width - 15, y + height / 2 - 2))
                    .setRunnable(() -> spawnWindow(mouseX, mouseY))
                    .setWindowOpen(isWindowOpen)
                    .render(context, mouseX, mouseY, delta);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && resetIcon.isHovered(mouseX, mouseY)) {
            setting.reset();
            return true;
        }

        if (setting.isCheckbox() && checkComponent.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (settingComponent.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isHover(double mouseX, double mouseY) {
        if (!setting.isVisible()) {
            return false;
        }
        if (setting.isCheckbox() && MathUtil.isHovered(mouseX, mouseY, x + width - 16, y + height / 2 - 3.5F, 7, 7)) {
            return true;
        }
        if (setting.isCheckbox()) {
            if (MathUtil.isHovered(mouseX, mouseY, x + width - 27, y + height / 2 - 2, 12, 12)) {
                return true;
            }
        } else {
            if (MathUtil.isHovered(mouseX, mouseY, x + width - 15, y + height / 2 - 2, 12, 12)) {
                return true;
            }
        }
        return MathUtil.isHovered(mouseX, mouseY, x + 9, y + 6, width - 27, height - 12);
    }

    private void spawnWindow(int mouseX, int mouseY) {
        AbstractWindow existingWindow = null;

        for (AbstractWindow window : windowManager.getWindows()) {
            if (window instanceof GroupWindow && ((GroupWindow) window).getSetting() == setting) {
                existingWindow = window;
                break;
            }
        }

        if (existingWindow != null) {
            closeChildGroupWindows(setting);
            windowManager.delete(existingWindow);
        } else {
            int windowWidth = 137;
            int windowHeight = 200;

            int windowX = mouseX + 5;
            int windowY = mouseY + 5;

            int screenWidth = mc.getWindow().getScaledWidth();
            int screenHeight = mc.getWindow().getScaledHeight();

            windowX = Math.max(0, Math.min(windowX, screenWidth - windowWidth));
            windowY = Math.max(0, Math.min(windowY, screenHeight - windowHeight));

            AbstractWindow groupWindow = new GroupWindow(setting)
                    .position(windowX, windowY)
                    .size(windowWidth, 23)
                    .draggable(false);

            windowManager.add(groupWindow);
        }
    }

    private void closeChildGroupWindows(GroupSetting parentSetting) {
        java.util.List<AbstractWindow> windowsCopy = new java.util.ArrayList<>(windowManager.getWindows());

        for (Setting childSetting : parentSetting.getSubSettings()) {
            if (childSetting instanceof GroupSetting groupSetting) {
                closeChildGroupWindows(groupSetting);

                for (AbstractWindow window : windowsCopy) {
                    if (window instanceof GroupWindow groupWindow) {
                        if (groupWindow.getSetting() == groupSetting) {
                            windowManager.delete(window);
                            break;
                        }
                    }
                }
            }
        }
    }

    private boolean isGroupWindowOpen() {
        for (AbstractWindow window : windowManager.getWindows()) {
            if (window instanceof GroupWindow groupWindow) {
                if (groupWindow.getSetting() == setting) {
                    return true;
                }
            }
        }
        return false;
    }
}
