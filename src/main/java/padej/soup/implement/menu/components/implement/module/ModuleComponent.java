package padej.soup.implement.menu.components.implement.module;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.feature.module.setting.SettingComponentAdder;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.localization.LocalizationManager;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.api.system.shape.implement.Image;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.logger.LoggerUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.StringUtil;
import padej.soup.base.util.render.ScissorManager;
import padej.soup.core.Main;
import padej.soup.implement.menu.MenuScreen;
import padej.soup.implement.menu.components.AbstractComponent;
import padej.soup.implement.menu.components.implement.other.CheckComponent;
import padej.soup.implement.menu.components.implement.settings.AbstractSettingComponent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static padej.soup.api.system.font.Fonts.Type.INTER_BOLD;

@Getter
public class ModuleComponent extends AbstractComponent {
    private static final Gson GSON_COMPACT = new Gson();

    private final List<AbstractSettingComponent> components = new ArrayList<>();

    private final CheckComponent checkComponent = new CheckComponent();

    private final Module module;
    private boolean binding;
    private boolean collapsed = false;
    private boolean isHovered = false;

    private long lastCopyTime = 0;
    private long lastPasteTime = 0;
    private static final long COPY_PASTE_COOLDOWN_MS = 150;

    private final Animation hoverAnimation = new DecelerateAnimation().setMs(200).setValue(1);
    private final Animation arrowRotationAnimation = new DecelerateAnimation().setMs(300).setValue(1);
    private final Animation collapseAnimation = new DecelerateAnimation().setMs(250).setValue(1);
    private final Animation outlineColorAnimation = new DecelerateAnimation().setMs(300).setValue(1);

    private float visualX, visualY;
    private float prevX, prevY;
    private float cachedExpandedHeight = 0;

    private final Image arrowImage = new Image().setTexture("textures/modules/arrow.png");

    private void initialize() {
        new SettingComponentAdder().addSettingComponent(
                module.settings(),
                components
        );
    }

    public ModuleComponent(Module module) {
        this.module = module;
        initialize();
        this.collapsed = canCollapse() && !module.isExpanded();
        collapseAnimation.setDirection(collapsed ? Direction.BACKWARDS : Direction.FORWARDS);
        if (collapsed) {
            collapseAnimation.reset();
        }
        this.visualX = this.prevX = 0;
        this.visualY = this.prevY = 0;
    }


    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        Matrix4f untransformedMatrix = new Matrix4f(context.getMatrices().peek().getPositionMatrix());

        if (prevX == 0 && prevY == 0) {
            visualX = prevX = x;
            visualY = prevY = y;
        } else if (prevX != x || prevY != y) {
            prevX = x;
            prevY = y;
        }

        if (MenuScreen.INSTANCE.isMenuDragging()) {
            visualX = x;
            visualY = y;
        } else {
            visualX = MathUtil.interpolateSmooth(2, visualX, x);
            visualY = MathUtil.interpolateSmooth(2, visualY, y);
        }

        float offsetX = visualX - x;
        float offsetY = visualY - y;

        this.isHovered = isHover(mouseX, mouseY);
        hoverAnimation.setDirection(isHovered ? Direction.FORWARDS : Direction.BACKWARDS);
        outlineColorAnimation.setDirection(module.isState() ? Direction.FORWARDS : Direction.BACKWARDS);

        float scale = 1.0F + (hoverAnimation.getOutput().floatValue() - 1.0F) * 0.05F;

        context.getMatrices().push();

        context.getMatrices().translate(offsetX, offsetY, 0);

        context.getMatrices().translate(x + width / 2.0F, y + height / 2.0F, 0);
        context.getMatrices().scale(scale, scale, 1.0F);
        context.getMatrices().translate(-(x + width / 2.0F), -(y + height / 2.0F), 0);

        rectangle.render(ShapeProperties.create(context.getMatrices(), x, y, width, 18)
                .round(5, 0, 5, 0).color(ColorUtil.getGuiRectColor2(1)).build());

        int defaultOutlineColor = ColorUtil.getOutline(0.56f);
        int activeOutlineColor = ColorUtil.getClientColor();
        int outlineColor = ColorUtil.overCol(defaultOutlineColor, activeOutlineColor, outlineColorAnimation.getOutput().floatValue());

        rectangle.render(ShapeProperties.create(context.getMatrices(), x, y, width, height = getComponentHeight())
                .round(5).softness(1).thickness(2.2F).outlineColor(outlineColor).color(ColorUtil.getRectDarker(0)).build());

