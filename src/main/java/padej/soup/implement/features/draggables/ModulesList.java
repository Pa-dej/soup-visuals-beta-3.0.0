package padej.soup.implement.features.draggables;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.jetbrains.annotations.NotNull;
import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.LinearAnimation;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.core.Main;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

public class ModulesList extends AbstractDraggable {
    private final Map<Module, Animation> animations = new HashMap<>();
    private final Map<String, Animation> categoryAnimations = new HashMap<>(); // For HUD and World categories

    private final Map<Module, Float> targetYPositions = new HashMap<>();
    private final Map<Module, Float> currentYPositions = new HashMap<>();
    private final Map<String, Float> categoryTargetYPositions = new HashMap<>();
    private final Map<String, Float> categoryCurrentYPositions = new HashMap<>();

    private ArrayList<ModuleEntry> sortedModules = new ArrayList<>();

    private boolean positionInitialized = false;

    private float cachedMaxWidth = 0f;
    private boolean lastLowercaseState = false;

    private static class ModuleEntry {
        Module module;
        Animation animation;
        float targetY;
        float currentY;
        String categoryLabel; // For virtual category entries like "HUD", "World"

        ModuleEntry(Module module, Animation animation, float targetY, float currentY) {
            this.module = module;
            this.animation = animation;
            this.targetY = targetY;
            this.currentY = currentY;
            this.categoryLabel = null;
        }

        ModuleEntry(String categoryLabel, Animation animation, float targetY, float currentY) {
            this.module = null;
            this.animation = animation;
            this.targetY = targetY;
            this.currentY = currentY;
            this.categoryLabel = categoryLabel;
        }
    }

    public ModulesList() {
        super("ModulesList", 0, 3, 100, 100, true);
    }

    @Override
    public void tick() {
        for (Module module : Main.getInstance().getModuleProvider().getModules()) {
            Direction newDirection = module.isEnabled() ? Direction.FORWARDS : Direction.BACKWARDS;

            if (!animations.containsKey(module)) {
                Animation animation = new LinearAnimation()
                        .setMs(100)
                        .setValue(1);
                animation.setDirection(newDirection);
                animations.put(module, animation);
            } else {
                Animation animation = animations.get(module);
                if (animation.isDirection(newDirection)) {
                    animation.setDirection(newDirection);
                } else {
                    Animation newAnimation = new LinearAnimation()
                            .setMs(100)
                            .setValue(1);
                    newAnimation.setDirection(newDirection);
                    animations.put(module, newAnimation);
                }
            }
        }

        // Update category animations for HUD and World
        updateCategoryAnimation("HUD", hasAnyCategoryEnabled("HUD"));
        updateCategoryAnimation("World", hasAnyCategoryEnabled("WORLD"));

        updateSortedModules();
    }

    private void updateCategoryAnimation(String categoryName, boolean shouldShow) {
        Direction newDirection = shouldShow ? Direction.FORWARDS : Direction.BACKWARDS;

        if (!categoryAnimations.containsKey(categoryName)) {
            Animation animation = new LinearAnimation()
                    .setMs(100)
                    .setValue(1);
            animation.setDirection(newDirection);
            categoryAnimations.put(categoryName, animation);
        } else {
            Animation animation = categoryAnimations.get(categoryName);
            if (animation.isDirection(newDirection)) {
                animation.setDirection(newDirection);
            } else {
                Animation newAnimation = new LinearAnimation()
                        .setMs(100)
                        .setValue(1);
                newAnimation.setDirection(newDirection);
                categoryAnimations.put(categoryName, newAnimation);
            }
        }
    }

    private boolean hasAnyCategoryEnabled(String categoryName) {
        return Main.getInstance().getModuleProvider().getModules().stream()
                .anyMatch(module -> module.getCategory().name().equals(categoryName) && module.isEnabled());
    }

