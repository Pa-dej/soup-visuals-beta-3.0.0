package padej.soup.implement.menu.components.implement.category;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.render.ScissorManager;
import padej.soup.core.Main;
import padej.soup.implement.menu.MenuScreen;
import padej.soup.implement.menu.components.AbstractComponent;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.MultiSelectSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.implement.menu.components.implement.module.ModuleComponent;
import padej.soup.implement.menu.components.implement.other.ActivityCalendarComponent;
import padej.soup.implement.menu.components.implement.other.ConfigManagerComponent;
import padej.soup.implement.menu.components.implement.other.FriendsListComponent;
import padej.soup.implement.menu.components.implement.other.ModuleDescriptionComponent;
import padej.soup.implement.menu.components.implement.settings.AbstractSettingComponent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

import java.util.*;

public class CategoryComponent extends AbstractComponent {
    private final List<ModuleComponent> moduleComponents = new ArrayList<>();
    private static final Set<ModuleComponent> globalModuleComponents = new HashSet<>();
    @Getter
    private final ModuleCategory category;
    private ActivityCalendarComponent activityCalendarComponent;
    private final FriendsListComponent friendsListComponent;
    @Getter
    private final ConfigManagerComponent configManagerComponent;

    private final Animation alphaAnimation = new DecelerateAnimation().setMs(300).setValue(1);
    private final Animation hoverAnimation = new DecelerateAnimation().setMs(200).setValue(0.15f);
    private final Animation selectionAnimation = new DecelerateAnimation().setMs(300).setValue(1);

    private final Map<ModuleComponent, Integer> assignedColumns = new HashMap<>();
    private ModuleCategory lastCategory = null;
    private String lastSearchText = "";
    private boolean isInitialized = false;

    private long lastConfigSaveTime = 0;
    private static final long CONFIG_SAVE_INTERVAL = 4000;

    private int mouseX = 0;
    private int mouseY = 0;


    private void initialize() {
        List<Module> modules = Main.getInstance()
                .getModuleRepository()
                .modules();

        modules.sort((a, b) -> Integer.compare(countAllSettings(b), countAllSettings(a)));

        for (Module module : modules) {
            if (!module.isVisible()) {
                continue;
            }

            ModuleComponent newComponent = new ModuleComponent(module);

            if (globalModuleComponents.add(newComponent)) {
                moduleComponents.add(newComponent);
            }
        }
    }

    public CategoryComponent(ModuleCategory category) {
        this.category = category;
        initialize();
        if (Main.getInstance().getActivityManager() != null) {
            this.activityCalendarComponent = new ActivityCalendarComponent(Main.getInstance().getActivityManager());
        }
        this.friendsListComponent = new FriendsListComponent();
        this.configManagerComponent = new ConfigManagerComponent();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MenuScreen menuScreen = MenuScreen.INSTANCE;
        globalModuleComponents.clear();
        Matrix4f positionMatrix = context.getMatrices().peek().getPositionMatrix();
        ScissorManager scissorManager = Main.getInstance().getScissorManager();

        this.mouseX = mouseX;
        this.mouseY = mouseY;

        if (menuScreen.getCategory() == ModuleCategory.HOME &&
                category == ModuleCategory.HOME &&
                mc.currentScreen == menuScreen) {
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastConfigSaveTime >= CONFIG_SAVE_INTERVAL) {
                lastConfigSaveTime = currentTime;
                if (configManagerComponent != null) {
                    configManagerComponent.saveActiveConfigIfExists();
                }
            }
        } else {
            lastConfigSaveTime = 0;
        }

        if (category != ModuleCategory.PERSONAL_INFO && category != ModuleCategory.SEARCH && category != ModuleCategory.HOME) {
            drawCategoryTab(context, context.getMatrices(), mouseX, mouseY);
        }

        if (menuScreen.getCategory() == ModuleCategory.PERSONAL_INFO) {
            if (category == ModuleCategory.PERSONAL_INFO) {
                float offsetX = 33, offsetY = 28;

                scissorManager.push(positionMatrix,
                        menuScreen.x + offsetX,
                        menuScreen.y + offsetY,
                        menuScreen.width - offsetX,
                        menuScreen.height - offsetY - 1);

                renderStatsContent(context, menuScreen, mouseX, mouseY, delta);

                scissorManager.pop();

                renderStatsTooltips(context, mouseX, mouseY);
            }
            return;
        }