        if (canCollapse()) {
            arrowRotationAnimation.setDirection(collapsed ? Direction.FORWARDS : Direction.BACKWARDS);
            renderArrow(context, x + 4, y + 4);
        }

        float nameOffset = canCollapse() ? 18 : 9;
        Fonts.getSize(14, INTER_BOLD).drawString(context.getMatrices(), module.getLocalizedName(), x + nameOffset, y + 8, ColorUtil.getText());

        if (module.isShowEnable()) {
            String enableText = LocalizationManager.getInstance().get("module.setting.enable");
            Fonts.getSize(14, INTER_BOLD).drawString(context.getMatrices(), enableText, x + 9, y + 29, ColorUtil.getText());

            ((CheckComponent) checkComponent
                    .position(x + width - 16, y + 27))
                    .setRunnable(module::switchState)
                    .setState(module.isState())
                    .render(context, mouseX, mouseY, delta);
        }

        if (module.isShowEnable() && module.isCanBind()) {
            drawBind(context, x, y);
        }

        if (!components.isEmpty()) {
            float animationProgress = collapseAnimation.getOutput().floatValue();

            if (animationProgress > 0.01f) {
                for (AbstractSettingComponent component : components) {
                    component.updateVisibilityAnimation();
                }
                cachedExpandedHeight = calculateExpandedSettingsHeight();
                float hiddenHeight = cachedExpandedHeight * (1 - animationProgress);

                ScissorManager scissorManager = Main.getInstance().getScissorManager();
                MenuScreen menuScreen = MenuScreen.INSTANCE;

                float desiredScissorY = module.isShowEnable() ? y + 32 : y + 14;
                float visualDesiredScissorY = desiredScissorY + offsetY;

                float menuTopBoundary = menuScreen.y + 37;
                float visualScissorY = Math.max(visualDesiredScissorY, menuTopBoundary);
                float scissorHeight = menuScreen.y + menuScreen.height - visualScissorY;

                scissorManager.push(untransformedMatrix,
                        x + offsetX, visualScissorY, width, scissorHeight);

                context.getMatrices().push();
                context.getMatrices().translate(0, -hiddenHeight, 0);

                float offset = y + (module.isShowEnable() ? 42 : 24);
                for (int i = components.size() - 1; i >= 0; i--) {
                    AbstractSettingComponent component = components.get(i);

                    if (component.shouldSkipRender()) {
                        continue;
                    }

                    double visibilityProgress = component.getVisibilityProgress();
                    float animatedHeight = (float) (component.height * visibilityProgress);

                    component.x = x;
                    component.y = offset + (getExpandedHeightFloat() - (module.isShowEnable() ? 46 : 28) - animatedHeight);
                    component.width = width;

                    component.render(context, mouseX, mouseY, delta);

                    offset -= animatedHeight;
                }

                context.getMatrices().pop();
                scissorManager.pop();
            }
        }

        context.getMatrices().pop();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (canCollapse() && button == 0 && MathUtil.isHovered(mouseX, mouseY, x + 4, y + 4, 10, 10)) {
            collapsed = !collapsed;
            module.setExpanded(!collapsed);
            collapseAnimation.setDirection(collapsed ? Direction.BACKWARDS : Direction.FORWARDS);
            SoundManager.playSound(collapsed ? SoundManager.TURN_OFF : SoundManager.TURN_ON, 1.0f, 1.3f);
            return true;
        }

        if (collapseAnimation.getOutput().floatValue() > 0.5f) {
            boolean isAnyComponentHovered = components.stream().anyMatch(abstractComponent -> abstractComponent.isHover(mouseX, mouseY));

            if (isAnyComponentHovered) {
                for (AbstractSettingComponent abstractComponent : components) {
                    if (abstractComponent.isHover(mouseX, mouseY)) {
                        if (abstractComponent.mouseClicked(mouseX, mouseY, button)) {
                            return true;
                        }
                    }
                }
                return super.mouseClicked(mouseX, mouseY, button);
            }
        }

        if (module.isShowEnable() && module.isCanBind()) {
            String bindName = StringUtil.getBindName(module.getKey());
            float stringWidth = Fonts.getSize(12, INTER_BOLD).getStringWidth(bindName);
            if (MathUtil.isHovered(mouseX, mouseY, x + width - 15 - stringWidth, y + 8, stringWidth + 6, 9) && button == 0) {
                if (!binding) {
                    SoundManager.playSound(SoundManager.CLICK, 1.0f, 1.8f);
                } else {
                    SoundManager.playSound(SoundManager.CLICK, 1.0f, 0.8f);
                }
                binding = !binding;
                return true;
            } else if (binding) {
                if (button == -1) {
                    SoundManager.playSound(SoundManager.TURN_OFF, 1.0f, 1.3f);
                } else {
                    SoundManager.playSound(SoundManager.TURN_ON, 1.0f, 1.3f);
                }
                module.setKey(button);
                binding = false;
                return true;
            }
        }

