package padej.soup.implement.menu.components.implement.other;

import lombok.Setter;
import lombok.experimental.Accessors;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.implement.menu.MenuScreen;
import padej.soup.implement.menu.components.AbstractComponent;
import padej.soup.implement.menu.components.implement.category.CategoryComponent;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@Setter
@Accessors(chain = true)
public class CategoryContainerComponent extends AbstractComponent {
    private static final List<ModuleCategory> EXCLUDED_CATEGORIES = List.of(ModuleCategory.PERSONAL_INFO, ModuleCategory.SEARCH, ModuleCategory.HOME);

    private final List<CategoryComponent> categoryComponents = new ArrayList<>();

    private float selectionX = 0;
    private float selectionY = 0;
    private ModuleCategory previousCategory = null;
    private final Animation selectionColorAnimation = new DecelerateAnimation().setMs(300).setValue(1);


    public void initializeCategoryComponents() {
        categoryComponents.clear();
        Arrays.stream(ModuleCategory.values())
                .filter(category -> !EXCLUDED_CATEGORIES.contains(category))
                .map(CategoryComponent::new)
                .forEach(categoryComponents::add);
        categoryComponents.add(new CategoryComponent(ModuleCategory.HOME));
        categoryComponents.add(new CategoryComponent(ModuleCategory.PERSONAL_INFO));
        categoryComponents.add(new CategoryComponent(ModuleCategory.SEARCH));
    }


    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        ModuleCategory currentCategory = MenuScreen.INSTANCE.getCategory();

        AtomicReference<Float> offset = new AtomicReference<>(0f);
        AtomicReference<Float> targetX = new AtomicReference<>(0f);
        AtomicReference<Float> targetY = new AtomicReference<>(0f);
        AtomicBoolean foundTarget = new AtomicBoolean(false);

        categoryComponents.stream()
                .filter(component -> !EXCLUDED_CATEGORIES.contains(component.getCategory()))
                .forEach(component -> {
                    component.x = x + 11;
                    component.y = y + 49 + offset.get();
                    component.width = 11;
                    component.height = 11;

                    if (component.getCategory() == currentCategory) {
                        targetX.set(component.x);
                        targetY.set(component.y);
                        foundTarget.set(true);
                    }

                    offset.updateAndGet(v -> v + component.height + 14);
                });

        if (previousCategory != currentCategory && !EXCLUDED_CATEGORIES.contains(currentCategory)) {
            if (previousCategory == null || EXCLUDED_CATEGORIES.contains(previousCategory)) {
                selectionX = targetX.get();
                selectionY = targetY.get();
                selectionColorAnimation.setDirection(Direction.FORWARDS);
            } else {
                selectionColorAnimation.setDirection(Direction.BACKWARDS);
                selectionColorAnimation.reset();
                selectionColorAnimation.setDirection(Direction.FORWARDS);
            }
            previousCategory = currentCategory;
        } else if (previousCategory != currentCategory) {
            previousCategory = currentCategory;
        }

        if (foundTarget.get() && !EXCLUDED_CATEGORIES.contains(currentCategory)) {
            if (MenuScreen.INSTANCE.isMenuDragging()) {
                selectionX = targetX.get();
                selectionY = targetY.get();
            } else {
                selectionX = MathUtil.interpolateSmooth(4, selectionX, targetX.get());
                selectionY = MathUtil.interpolateSmooth(4, selectionY, targetY.get());
            }

            float squareSize = 17;
            float iconSize = 11;
            float squareX = selectionX + (iconSize - squareSize) / 2.0f;
            float squareY = selectionY + (iconSize - squareSize) / 2.0f;

            float colorProgress = selectionColorAnimation.getOutput().floatValue();
            int defaultOutlineColor = ColorUtil.getOutline();
            int clientOutlineColor = ColorUtil.getClientColor();
            int outlineColor = ColorUtil.overCol(defaultOutlineColor, clientOutlineColor, colorProgress);

            rectangle.render(ShapeProperties.create(context.getMatrices(), squareX, squareY, squareSize, squareSize)
                    .round(3).thickness(2).softness(1)
                    .outlineColor(outlineColor)
                    .color(ColorUtil.getGuiRectColor(0.5F))
                    .build());
        }

        categoryComponents.forEach(component -> component.render(context, mouseX, mouseY, delta));
    }

    @Override
    public void tick() {
        categoryComponents.forEach(AbstractComponent::tick);
        super.tick();
    }


    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return categoryComponents.stream()
                .anyMatch(categoryComponent -> categoryComponent.mouseClicked(mouseX, mouseY, button))
                || super.mouseClicked(mouseX, mouseY, button);
    }


    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        categoryComponents.forEach(categoryComponent -> categoryComponent.mouseReleased(mouseX, mouseY, button));
        return super.mouseReleased(mouseX, mouseY, button);
    }


    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        categoryComponents.forEach(categoryComponent -> categoryComponent.mouseDragged(mouseX, mouseY, button, deltaX, deltaY));
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }


    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        categoryComponents.forEach(categoryComponent -> categoryComponent.mouseScrolled(mouseX, mouseY, amount));
        return super.mouseScrolled(mouseX, mouseY, amount);
    }


    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        categoryComponents.forEach(categoryComponent -> categoryComponent.keyPressed(keyCode, scanCode, modifiers));
        return super.keyPressed(keyCode, scanCode, modifiers);
    }


    @Override
    public boolean charTyped(char chr, int modifiers) {
        categoryComponents.forEach(categoryComponent -> categoryComponent.charTyped(chr, modifiers));
        return super.charTyped(chr, modifiers);
    }
}