        if (menuScreen.getCategory() == ModuleCategory.HOME) {
            if (category == ModuleCategory.HOME) {
                float offsetX = 33, offsetY = 28;

                scissorManager.push(positionMatrix,
                        menuScreen.x + offsetX,
                        menuScreen.y + offsetY,
                        menuScreen.width - offsetX,
                        menuScreen.height - offsetY - 1);

                renderHomeContent(context, menuScreen, mouseX, mouseY, delta);

                scissorManager.pop();
            }
            return;
        }

        ModuleCategory currentCategory = menuScreen.getCategory();
        String currentSearchText = menuScreen.getSearchComponent().getText().toLowerCase();

        if (!isInitialized && currentCategory == category) {
            isInitialized = true;
            lastCategory = currentCategory;
            lastSearchText = currentSearchText;
            assignColumns();
        } else if (!currentCategory.equals(lastCategory) || !currentSearchText.equals(lastSearchText)) {
            lastCategory = currentCategory;
            lastSearchText = currentSearchText;
            assignColumns();
        }

        int[] offsets = calculateOffsets();
        int columnWidth = 130;
        int columnGapX = 10;
        int columnGapY = 10;
        float offsetX = 33, offsetY = 28;

        scissorManager.push(positionMatrix,
                menuScreen.x + offsetX,
                menuScreen.y + offsetY,
                menuScreen.width - offsetX,
                menuScreen.height - offsetY - 1);

        for (int i = moduleComponents.size() - 1; i >= 0; i--) {
            ModuleComponent component = moduleComponents.get(i);

            if (shouldRenderComponent(component)) {
                int componentHeight = component.getComponentHeight() + columnGapY;
                int column = getModuleColumn(i);

                component.x = menuScreen.x + 42 + (column * (columnWidth + columnGapX));
                component.y = (float) (menuScreen.y + 32 + columnGapY + offsets[column] - componentHeight + smoothedScroll);
                component.width = columnWidth;

                component.render(context, mouseX, mouseY, delta);

                offsets[column] -= componentHeight;
            }
        }

        scissorManager.pop();

        renderTooltips(context);

        int maxScrollHeight = calculateMaxScrollHeight();
        scroll = MathHelper.clamp(scroll, -maxScrollHeight, 0);
        smoothedScroll = MathUtil.interpolateSmooth(2, smoothedScroll, scroll);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        MenuScreen menuScreen = MenuScreen.INSTANCE;
        if (category != ModuleCategory.PERSONAL_INFO && category != ModuleCategory.SEARCH && category != ModuleCategory.HOME) {
            float iconSize = 11f;
            float padding = 6;
            float outlineSize = iconSize + padding * 2;
            float iconX = x + (width - iconSize) / 2.0f;
            float iconY = y + (height - iconSize) / 2.0f;
            float outlineX = iconX - padding;
            float outlineY = iconY - padding;

            if (MathUtil.isHovered(mouseX, mouseY, outlineX, outlineY, outlineSize, outlineSize) && button == 0) {
                if (!MenuScreen.INSTANCE.getCategory().equals(category)) {
                    SoundManager.playSound(SoundManager.CHANGE_CATEGORY, 2.0f, 1.3f);
                }
                MenuScreen.INSTANCE.setCategory(category);
            }
        }