    private void updateSortedModules() {
        FontRenderer font = Fonts.getSize(15, Fonts.Type.INTER_BOLD);
        padej.soup.implement.features.modules.hud.ModulesList modulesListModule =
                padej.soup.implement.features.modules.hud.ModulesList.getInstance();

        // Collect regular modules
        ArrayList<ModuleEntry> moduleEntries = Main.getInstance().getModuleProvider().getModules().stream()
                .filter(module -> !module.getCategory().name().equals("HUD"))
                .filter(module -> !module.getCategory().name().equals("WORLD"))
                .filter(module -> {
                    String className = module.getClass().getSimpleName();
                    return !className.equals("Language") &&
                           !className.equals("Bright") &&
                           !className.equals("Fog") &&
                           !className.equals("Time") &&
                           !className.equals("Light");
                })
                .map(module -> {
                    Animation animation = animations.get(module);
                    if (animation != null && animation.getOutput() > 0.01) {
                        currentYPositions.putIfAbsent(module, 0f);
                        float currentY = currentYPositions.getOrDefault(module, 0f);
                        float targetY = targetYPositions.getOrDefault(module, 0f);
                        return new ModuleEntry(module, animation, targetY, currentY);
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(ArrayList::new));

        // Add category entries for HUD and World
        ArrayList<ModuleEntry> categoryEntries = new ArrayList<>();

        // Add HUD category if any HUD module is enabled
        Animation hudAnimation = categoryAnimations.get("HUD");
        if (hudAnimation != null && hudAnimation.getOutput() > 0.01) {
            categoryCurrentYPositions.putIfAbsent("HUD", 0f);
            float currentY = categoryCurrentYPositions.getOrDefault("HUD", 0f);
            float targetY = categoryTargetYPositions.getOrDefault("HUD", 0f);
            categoryEntries.add(new ModuleEntry("HUD", hudAnimation, targetY, currentY));
        }

        // Add World category if any World module is enabled
        Animation worldAnimation = categoryAnimations.get("World");
        if (worldAnimation != null && worldAnimation.getOutput() > 0.01) {
            categoryCurrentYPositions.putIfAbsent("World", 0f);
            float currentY = categoryCurrentYPositions.getOrDefault("World", 0f);
            float targetY = categoryTargetYPositions.getOrDefault("World", 0f);
            categoryEntries.add(new ModuleEntry("World", worldAnimation, targetY, currentY));
        }

        // Combine module entries and category entries
        moduleEntries.addAll(categoryEntries);

        // Sort combined list
        sortedModules = moduleEntries.stream()
                .sorted(modulesListModule.getSortMode().isSelected("Length")
                                ? Comparator.nullsLast(
                                Comparator.comparing(
                                        entry -> {
                                            if (entry == null) return 0f;
                                            if (entry.module != null) {
                                                String name = getModuleName(entry.module, modulesListModule);
                                                return font.getStringWidth(name);
                                            } else if (entry.categoryLabel != null) {
                                                return font.getStringWidth(entry.categoryLabel);
                                            }
                                            return 0f;
                                        },
                                        Comparator.<Float>reverseOrder()
                                )
                        )
                                : Comparator.nullsLast(
                                Comparator.comparing(
                                        entry -> {
                                            if (entry == null) return 0;
                                            if (entry.module != null) {
                                                return countAllSettings(entry.module);
                                            } else if (entry.categoryLabel != null) {
                                                // Categories have no settings, so they get 0
                                                return 0;
                                            }
                                            return 0;
                                        },
                                        Comparator.<Integer>reverseOrder()
                                )
                        )
                )
                .collect(Collectors.toCollection(ArrayList::new));

        float lineHeight = 12;
        float lineGap = 0;
        AtomicReference<Float> targetY = new AtomicReference<>(0f);

        sortedModules.forEach(entry -> {
            if (entry.module != null) {
                targetYPositions.put(entry.module, targetY.get());
            } else if (entry.categoryLabel != null) {
                categoryTargetYPositions.put(entry.categoryLabel, targetY.get());
            }
            entry.targetY = targetY.get();
            targetY.updateAndGet(y -> y + lineHeight + lineGap);
        });

        final float smoothness = 0.3f;
        sortedModules.forEach(entry -> {
            if (entry.module != null) {
                float current = currentYPositions.getOrDefault(entry.module, entry.targetY);
                float target = entry.targetY;
                float interpolated = current + (target - current) * smoothness;
                currentYPositions.put(entry.module, interpolated);
                entry.currentY = interpolated;
            } else if (entry.categoryLabel != null) {
                float current = categoryCurrentYPositions.getOrDefault(entry.categoryLabel, entry.targetY);
                float target = entry.targetY;
                float interpolated = current + (target - current) * smoothness;
                categoryCurrentYPositions.put(entry.categoryLabel, interpolated);
                entry.currentY = interpolated;
            }
        });
    }

    @Override
    public void drawDraggable(DrawContext e) {
        MatrixStack matrix = e.getMatrices();
        FontRenderer font = Fonts.getSize(15, Fonts.Type.INTER_BOLD);

        if (!positionInitialized) {
            if (getX() == 0 && getY() == 3) {
                setX(window.getScaledWidth() - 105);
            }
            positionInitialized = true;
        }

        padej.soup.implement.features.modules.hud.ModulesList modulesListModule =
                padej.soup.implement.features.modules.hud.ModulesList.getInstance();

        if (sortedModules.isEmpty()) {
            String placeholder = getPlaceholder();

            float padding = 5;
            float lineHeight = 16;
            float width = font.getStringWidth(placeholder) + padding * 2;

            if (modulesListModule.getShowBackground().isValue()) {
                blur.render(ShapeProperties.create(matrix, getX(), getY(), width, lineHeight)
                        .round(3).softness(1).thickness(2)
                        .outlineColor(ColorUtil.getOutline())
                        .color(ColorUtil.getRect(0.7F))
                        .build());
            }

            font.drawString(matrix, placeholder, getX() + padding, getY() + 5.5F, ColorUtil.getText());

            setWidth((int) width);
            setHeight((int) lineHeight);
            return;
        }

        float padding = 4;
        float lineHeight = 12;
        float lineGap = 0;
        float sideLineWidth = 2.5f;

        boolean isRightSide = getX() > window.getScaledWidth() / 2f;

        if (lastLowercaseState != modulesListModule.getLowercase().isValue()) {
            cachedMaxWidth = 0f;
            lastLowercaseState = modulesListModule.getLowercase().isValue();
        }

        if (cachedMaxWidth == 0f) {
            Main.getInstance().getModuleProvider().getModules().stream()
                    .filter(module -> !module.getCategory().name().equals("HUD"))
                    .filter(module -> !module.getCategory().name().equals("WORLD"))
                    .map(module -> getModuleName(module, modulesListModule))
                    .forEach(moduleName -> {
                        float textWidth = font.getStringWidth(moduleName);
                        cachedMaxWidth = Math.max(cachedMaxWidth, textWidth);
                    });

            // Also consider category labels for width
            cachedMaxWidth = Math.max(cachedMaxWidth, font.getStringWidth("HUD"));
            cachedMaxWidth = Math.max(cachedMaxWidth, font.getStringWidth("World"));
        }

        float totalWidth = cachedMaxWidth + padding * 2 + (modulesListModule.getSideLine().isValue() ? sideLineWidth : 0);

        long visibleCount = sortedModules.stream()
                .filter(entry -> entry.animation.getOutput() > 0.01f)
                .count();

        float totalHeight = visibleCount * (lineHeight + lineGap);

        int lineIndex = 0;
        for (ModuleEntry entry : sortedModules) {
            Animation animation = entry.animation;
            float animationProgress = animation.getOutput().floatValue();

            if (animationProgress < 0.01f) continue;

            // Get the display name (either module name or category label)
            String displayName;
            if (entry.module != null) {
                displayName = getModuleName(entry.module, modulesListModule);
            } else if (entry.categoryLabel != null) {
                displayName = entry.categoryLabel;
            } else {
                continue; // Skip invalid entries
            }

            float textWidth = font.getStringWidth(displayName);

            final float lineWidth = textWidth + padding * 2 + (modulesListModule.getSideLine().isValue() ? sideLineWidth : 0);

            final float backgroundWidth = textWidth + padding * 2;

            final float animatedY = getY() + entry.currentY;
            final float textX;
            final float lineX;
            final float backgroundX;

            if (isRightSide) {
                float gap = -0.4f;
                backgroundX = getX() + totalWidth - lineWidth + (modulesListModule.getSideLine().isValue() ? sideLineWidth + gap : 0);
                textX = backgroundX + padding;
                lineX = getX() + totalWidth - sideLineWidth;
            } else {
                float gap = -2.1f;
                backgroundX = getX() + (modulesListModule.getSideLine().isValue() ? sideLineWidth + gap : 0);
                textX = backgroundX + padding;
                lineX = getX();
            }

            final float finalBackgroundX = backgroundX;
            final float finalTextX = textX;
            final float finalLineX = lineX;

            final float slideOffset = (1 - animationProgress) * 20 * (isRightSide ? 1 : -1);

            final int currentLineIndex = lineIndex;

            MathUtil.setAlpha(animationProgress, () -> {
                matrix.push();
                matrix.translate(slideOffset, 0, 0);

                if (modulesListModule.getShowBackground().isValue()) {
                    blur.render(ShapeProperties.create(matrix, finalBackgroundX, animatedY, backgroundWidth, lineHeight)
                            .round(3).softness(1).thickness(2)
                            .outlineColor(ColorUtil.getOutline())
                            .color(ColorUtil.getRect(0.7F))
                            .build());
                }

                int lineColor;
                if (modulesListModule.getSideLine().isValue()) {
                    if (modulesListModule.getGradientSideLine().isValue()) {
                        lineColor = ColorUtil.fade(currentLineIndex, 20);
                    } else {
                        lineColor = ColorUtil.getClientColor();
                    }

                    rectangle.render(ShapeProperties.create(matrix, finalLineX, animatedY, sideLineWidth, lineHeight + 0.45f)
                            .color(lineColor)
                            .build());
                } else {
                    lineColor = ColorUtil.getClientColor();
                }

                float textY = animatedY + 4;

                if (modulesListModule.getGradientText().isValue()) {
                    int textColor = modulesListModule.getGradientSideLine().isValue()
                            ? lineColor
                            : ColorUtil.fade(currentLineIndex, 70);
                    font.drawString(matrix, displayName, finalTextX, textY, textColor);
                } else {
                    font.drawString(matrix, displayName, finalTextX, textY, ColorUtil.getText());
                }

                matrix.pop();
            });

            lineIndex++;
        }

        setWidth((int) totalWidth);
        setHeight((int) totalHeight);
    }

    private @NotNull String getPlaceholder() {
        var modules = Main.getInstance().getModuleProvider().getModules();

        long totalEnabledCount = modules.stream()
                .filter(Module::isEnabled)
                .count();

        long hudModulesCount = modules.stream()
                .filter(Module::isEnabled)
                .filter(module -> module.getCategory().name().equals("HUD"))
                .count();

        return totalEnabledCount == 0 ? "No active modules" :
                totalEnabledCount == hudModulesCount ? "Enable non-HUD modules" :
                        "Modules List";
    }

    private String getModuleName(Module module, padej.soup.implement.features.modules.hud.ModulesList modulesListModule) {
        String name = module.getLocalizedName();
        if (modulesListModule.getLowercase().isValue()) {
            name = name.toLowerCase();
        }
        return name;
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
