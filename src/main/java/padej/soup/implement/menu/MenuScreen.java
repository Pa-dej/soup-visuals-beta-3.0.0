package padej.soup.implement.menu;

import lombok.Getter;
import lombok.Setter;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.LinearAnimation;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.QuickImports;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.render.Render2DUtil;
import padej.soup.implement.menu.components.AbstractComponent;
import padej.soup.implement.menu.components.implement.other.BackgroundComponent;
import padej.soup.implement.menu.components.implement.other.CategoryContainerComponent;
import padej.soup.implement.menu.components.implement.other.HomeComponent;
import padej.soup.implement.menu.components.implement.other.ModuleDescriptionComponent;
import padej.soup.implement.menu.components.implement.other.SearchComponent;
import padej.soup.implement.menu.components.implement.other.UserComponent;
import padej.soup.implement.menu.components.implement.settings.TextComponent;
import padej.soup.implement.menu.components.implement.settings.multiselect.MultiSelectComponent;
import padej.soup.implement.menu.components.implement.settings.select.SelectComponent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static padej.soup.api.system.animation.Direction.BACKWARDS;
import static padej.soup.api.system.animation.Direction.FORWARDS;

@Setter
@Getter
public class MenuScreen extends Screen implements QuickImports {
    public static MenuScreen INSTANCE = new MenuScreen();
    private final List<AbstractComponent> components = new ArrayList<>();
    private final BackgroundComponent backgroundComponent = new BackgroundComponent();
    private final UserComponent userComponent = new UserComponent();
    private final SearchComponent searchComponent = new SearchComponent();
    private final CategoryContainerComponent categoryContainerComponent = new CategoryContainerComponent();
    private final HomeComponent homeComponent = new HomeComponent();
    private final ModuleDescriptionComponent moduleDescriptionComponent = new ModuleDescriptionComponent();
    public final Animation animation = new LinearAnimation().setMs(200).setValue(1);
    public ModuleCategory category = ModuleCategory.VISUALS;
    public int x, y, width, height;

    private boolean menuDragging = false;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;
    private int customX = -1;
    private int customY = -1;

    public MenuScreen() {
        super(Text.of("MenuScreen"));
        initialize();
    }

    public void initialize() {
        animation.setDirection(FORWARDS);
        categoryContainerComponent.initializeCategoryComponents();

        backgroundComponent.setSearchComponent(searchComponent);

        components.addAll(Arrays.asList(
                backgroundComponent,
                userComponent,
                searchComponent,
                categoryContainerComponent,
                homeComponent,
                moduleDescriptionComponent
        ));
    }