        float offsetX = 33, offsetY = 28;
        if (MathUtil.isHovered(mouseX, mouseY, menuScreen.x + offsetX, menuScreen.y + offsetY, menuScreen.width - offsetX, menuScreen.height - offsetY)) {
            if (menuScreen.getCategory() == ModuleCategory.PERSONAL_INFO && category == ModuleCategory.PERSONAL_INFO) {
                if (activityCalendarComponent != null && activityCalendarComponent.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
            }

            if (menuScreen.getCategory() == ModuleCategory.HOME && category == ModuleCategory.HOME) {
                if (friendsListComponent != null && friendsListComponent.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
                if (configManagerComponent != null && configManagerComponent.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
            }

            boolean isAnyComponentHovered = moduleComponents.stream()
                    .anyMatch(moduleComponent -> moduleComponent.isHover(mouseX, mouseY));

            if (isAnyComponentHovered) {
                for (ModuleComponent moduleComponent : moduleComponents) {
                    if (shouldRenderComponent(moduleComponent) && moduleComponent.isHover(mouseX, mouseY)) {
                        if (moduleComponent.mouseClicked(mouseX, mouseY, button)) {
                            return true;
                        }
                    }
                }
                return super.mouseClicked(mouseX, mouseY, button);
            }

        }
        return super.mouseClicked(mouseX, mouseY, button);
    }


    @Override
    public boolean isHover(double mouseX, double mouseY) {
        moduleComponents.forEach(moduleComponent -> moduleComponent.isHover(mouseX, mouseY));

        for (ModuleComponent moduleComponent : moduleComponents) {
            if (moduleComponent.isHover(mouseX, mouseY)) {
                return true;
            }
        }
        return super.isHover(mouseX, mouseY);
    }


    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        moduleComponents.forEach(moduleComponent -> moduleComponent.mouseReleased(mouseX, mouseY, button));
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        MenuScreen menuScreen = MenuScreen.INSTANCE;
        float offsetX = 33, offsetY = 28;
        if (MathUtil.isHovered(mouseX, mouseY, menuScreen.x + offsetX, menuScreen.y + offsetY, menuScreen.width - offsetX, menuScreen.height - offsetY)) {
            if (menuScreen.getCategory() == ModuleCategory.HOME && category == ModuleCategory.HOME) {
                if (friendsListComponent != null && friendsListComponent.mouseScrolled(mouseX, mouseY, amount)) {
                    return true;
                }
                if (configManagerComponent != null && configManagerComponent.mouseScrolled(mouseX, mouseY, amount)) {
                    return true;
                }
            } else {
                scroll += amount * 20;
            }
        }

        moduleComponents.forEach(moduleComponent -> {
            if (shouldRenderComponent(moduleComponent)) {
                moduleComponent.mouseScrolled(mouseX, mouseY, amount);
            }
        });
        return super.mouseScrolled(mouseX, mouseY, amount);
    }


    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        MenuScreen menuScreen = MenuScreen.INSTANCE;

        if (menuScreen.getCategory() == ModuleCategory.HOME && category == ModuleCategory.HOME) {
            if (friendsListComponent != null && friendsListComponent.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            if (configManagerComponent != null && configManagerComponent.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
        }

        moduleComponents.forEach(moduleComponent -> {
            if (shouldRenderComponent(moduleComponent)) {
                moduleComponent.keyPressed(keyCode, scanCode, modifiers);
            }
        });

        return super.keyPressed(keyCode, scanCode, modifiers);
    }


    @Override
    public boolean charTyped(char chr, int modifiers) {
        MenuScreen menuScreen = MenuScreen.INSTANCE;

        if (menuScreen.getCategory() == ModuleCategory.HOME && category == ModuleCategory.HOME) {
            if (friendsListComponent != null && friendsListComponent.charTyped(chr, modifiers)) {
                return true;
            }
            if (configManagerComponent != null && configManagerComponent.charTyped(chr, modifiers)) {
                return true;
            }
        }

        moduleComponents.forEach(moduleComponent -> {
            if (shouldRenderComponent(moduleComponent)) {
                moduleComponent.charTyped(chr, modifiers);
            }
        });
        return super.charTyped(chr, modifiers);
    }


    private void drawCategoryTab(DrawContext context, MatrixStack matrix, int mouseX, int mouseY) {
        float iconSize = 11f;
        float padding = 6;
        float outlineSize = iconSize + padding * 2;
        float iconX = x + (width - iconSize) / 2.0f;
        float iconY = y + (height - iconSize) / 2.0f;
        float outlineX = iconX - padding;
        float outlineY = iconY - padding;

        boolean isSelected = MenuScreen.INSTANCE.getCategory() == category;
        selectionAnimation.setDirection(isSelected ? Direction.FORWARDS : Direction.BACKWARDS);

        boolean isHovered = MathUtil.isHovered(mouseX, mouseY, outlineX, outlineY, outlineSize, outlineSize);
        hoverAnimation.setDirection(isHovered ? Direction.FORWARDS : Direction.BACKWARDS);

        float hoverScale = 1.0f + hoverAnimation.getOutput().floatValue();
        float selectionProgress = selectionAnimation.getOutput().floatValue();

        MathUtil.scale(matrix, x + width / 2.0f, y + height / 2.0f, hoverScale, () -> {
            String texture = "textures/modules/" + category.getIdentifier() + ".png";

            int descriptionColor = ColorUtil.getDescription();
            int clientColor = ColorUtil.getClientColor();
            int iconColor = ColorUtil.overCol(descriptionColor, clientColor, selectionProgress);

            image.setTexture(texture).render(ShapeProperties.create(matrix, iconX, iconY, iconSize, iconSize).color(iconColor).build());
        });
    }


    private void assignColumns() {
        assignedColumns.clear();

        if (category == ModuleCategory.CLIENT) {
            int columnIndex = 0;
            for (int i = moduleComponents.size() - 1; i >= 0; i--) {
                ModuleComponent component = moduleComponents.get(i);
                if (component.getModule().getCategory() == ModuleCategory.CLIENT) {
                    String moduleName = component.getModule().getVisibleName();
                    int targetColumn = switch (moduleName) {
                        case "Theme" -> 0;
                        case "Fake Player", "Key Bind" -> 1;
                        default -> columnIndex++ % 2;
                    };

                    assignedColumns.put(component, targetColumn);
                }
            }
            return;
        }

        int columnIndex = 0;
        for (int i = moduleComponents.size() - 1; i >= 0; i--) {
            ModuleComponent component = moduleComponents.get(i);
            if (shouldRenderComponent(component)) {
                int targetColumn = columnIndex % 2;
                assignedColumns.put(component, targetColumn);
                columnIndex++;
            }
        }
    }

    private int getModuleColumn(int moduleIndex) {
        ModuleComponent component = moduleComponents.get(moduleIndex);
        return assignedColumns.getOrDefault(component, 0);
    }

    private int[] calculateOffsets() {
        int[] offsets = new int[2];
        int columnGapY = 10;

        for (int i = moduleComponents.size() - 1; i >= 0; i--) {
            ModuleComponent component = moduleComponents.get(i);
            if (shouldRenderComponent(component)) {
                int componentHeight = component.getComponentHeight() + columnGapY;
                int column = getModuleColumn(i);
                offsets[column] += componentHeight;
            }
        }
        return offsets;
    }

    private int calculateMaxScrollHeight() {
        MenuScreen menuScreen = MenuScreen.INSTANCE;
        int[] offsets = calculateOffsets();
        int maxColumnHeight = Math.max(offsets[0], offsets[1]);
        int visibleHeight = menuScreen.height - 38;
        int maxScroll = maxColumnHeight - visibleHeight;
        return Math.max(0, maxScroll);
    }

    private boolean shouldRenderComponent(ModuleComponent component) {
        MenuScreen menuScreen = MenuScreen.INSTANCE;
        ModuleCategory moduleCategory = component.getModule().getCategory();
        ModuleCategory currentCategory = menuScreen.getCategory();
        String searchText = menuScreen.getSearchComponent().getText().toLowerCase();

        if (currentCategory == ModuleCategory.SEARCH) {
            if (searchText.equalsIgnoreCase("")) {
                return false;
            }

            String moduleName = component.getModule().getLocalizedName().toLowerCase();
            if (moduleName.contains(searchText)) {
                return true;
            }

            return component.getModule().settings().stream().anyMatch(setting ->
                    searchInSetting(setting, searchText)
            );
        }

        return moduleCategory.equals(currentCategory);
    }

    private boolean searchInSetting(Setting setting, String searchText) {
        if (setting.getLocalizedName().toLowerCase().contains(searchText)) {
            return true;
        }

        if (setting.getLocalizedDescription() != null && setting.getLocalizedDescription().toLowerCase().contains(searchText)) {
            return true;
        }

        if (setting instanceof SelectSetting selectSetting) {
            if (selectSetting.getList() != null) {
                return selectSetting.getList().stream()
                        .anyMatch(option -> option.toLowerCase().contains(searchText));
            }
        }

        if (setting instanceof MultiSelectSetting multiSelectSetting) {
            if (multiSelectSetting.getList() != null) {
                return multiSelectSetting.getList().stream()
                        .anyMatch(option -> option.toLowerCase().contains(searchText));
            }
        }

        if (setting instanceof GroupSetting groupSetting) {
            return groupSetting.getSubSettings().stream().anyMatch(subSetting ->
                    searchInSetting(subSetting, searchText)
            );
        }

        return false;
    }

    private void renderStatsContent(DrawContext context, MenuScreen menuScreen, int mouseX, int mouseY, float delta) {
        float contentX = menuScreen.x + 36;
        float contentY = menuScreen.y - 40;

        if (activityCalendarComponent != null) {
            activityCalendarComponent.x = contentX - 3;
            activityCalendarComponent.y = contentY + 75;
            activityCalendarComponent.render(context, mouseX, mouseY, delta);
        }
    }

    private void renderHomeContent(DrawContext context, MenuScreen menuScreen, int mouseX, int mouseY, float delta) {
        float contentX = menuScreen.x + 41;
        float contentY = menuScreen.y + 32;

        if (friendsListComponent != null) {
            friendsListComponent.x = contentX;
            friendsListComponent.y = contentY;
            friendsListComponent.width = 120;
            friendsListComponent.render(context, mouseX, mouseY, delta);
        }

        if (configManagerComponent != null) {
            configManagerComponent.x = contentX + 130;
            configManagerComponent.y = contentY;
            configManagerComponent.width = 150 - 10;
            configManagerComponent.render(context, mouseX, mouseY, delta);
        }
    }

    private void renderStatsTooltips(DrawContext context, int mouseX, int mouseY) {
        if (activityCalendarComponent != null && activityCalendarComponent.hoveredDate != null && activityCalendarComponent.hoveredActivity != null) {
            activityCalendarComponent.renderTooltip(context, mouseX, mouseY);
        }
    }

    private void renderTooltips(DrawContext context) {
        MenuScreen menuScreen = MenuScreen.INSTANCE;
        ModuleDescriptionComponent descriptionComponent = menuScreen.getModuleDescriptionComponent();

        if (descriptionComponent != null) {
            if (windowManager.isMouseOverAnyWindow(mouseX, mouseY)) {
                return;
            }

            ModuleComponent hoveredModule = null;
            AbstractSettingComponent hoveredSetting = null;

            for (ModuleComponent moduleComponent : moduleComponents) {
                if (shouldRenderComponent(moduleComponent) && moduleComponent.isHover(mouseX, mouseY)) {
                    hoveredModule = moduleComponent;

                    float headerHeight = moduleComponent.getModule().isShowEnable() ? 40 : 28;
                    if (mouseY < moduleComponent.y + headerHeight) {
                        descriptionComponent.setHoveredModule(hoveredModule.getModule());
                        descriptionComponent.render(context, mouseX, mouseY, 0);
                        return;
                    } else {
                        for (AbstractSettingComponent settingComponent : moduleComponent.getComponents()) {
                            if (settingComponent.isHover(mouseX, mouseY)) {
                                hoveredSetting = settingComponent;
                                break;
                            }
                        }

                        if (hoveredSetting != null) {
                            descriptionComponent.setHoveredSetting(hoveredSetting.getSetting());
                            descriptionComponent.render(context, mouseX, mouseY, 0);
                            return;
                        }
                    }
                    break;
                }
            }

            descriptionComponent.hide();
        }
    }

    private int countAllSettings(Module module) {
        int count = 0;
        for (Setting setting : module.settings()) {
            count++;

            if (setting instanceof GroupSetting groupSetting) {
                count += countSettingsInGroup(groupSetting);
            }
        }
        return count;
    }

    private int countSettingsInGroup(GroupSetting group) {
        int count = 0;
        for (Setting setting : group.getSubSettings()) {
            count++;

            if (setting instanceof GroupSetting nestedGroup) {
                count += countSettingsInGroup(nestedGroup);
            }
        }
        return count;
    }
}