        if (checkComponent.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }


    @Override
    public boolean isHover(double mouseX, double mouseY) {
        MenuScreen menuScreen = MenuScreen.INSTANCE;
        float menuTop = menuScreen.y;
        float menuBottom = menuScreen.y + menuScreen.height;
        float menuLeft = menuScreen.x;
        float menuRight = menuScreen.x + menuScreen.width;

        if (mouseX < menuLeft || mouseX > menuRight || mouseY < menuTop || mouseY > menuBottom) {
            return false;
        }

        if (collapseAnimation.getOutput().floatValue() > 0.01f) {
            for (AbstractComponent abstractComponent : components) {
                if (abstractComponent.isHover(mouseX, mouseY)) {
                    if (abstractComponent.y >= menuTop && abstractComponent.y <= menuBottom) {
                        return true;
                    }
                }
            }
        }

        boolean isModuleHovered = MathUtil.isHovered(mouseX, mouseY, x, y, width, height);
        if (isModuleHovered) {
            float visibleTop = Math.max(y, menuTop);
            float visibleBottom = Math.min(y + height, menuBottom);

            return mouseY >= visibleTop && mouseY <= visibleBottom;
        }

        return false;
    }


    @Override
    public void tick() {
        components.forEach(AbstractComponent::tick);
        super.tick();
    }


    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (collapseAnimation.getOutput().floatValue() > 0.5f) {
            components.forEach(abstractComponent -> abstractComponent.mouseDragged(mouseX, mouseY, button, deltaX, deltaY));
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }


    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (collapseAnimation.getOutput().floatValue() > 0.5f) {
            components.forEach(abstractComponent -> abstractComponent.mouseReleased(mouseX, mouseY, button));
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }


    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (collapseAnimation.getOutput().floatValue() > 0.5f) {
            components.forEach(abstractComponent -> abstractComponent.mouseScrolled(mouseX, mouseY, amount));
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        int key = keyCode == GLFW.GLFW_KEY_DELETE ? -1 : keyCode;
        if (binding && module.isCanBind()) {
            if (key == -1) {
                SoundManager.playSound(SoundManager.TURN_OFF, 1.0f, 1.3f);
            } else {
                SoundManager.playSound(SoundManager.TURN_ON, 1.0f, 1.3f);
            }
            module.setKey(key);
            binding = false;
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_C && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
            if (isHovered) {
                copyModuleConfig();
                return true;
            }
        }

        if (keyCode == GLFW.GLFW_KEY_V && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
            pasteModuleConfig();
        }

        if (collapseAnimation.getOutput().floatValue() > 0.5f) {
            components.forEach(abstractComponent -> abstractComponent.keyPressed(keyCode, scanCode, modifiers));
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }


    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (collapseAnimation.getOutput().floatValue() > 0.5f) {
            components.forEach(abstractComponent -> abstractComponent.keyReleased(keyCode, scanCode, modifiers));
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (collapseAnimation.getOutput().floatValue() > 0.5f) {
            components.forEach(abstractComponent -> abstractComponent.charTyped(chr, modifiers));
        }
        return super.charTyped(chr, modifiers);
    }


    private boolean canCollapse() {
        return module.isShowEnable() && !components.isEmpty();
    }

    private float calculateExpandedSettingsHeight() {
        float offsetY = 0;
        for (AbstractSettingComponent component : components) {
            if (component.shouldSkipRender()) {
                continue;
            }

            double visibilityProgress = component.getVisibilityProgress();
            offsetY += (float) (component.height * visibilityProgress);
        }
        return offsetY;
    }

    private float getExpandedSettingsHeight() {
        return cachedExpandedHeight;
    }

    private float getExpandedHeightFloat() {
        return getExpandedSettingsHeight() + (module.isShowEnable() ? 46 : 28);
    }

    public int getComponentHeight() {
        int baseHeight = module.isShowEnable() ? 46 : 28;

        if (components.isEmpty()) {
            return baseHeight;
        }

        float animationProgress = collapseAnimation.getOutput().floatValue();
        float expandedSettingsHeight = getExpandedSettingsHeight();
        float currentSettingsHeight = expandedSettingsHeight * animationProgress;

        return Math.round(baseHeight + currentSettingsHeight);
    }


    private void drawBind(DrawContext context, float renderX, float renderY) {
        String bindName = StringUtil.getBindName(module.getKey());
        String name = binding ? "(" + bindName + ") ..." : bindName;
        float stringWidth = Fonts.getSize(12, INTER_BOLD).getStringWidth(name);

        rectangle.render(ShapeProperties.create(context.getMatrices(), renderX + width - stringWidth - 15, renderY + 4.5F, stringWidth + 6, 9)
                .round(2).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getGuiRectColor(1)).build());

        int bindingColor = ColorHelper.getArgb(255, 135, 136, 148);
        Fonts.getSize(12, INTER_BOLD).drawString(context.getMatrices(), name, renderX + width - 12 - stringWidth, renderY + 8, bindingColor);
    }