    @Override
    public void tick() {
        close();
        components.forEach(AbstractComponent::tick);
        super.tick();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        width = 322;
        height = 233;

        if (customX != -1 && customY != -1) {
            x = customX;
            y = customY;
        } else {
            x = window.getScaledWidth() / 2 - width / 2;
            y = window.getScaledHeight() / 2 - height / 2;
        }

        backgroundComponent.position(x, y).size(width, height);
        userComponent.position(x + 257, y + 36);

        searchComponent.position(x + 35, y + 5);
        categoryContainerComponent.position(x, y);
        homeComponent.position(x + 8, y + 5);

        MathUtil.scale(context.getMatrices(), x + (float) width / 2, y + (float) height / 2, getScaleAnimation(), () -> {
            components.forEach(component -> component.render(context, mouseX, mouseY, delta));
            windowManager.render(context, mouseX, mouseY, delta);
        });

        if (menuDragging) {
            int windowWidth = window.getScaledWidth();
            int windowHeight = window.getScaledHeight();
            int radius = 3;

            float mouseDragX = (float) (mouseX + dragOffsetX);
            float mouseDragY = (float) (mouseY + dragOffsetY);

            if (Math.abs(mouseDragX - (windowWidth - width) / 2.0f) <= radius) {
                drawRect((float) windowWidth / 2 - 0.5F, 0, 1, windowHeight);
            }

            if (Math.abs(mouseDragY - (windowHeight - height) / 2.0f) <= radius) {
                drawRect(0, (float) windowHeight / 2 - 0.5F, windowWidth, 1);
            }
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private void drawRect(float x, float y, float width, float height) {
        Render2DUtil.drawQuad(x, y, width, height, ColorUtil.getText(0.5F));
    }

    public void openGui() {
        animation.setDirection(Direction.FORWARDS);
        mc.setScreen(this);
        SoundManager.playSound(SoundManager.OPEN_GUI);
    }

    public float getScaleAnimation() {
        return animation.getOutput().floatValue();
    }


    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int headerHeight = 25;
        if (button == 0 && MathUtil.isHovered(mouseX, mouseY, x, y, width, headerHeight)) {
            boolean clickedOnComponent = false;
            for (AbstractComponent component : components) {
                if (component == searchComponent || component == homeComponent || component == userComponent) {
                    if (component.mouseClicked(mouseX, mouseY, button)) {
                        clickedOnComponent = true;
                        break;
                    }
                }
            }

            if (!clickedOnComponent) {
                menuDragging = true;
                dragOffsetX = (int) (x - mouseX);
                dragOffsetY = (int) (y - mouseY);
                return true;
            }
        }

        if (!windowManager.mouseClicked(mouseX, mouseY, button)) {
            for (AbstractComponent component : components) {
                if (component.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
            }

            SelectComponent.handleGlobalClick(mouseX, mouseY);
            MultiSelectComponent.handleGlobalClick(mouseX, mouseY);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }


    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (menuDragging && button == 0) {
            menuDragging = false;
            return true;
        }

        components.forEach(component -> component.mouseReleased(mouseX, mouseY, button));
        windowManager.mouseReleased(mouseX, mouseY, button);
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (menuDragging) {
            float mouseDragX = (float) (mouseX + dragOffsetX);
            float mouseDragY = (float) (mouseY + dragOffsetY);

            int windowWidth = window.getScaledWidth();
            int windowHeight = window.getScaledHeight();
            customX = (int) Math.max(0, Math.min(mouseDragX, windowWidth - width));
            customY = (int) Math.max(0, Math.min(mouseDragY, windowHeight - height));

            int radius = 3;
            if (Math.abs(mouseDragX - (windowWidth - width) / 2.0f) <= radius) {
                customX = (windowWidth - width) / 2;
            }

            if (Math.abs(mouseDragY - (windowHeight - height) / 2.0f) <= radius) {
                customY = (windowHeight - height) / 2;
            }

            return true;
        }

        if (!windowManager.mouseDragged(mouseX, mouseY, button, deltaX, deltaY)) {
            components.forEach(component -> component.mouseDragged(mouseX, mouseY, button, deltaX, deltaY));
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (!windowManager.mouseScrolled(mouseX, mouseY, vertical)) {
            components.forEach(component -> component.mouseScrolled(mouseX, mouseY, vertical));
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256 && shouldCloseOnEsc()) {
            if (animation.isDirection(FORWARDS)) {
                SoundManager.playSound(SoundManager.CLOSE_GUI);
                animation.setDirection(BACKWARDS);
            }
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_F && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0 && !SearchComponent.typing) {
            SearchComponent.typing = true;
            searchComponent.setText("");
            searchComponent.setCursorPosition(0);
            searchComponent.setPreviousCategory(category != ModuleCategory.SEARCH ? category : ModuleCategory.VISUALS);
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_V && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
            if (!windowManager.keyPressed(keyCode, scanCode, modifiers)) {
                components.forEach(component -> component.keyPressed(keyCode, scanCode, modifiers));
            }
            return true;
        }

        if (!windowManager.keyPressed(keyCode, scanCode, modifiers)) {
            components.forEach(component -> component.keyPressed(keyCode, scanCode, modifiers));
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }


    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (!windowManager.keyReleased(keyCode, scanCode, modifiers)) {
            components.forEach(component -> component.keyReleased(keyCode, scanCode, modifiers));
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (!windowManager.charTyped(chr, modifiers)) {
            components.forEach(component -> component.charTyped(chr, modifiers));
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (animation.isFinished(BACKWARDS)) {
            TextComponent.typing = false;
            SelectComponent.closeAllDropdowns();
            MultiSelectComponent.closeAllDropdowns();
            super.close();
        }
    }
}