    private void renderArrow(DrawContext context, float x, float y) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        RenderSystem.setShaderTexture(0, Identifier.of("textures/modules/arrow.png"));

        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);

        float rotationAngle = -90.0F + arrowRotationAnimation.getOutput().floatValue() * 180.0F;

        float centerX = x + (float) 10 / 2.0F;
        float centerY = y + (float) 10 / 2.0F;

        context.getMatrices().push();
        context.getMatrices().translate(centerX, centerY, 0.0F);
        context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotationAngle));
        context.getMatrices().translate(-centerX, -centerY, 0.0F);

        drawEngine.quad(context.getMatrices().peek().getPositionMatrix(), x, y, (float) 10, (float) 10, ColorUtil.getDescription());

        context.getMatrices().pop();

        RenderSystem.disableBlend();
    }

    private void copyModuleConfig() {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastCopyTime < COPY_PASTE_COOLDOWN_MS) {
            return;
        }
        lastCopyTime = currentTime;

        try {
            JsonObject rootObject = new JsonObject();
            JsonObject moduleData = new JsonObject();

            rootObject.addProperty("moduleId", module.getIdentifier());
            rootObject.addProperty("moduleName", module.getName());

            moduleData.addProperty("enabled", module.isState());
            moduleData.addProperty("bind", module.getKey());

            for (Setting setting : module.settings()) {
                saveSetting(setting, moduleData);
            }

            rootObject.add("config", moduleData);

            String jsonString = GSON_COMPACT.toJson(rootObject);

            long windowHandle = mc.getWindow().getHandle();
            GLFW.glfwSetClipboardString(windowHandle, jsonString);

            LoggerUtil.info("Copied config for module: " + module.getIdentifier());
            SoundManager.playSound(SoundManager.CLICK, 1.0f, 1.5f);
        } catch (Exception e) {
            LoggerUtil.error("Failed to copy module config", e);
        }
    }

    private void pasteModuleConfig() {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastPasteTime < COPY_PASTE_COOLDOWN_MS) {
            return;
        }
        lastPasteTime = currentTime;

        try {
            long windowHandle = mc.getWindow().getHandle();
            String jsonString = GLFW.glfwGetClipboardString(windowHandle);

            if (jsonString == null || jsonString.trim().isEmpty()) {
                LoggerUtil.warn("Clipboard is empty");
                return;
            }

            jsonString = jsonString.trim();

            JsonObject rootObject = GSON_COMPACT.fromJson(jsonString, JsonObject.class);

            if (!rootObject.has("moduleId") || !rootObject.has("config")) {
                LoggerUtil.warn("Clipboard does not contain valid module config");
                return;
            }

            String clipboardModuleId = rootObject.get("moduleId").getAsString();
            if (!clipboardModuleId.equals(module.getIdentifier())) {
                return;
            }

            JsonObject moduleData = rootObject.getAsJsonObject("config");

            if (moduleData.has("enabled")) {
                module.setStateSilent(moduleData.get("enabled").getAsBoolean());
            }

            if (moduleData.has("bind")) {
                module.setKey(moduleData.get("bind").getAsInt());
            }

            for (Setting setting : module.settings()) {
                try {
                    loadSetting(setting, moduleData);
                } catch (Exception e) {
                    LoggerUtil.error("Failed to load setting: " + setting.getNameKey(), e);
                }
            }

            if (module.isEnabled()) {
                module.setStateSilent(true);
            }

            LoggerUtil.info("Pasted config for module: " + module.getIdentifier());
            SoundManager.playSound(SoundManager.CLICK, 1.0f, 2.0f);
        } catch (Exception e) {
            LoggerUtil.error("Failed to paste module config", e);
        }
    }

    private void saveSetting(Setting setting, JsonObject moduleData) {
        if (!setting.isSaveToConfig()) {
            return;
        }

        String key = setting.getNameKey();

        switch (setting) {
            case BooleanSetting booleanSetting -> moduleData.addProperty(key, booleanSetting.isValue());
            case ValueSetting valueSetting -> moduleData.addProperty(key, valueSetting.getValue());
            case TextSetting textSetting -> {
                String value = textSetting.getText();
                value = value.replace(" ", "%%").replace("/", "++");
                moduleData.addProperty(key, value);
            }
            case BindSetting bindSetting -> moduleData.addProperty(key, bindSetting.getKey());
            case ColorSetting colorSetting -> moduleData.addProperty(key, colorSetting.getColor());
            case SelectSetting selectSetting -> moduleData.addProperty(key, selectSetting.getSelected());
            case MultiSelectSetting multiSelectSetting -> {
                List<String> selected = multiSelectSetting.getSelected();
                moduleData.addProperty(key, String.join(",", selected));
            }
            case MultiColorSetting multiColor -> {
                JsonObject colorObject = new JsonObject();

                colorObject.addProperty("selectedColorIndex", multiColor.getSelectedColorIndex());

                com.google.gson.JsonArray colorsArray = new com.google.gson.JsonArray();
                for (ColorSetting color : multiColor.getAllColors()) {
                    colorsArray.add(color.getColor());
                }
                colorObject.add("colors", colorsArray);

                moduleData.add(key, colorObject);
            }
            case GroupSetting group -> {
                JsonObject groupObject = new JsonObject();

                groupObject.addProperty("state", group.isValue());

                for (Setting subSetting : group.getSubSettings()) {
                    saveSetting(subSetting, groupObject);
                }

                moduleData.add(key, groupObject);
            }
            default -> {
            }
        }
    }

    private void loadSetting(Setting setting, JsonObject moduleData) {
        if (!setting.isSaveToConfig()) {
            return;
        }

        String key = setting.getNameKey();
        if (!moduleData.has(key)) {
            return;
        }

        com.google.gson.JsonElement element = moduleData.get(key);

        switch (setting) {
            case BooleanSetting booleanSetting -> booleanSetting.setValue(element.getAsBoolean());
            case ValueSetting valueSetting -> valueSetting.setValue(element.getAsFloat());
            case TextSetting textSetting -> {
                String value = element.getAsString();
                value = value.replace("%%", " ").replace("++", "/");
                textSetting.setText(value);
            }
            case BindSetting bindSetting -> bindSetting.setKey(element.getAsInt());
            case ColorSetting colorSetting -> colorSetting.setColor(element.getAsInt());
            case SelectSetting selectSetting -> selectSetting.setSelected(element.getAsString());
            case MultiSelectSetting multiSelectSetting -> {
                String value = element.getAsString();
                List<String> selected = new ArrayList<>(Arrays.asList(value.split(",")));
                selected.removeIf(s -> !((MultiSelectSetting) setting).getList().contains(s));
                multiSelectSetting.setSelected(selected);
            }
            case MultiColorSetting multiColor -> {

                if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
                    int oldColor = element.getAsInt();
                    if (multiColor.getColor1() != null) {
                        multiColor.getColor1().setColor(oldColor);
                    }
                    return;
                }

                JsonObject colorObject = element.getAsJsonObject();

                if (colorObject.has("selectedColorIndex")) {
                    multiColor.setSelectedColorIndex(colorObject.get("selectedColorIndex").getAsInt());
                }

                if (colorObject.has("colors")) {
                    com.google.gson.JsonArray colorsArray = colorObject.getAsJsonArray("colors");
                    List<ColorSetting> colorSettings = multiColor.getAllColors();

                    for (int i = 0; i < Math.min(colorsArray.size(), colorSettings.size()); i++) {
                        colorSettings.get(i).setColor(colorsArray.get(i).getAsInt());
                    }
                }
            }
            case GroupSetting group -> {
                JsonObject groupObject = element.getAsJsonObject();

                if (groupObject.has("state")) {
                    group.setValue(groupObject.get("state").getAsBoolean());
                }

                for (Setting subSetting : group.getSubSettings()) {
                    loadSetting(subSetting, groupObject);
                }
            }
            default -> {
            }
        }
    }


    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ModuleComponent that = (ModuleComponent) o;
        return module.equals(that.module);
    }


    @Override
    public int hashCode() {
        return Objects.hash(module);
    }
}