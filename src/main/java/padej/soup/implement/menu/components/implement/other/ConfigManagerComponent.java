package padej.soup.implement.menu.components.implement.other;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import padej.soup.api.repository.config.Config;
import padej.soup.api.repository.config.ConfigUtils;
import padej.soup.api.file.impl.ConfigFile;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.localization.LocalizationManager;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.render.ScissorManager;
import padej.soup.base.util.logger.LoggerUtil;
import padej.soup.core.Main;
import padej.soup.implement.menu.components.AbstractComponent;
import net.minecraft.util.math.MathHelper;

import java.io.File;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static padej.soup.api.system.font.Fonts.Type.INTER_BOLD;

public class ConfigManagerComponent extends AbstractComponent {
    public static boolean typing = false;
    private String inputText = "";
    private int cursorPosition = 0;
    private long lastClickTime = 0;
    private float xOffset = 0;
    private String renamingConfig = null;
    private String editingConfigName = null;
    private String editingText = "";
    private int editingCursorPosition = 0;
    private float editingXOffset = 0;
    private final Animation hoverAnimation = new DecelerateAnimation().setMs(200).setValue(1);
    private final Animation typingAnimation = new DecelerateAnimation().setMs(200).setValue(0.3f);
    private final Map<String, Animation> cardAppearAnimations = new HashMap<>();
    private final Map<String, Animation> editIconHoverAnimations = new HashMap<>();
    private final Map<String, Animation> deleteIconHoverAnimations = new HashMap<>();
    private final Map<String, Boolean> cardDisappearing = new HashMap<>();
    private double listScrollOffset = 0;
    private double smoothListScrollOffset = 0;
    private long lastConfigRefresh = 0;
    private static final long CONFIG_REFRESH_INTERVAL = 3000;
    private String[] lastScannedFiles = new String[0];

    private static final int HEADER_HEIGHT = 18;
    private static final int INPUT_HEIGHT = 15;
    private static final int CONFIG_ENTRY_HEIGHT = 14;
    private static final int CONFIG_ENTRY_SPACING = 2;
    private static final int PADDING = 9;
    private static final int MIN_CARD_HEIGHT = 130;

    private final ConfigFile configFile = new ConfigFile();

    public ConfigManagerComponent() {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MatrixStack matrix = context.getMatrices();

        long currentTime = System.currentTimeMillis();
        if (currentTime - lastConfigRefresh > CONFIG_REFRESH_INTERVAL) {
            refreshConfigsOptimized();
            lastConfigRefresh = currentTime;
        }

        height = getComponentHeight();

        boolean isHovered = isHover(mouseX, mouseY);
        hoverAnimation.setDirection(isHovered ? Direction.FORWARDS : Direction.BACKWARDS);
        float scale = 1.0F + (hoverAnimation.getOutput().floatValue() - 1.0F) * 0.05F;

        matrix.push();
        matrix.translate(x + width / 2.0F, y + height / 2.0F, 0);
        matrix.scale(scale, scale, 1.0F);
        matrix.translate(-(x + width / 2.0F), -(y + height / 2.0F), 0);

        rectangle.render(ShapeProperties.create(matrix, x, y, width, HEADER_HEIGHT)
                .round(5, 0, 5, 0).color(ColorUtil.getGuiRectColor2(1)).build());

        rectangle.render(ShapeProperties.create(matrix, x, y, width, height)
                .round(5).softness(1).thickness(2.2F)
                .outlineColor(ColorUtil.getOutline(0.56f))
                .color(ColorUtil.getGuiRectColor(0.0f)).build());

        Fonts.getSize(14, INTER_BOLD).drawCenteredString(matrix, LocalizationManager.getInstance().get("ui.config_manager"), x + width / 2, y + 7, ColorUtil.getText());

        renderInputField(context, mouseX, mouseY);
        renderConfigsList(context, mouseX, mouseY);

        matrix.pop();
    }

    private void renderInputField(DrawContext context, int mouseX, int mouseY) {
        MatrixStack matrix = context.getMatrices();

        float inputY = y + HEADER_HEIGHT + PADDING;
        boolean inputHovered = MathUtil.isHovered(mouseX, mouseY, x + PADDING, inputY, width - 2 * PADDING, INPUT_HEIGHT);
        typingAnimation.setDirection((typing || inputHovered) ? Direction.FORWARDS : Direction.BACKWARDS);
        float typingAnim = typingAnimation.getOutput().floatValue();

        rectangle.render(ShapeProperties.create(matrix, x + PADDING, inputY, width - 2 * PADDING, INPUT_HEIGHT)
                .round(2).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getGuiRectColor(0.5f + typingAnim * 0.3f)).build());

        FontRenderer font = Fonts.getSize(13);
        updateXOffset(font, cursorPosition);

        String displayText = inputText.equalsIgnoreCase("") && !typing ? LocalizationManager.getInstance().get("ui.config.placeholder") : inputText;
        int textColor = inputText.isEmpty() && !typing ? ColorUtil.getDescription() : ColorUtil.getText();

        ScissorManager scissorManager = Main.getInstance().getScissorManager();
        scissorManager.push(context.getMatrices().peek().getPositionMatrix(), x + PADDING + 3, inputY, width - 2 * PADDING - 6, INPUT_HEIGHT);


        font.drawString(matrix, displayText, x + PADDING + 3 - xOffset, inputY + 6, textColor);

        long currentTime = System.currentTimeMillis();
        boolean focused = typing && (currentTime % 1000 < 500);
        if (focused) {
            float cursorX = font.getStringWidth(inputText.substring(0, cursorPosition));
            rectangle.render(ShapeProperties.create(matrix, x + PADDING + 3 - xOffset + cursorX, inputY + 2, 0.5f, 9).color(-1).build());
        }

        scissorManager.pop();

        String instructionText = inputText.isEmpty() ? LocalizationManager.getInstance().get("ui.config.instruction_empty") :
                                ConfigUtils.isConfig(inputText.trim()) ? LocalizationManager.getInstance().get("ui.config.instruction_exists") : LocalizationManager.getInstance().get("ui.config.instruction_new");
        Fonts.getSize(10).drawCenteredString(matrix, instructionText, x + width / 2, inputY + INPUT_HEIGHT + 4, ColorUtil.getDescription());
    }

    private void renderConfigsList(DrawContext context, int mouseX, int mouseY) {
        List<Config> configs = ConfigUtils.searchConfigs(inputText);
        MatrixStack matrix = context.getMatrices();
        Matrix4f positionMatrix = matrix.peek().getPositionMatrix();
        ScissorManager scissorManager = Main.getInstance().getScissorManager();

        if (configs.isEmpty()) {
            float emptyY = y + HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 2 + 14 + 15;
            if (inputText.trim().isEmpty()) {
                Fonts.getSize(12).drawCenteredString(matrix, LocalizationManager.getInstance().get("ui.config.empty_title"), x + width / 2, emptyY, ColorUtil.getDescription());
                Fonts.getSize(10).drawCenteredString(matrix, LocalizationManager.getInstance().get("ui.config.empty_subtitle"), x + width / 2, emptyY + 12, ColorUtil.getDescription(0.4f));
            } else {
                Fonts.getSize(12).drawCenteredString(matrix, LocalizationManager.getInstance().get("ui.config.no_match_title"), x + width / 2, emptyY, ColorUtil.getDescription());
                Fonts.getSize(10).drawCenteredString(matrix, LocalizationManager.getInstance().get("ui.config.no_match_subtitle"), x + width / 2, emptyY + 12, ColorUtil.getDescription(0.4f));
            }
            return;
        }

        float listStartY = y + HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 2 + 14;
        float listHeight = height - (HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 3 + 14) - 5;

        int maxScroll = getScroll(configs, (int) listHeight);

        listScrollOffset = MathHelper.clamp(listScrollOffset, 0.0, maxScroll);
        smoothListScrollOffset = MathUtil.interpolateSmooth(4, smoothListScrollOffset, listScrollOffset);

        scissorManager.push(positionMatrix, x + PADDING, listStartY, width - 2 * PADDING, listHeight);

        float currentY = listStartY - (float)smoothListScrollOffset;

        for (int i = 0; i < configs.size(); i++) {
            Config config = configs.get(i);
            float entryY = currentY + i * (CONFIG_ENTRY_HEIGHT + CONFIG_ENTRY_SPACING);

            if (entryY + CONFIG_ENTRY_HEIGHT < listStartY || entryY > listStartY + listHeight) {
                continue;
            }

            boolean withinScrollableArea = mouseX >= x + PADDING && mouseX <= x + width - PADDING &&
                                         mouseY >= listStartY && mouseY <= listStartY + listHeight;
            boolean entryHovered = withinScrollableArea &&
                                  mouseY >= entryY && mouseY <= entryY + CONFIG_ENTRY_HEIGHT;

            String configKey = config.getName() + "_" + i;
            Animation appearAnimation = cardAppearAnimations.computeIfAbsent(configKey,
                k -> new DecelerateAnimation().setMs(300).setValue(1.0f));

            float animValue = appearAnimation.getOutput().floatValue();
            boolean isDisappearing = cardDisappearing.getOrDefault(configKey, false);
            float effectiveValue = isDisappearing ? (1.0f - animValue) : animValue;
            float scale = 0.8f + effectiveValue * 0.2f;
            int alpha = (int) (255 * effectiveValue);

            float cardCenterX = x + PADDING + (width - 2 * PADDING) / 2f;
            float cardCenterY = entryY + CONFIG_ENTRY_HEIGHT / 2f;
            int finalI = i;
            MathUtil.scale(matrix, cardCenterX, cardCenterY, scale, () -> {
                int bgColor = (alpha << 24) | (ColorUtil.getGuiRectColor(0.4f) & 0x00FFFFFF);
                int outlineColor = (alpha << 24) | ((entryHovered ? ColorUtil.getClientColor(0.8f) : ColorUtil.getOutline()) & 0x00FFFFFF);

                rectangle.render(ShapeProperties.create(matrix, x + PADDING, entryY, width - 2 * PADDING, CONFIG_ENTRY_HEIGHT)
                        .round(2).thickness(2).outlineColor(outlineColor)
                        .color(bgColor).build());

                boolean isActiveConfig = ConfigUtils.isActiveConfig(config.getName());

                int baseTextColor = isActiveConfig ? ColorUtil.getClientColor() : ColorUtil.getText();
                int textColor = (alpha << 24) | (baseTextColor & 0x00FFFFFF);
                String configName = config.getName();
                String activeIndicator = isActiveConfig ? LocalizationManager.getInstance().get("ui.config.active_indicator") : "";

                if (editingConfigName != null && editingConfigName.equals(configName)) {
                    renderInlineEditField(context, matrix, x + PADDING + 5, entryY + 2, width - PADDING * 2 - 50);
                } else {
                    String displayName;
                    if (configName.length() > 13) {
                        displayName = configName.substring(0, 13) + "..." + activeIndicator;
                    } else {
                        displayName = configName + activeIndicator;
                    }
                    Fonts.getSize(12, INTER_BOLD).drawString(matrix, displayName, x + PADDING + 5, entryY + 6, textColor);
                }

                if (isActiveConfig) {
                    float dotSize = 4f;
                    float dotX = x + width - PADDING - 44;
                    float dotY = entryY + CONFIG_ENTRY_HEIGHT / 2f - dotSize / 2f;
                    int dotColor = (alpha << 24) | (ColorUtil.getClientColor() & 0x00FFFFFF);
                    rectangle.render(ShapeProperties.create(matrix, dotX, dotY, dotSize, dotSize)
                            .round(dotSize / 2f).color(dotColor).build());
                }

                float iconSize = 8.4f;
                float editX = x + width - PADDING - iconSize * 2 - 8;
                float deleteX = x + width - PADDING - iconSize - 4;
                float iconY = entryY + (CONFIG_ENTRY_HEIGHT - iconSize) / 2;

                boolean editIconHovered = MathUtil.isHovered(mouseX, mouseY, editX, iconY, iconSize, iconSize);
                boolean deleteIconHovered = MathUtil.isHovered(mouseX, mouseY, deleteX, iconY, iconSize, iconSize);

                String editAnimKey = config.getName() + "_" + finalI + "_edit";
                Animation editHoverAnim = editIconHoverAnimations.computeIfAbsent(editAnimKey,
                        k -> new DecelerateAnimation().setMs(150).setValue(1));
                editHoverAnim.setDirection(editIconHovered ? Direction.BACKWARDS : Direction.FORWARDS);

                float editAnimValue = editHoverAnim.getOutput().floatValue();
                int greyColor = ColorUtil.getDescription();
                int clientColor = ColorUtil.getClientColor();
                int editColor = interpolateColor(clientColor, greyColor, editAnimValue);
                int editIconColor = (alpha << 24) | (editColor & 0x00FFFFFF);
                image.setTexture("textures/edit.png").render(ShapeProperties.create(matrix, editX, iconY, iconSize, iconSize).color(editIconColor).build());

                boolean canDelete = ConfigUtils.canDeleteConfig();
                String deleteAnimKey = config.getName() + "_" + finalI + "_delete";
                Animation deleteHoverAnim = deleteIconHoverAnimations.computeIfAbsent(deleteAnimKey,
                        k -> new DecelerateAnimation().setMs(150).setValue(1));
                deleteHoverAnim.setDirection(deleteIconHovered && canDelete ? Direction.BACKWARDS : Direction.FORWARDS);

                float deleteAnimValue = deleteHoverAnim.getOutput().floatValue();
                int disabledColor = ColorUtil.getDescription(0.27f);
                int deleteBaseColor = canDelete ? greyColor : disabledColor;
                int deleteTargetColor = canDelete ? clientColor : disabledColor;
                int deleteColor = interpolateColor(deleteTargetColor, deleteBaseColor, deleteAnimValue);
                int deleteIconColor = (alpha << 24) | (deleteColor & 0x00FFFFFF);
                image.setTexture("textures/trash.png").render(ShapeProperties.create(matrix, deleteX, iconY, iconSize, iconSize).color(deleteIconColor).build());
            });
        }

        cardAppearAnimations.entrySet().removeIf(entry -> {
            String key = entry.getKey();
            Animation animation = entry.getValue();
            boolean isDisappearing = cardDisappearing.getOrDefault(key, false);

            if (isDisappearing && animation.getOutput().floatValue() <= 0.01f) {
                cardDisappearing.remove(key);
                editIconHoverAnimations.remove(key + "_edit");
                deleteIconHoverAnimations.remove(key + "_delete");
                return true;
            }
            return false;
        });

        scissorManager.pop();
    }

    private int getScroll(List<Config> configs, int listHeight) {
        int totalContentHeight = configs.size() * (CONFIG_ENTRY_HEIGHT + CONFIG_ENTRY_SPACING);
        return Math.max(0, totalContentHeight - listHeight);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        float inputY = y + HEADER_HEIGHT + PADDING;
        if (MathUtil.isHovered(mouseX, mouseY, x + PADDING, inputY, width - 2 * PADDING, INPUT_HEIGHT)) {
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastClickTime < 250) {
                cursorPosition = inputText.length();
            } else {
                SearchComponent.typing = false;
                FriendsListComponent.typing = false;
                typing = true;
                lastClickTime = currentTime;
                cursorPosition = getCursorIndexAt(mouseX);
            }
            return true;
        }

        List<Config> configs = ConfigUtils.searchConfigs(inputText);
        if (!configs.isEmpty()) {
            float listStartY = y + HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 2 + 14;
            float listHeight = height - (HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 3 + 14);

            if (MathUtil.isHovered(mouseX, mouseY, x + PADDING, listStartY, width - 2 * PADDING, listHeight)) {
                float currentY = listStartY - (float)smoothListScrollOffset;

                for (int i = 0; i < configs.size(); i++) {
                    Config config = configs.get(i);
                    float entryY = currentY + i * (CONFIG_ENTRY_HEIGHT + CONFIG_ENTRY_SPACING);

                    if (entryY + CONFIG_ENTRY_HEIGHT < listStartY || entryY > listStartY + listHeight) {
                        continue;
                    }

                    float iconSize = 8.4f;
                    float editX = x + width - PADDING - iconSize * 2 - 8;
                    float deleteX = x + width - PADDING - iconSize - 4;
                    float iconY = entryY + (CONFIG_ENTRY_HEIGHT - iconSize) / 2;

                    if (mouseX >= editX - 2 && mouseX <= editX + iconSize + 2 &&
                        mouseY >= iconY - 2 && mouseY <= iconY + iconSize + 2) {
                        startRenaming(config.getName());
                        return true;
                    }

                    if (ConfigUtils.canDeleteConfig() &&
                        mouseX >= deleteX - 2 && mouseX <= deleteX + iconSize + 2 &&
                        mouseY >= iconY - 2 && mouseY <= iconY + iconSize + 2) {
                        removeConfig(config.getName());
                        return true;
                    }

                    if (mouseY >= entryY && mouseY <= entryY + CONFIG_ENTRY_HEIGHT &&
                        mouseX < editX - 5) {

                        if (editingConfigName != null && editingConfigName.equals(config.getName())) {
                            float fieldX = x + PADDING + 5;
                            float relativeX = (float) mouseX - fieldX - 3 + editingXOffset;
                            FontRenderer font = Fonts.getSize(12, INTER_BOLD);

                            int position = 0;
                            while (position < editingText.length()) {
                                float textWidth = font.getStringWidth(editingText.substring(0, position + 1));
                                if (textWidth > relativeX) {
                                    break;
                                }
                                position++;
                            }
                            editingCursorPosition = position;
                        } else {
                            if (!ConfigUtils.isActiveConfig(config.getName())) {
                                loadConfig(config.getName());
                            }
                        }
                        return true;
                    }
                }
                return true;
            }
        }

        typing = false;
        if (editingConfigName != null) {
            editingConfigName = null;
            editingText = "";
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }


    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        List<Config> configs = ConfigUtils.searchConfigs(inputText);
        if (configs.isEmpty()) return super.mouseScrolled(mouseX, mouseY, amount);

        float listStartY = y + HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 2 + 14;
        float listHeight = height - (HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 3 + 14);

        if (MathUtil.isHovered(mouseX, mouseY, x + PADDING, listStartY, width - 2 * PADDING, listHeight)) {
            int totalContentHeight = configs.size() * (CONFIG_ENTRY_HEIGHT + CONFIG_ENTRY_SPACING);
            int maxScroll = Math.max(0, totalContentHeight - (int)listHeight);

            if (maxScroll > 0) {
                listScrollOffset = MathHelper.clamp(listScrollOffset - amount * 15, 0.0, maxScroll);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (editingConfigName != null) {
            switch (keyCode) {
                case GLFW.GLFW_KEY_ESCAPE -> {
                    editingConfigName = null;
                    editingText = "";
                    return true;
                }
                case GLFW.GLFW_KEY_ENTER -> {
                    if (!editingText.trim().isEmpty()) {
                        renameConfig(editingConfigName, editingText.trim());
                    }
                    editingConfigName = null;
                    editingText = "";
                    return true;
                }
                case GLFW.GLFW_KEY_BACKSPACE -> {
                    if (editingCursorPosition > 0) {
                        editingText = editingText.substring(0, editingCursorPosition - 1) + editingText.substring(editingCursorPosition);
                        editingCursorPosition--;
                    }
                    return true;
                }
                case GLFW.GLFW_KEY_LEFT -> {
                    if (editingCursorPosition > 0) {
                        editingCursorPosition--;
                    }
                    return true;
                }
                case GLFW.GLFW_KEY_RIGHT -> {
                    if (editingCursorPosition < editingText.length()) {
                        editingCursorPosition++;
                    }
                    return true;
                }
            }
        } else if (typing) {
            switch (keyCode) {
                case GLFW.GLFW_KEY_BACKSPACE, GLFW.GLFW_KEY_ENTER -> handleTextModification(keyCode);
                case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT -> moveCursor(keyCode);
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (editingConfigName != null && chr >= 32) {
            editingText = editingText.substring(0, editingCursorPosition) + chr + editingText.substring(editingCursorPosition);
            editingCursorPosition++;
            return true;
        } else if (typing && Fonts.getSize(13).getStringWidth(inputText) < width - 2 * PADDING - 7 && chr >= 32) {
            inputText = inputText.substring(0, cursorPosition) + chr + inputText.substring(cursorPosition);
            cursorPosition++;
            return true;
        }
        return false;
    }

    private void saveCurrentConfig(String configName) {
        try {
            configFile.saveConfig(configName);

            ConfigUtils.setActiveConfig(configName);
        } catch (Exception e) {
            LoggerUtil.error("Failed to save current config: " + configName, e);
        }
    }

    private void loadConfig(String configName) {
        try {
            String currentActiveConfig = ConfigUtils.getActiveConfigName();
            if (currentActiveConfig != null && ConfigUtils.isConfig(currentActiveConfig)) {
                configFile.saveConfig(currentActiveConfig);
            }

            configFile.loadConfig(configName);
            ConfigUtils.setActiveConfig(configName);
        } catch (Exception e) {
            LoggerUtil.error("Failed to load config: " + configName, e);
        }
    }

    private void removeConfig(String configName) {
        if (!ConfigUtils.canDeleteConfig()) {
            return;
        }

        if (ConfigUtils.isActiveConfig(configName)) {
            String nextConfig = ConfigUtils.getNextConfigForDeletion(configName);
            if (nextConfig != null) {
                loadConfig(nextConfig);
            }
        }

        cardAppearAnimations.forEach((key, animation) -> {
            if (key.startsWith(configName + "_")) {
                cardDisappearing.put(key, true);
                animation.setDirection(Direction.BACKWARDS);
            }
        });

        try {
            configFile.deleteConfig(configName);
        } catch (Exception e) {
            LoggerUtil.error("Failed to remove config: " + configName, e);
        }
    }

    public void saveActiveConfigIfExists() {
        try {
            String activeConfigName = ConfigUtils.getActiveConfigName();
            if (activeConfigName != null && ConfigUtils.isConfig(activeConfigName)) {
                configFile.saveConfig(activeConfigName);
            }
        } catch (Exception e) {
            LoggerUtil.error("Failed to save active config", e);
        }
    }

    public int getComponentHeight() {
        List<Config> configs = ConfigUtils.searchConfigs(inputText);
        int baseHeight = HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 3 - 40;

        if (configs.isEmpty()) {
            int emptyHeight = baseHeight + 50;
            return Math.max(emptyHeight, MIN_CARD_HEIGHT);
        }

        int configsListHeight = Math.min(configs.size() * (CONFIG_ENTRY_HEIGHT + CONFIG_ENTRY_SPACING), 120);
        int totalHeight = baseHeight + configsListHeight + 10;
        return Math.max(totalHeight, MIN_CARD_HEIGHT);
    }


    private void handleTextModification(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            if (cursorPosition > 0) {
                inputText = inputText.substring(0, cursorPosition - 1) + inputText.substring(cursorPosition);
                cursorPosition--;
            }
        } else if (keyCode == GLFW.GLFW_KEY_ENTER) {
            handleEnterKey();
        }
    }

    private void handleEnterKey() {
        String configName = inputText.trim();
        if (!configName.isEmpty()) {
            if (renamingConfig != null) {
                renameConfig(renamingConfig, configName);
                renamingConfig = null;
            } else if (ConfigUtils.isConfig(configName)) {
                loadConfig(configName);
            } else {
                saveCurrentConfig(configName);
            }
            inputText = "";
            cursorPosition = 0;
            typing = false;
        }
    }

    private void moveCursor(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_LEFT && cursorPosition > 0) {
            cursorPosition--;
        } else if (keyCode == GLFW.GLFW_KEY_RIGHT && cursorPosition < inputText.length()) {
            cursorPosition++;
        }
    }


    private int getCursorIndexAt(double mouseX) {
        FontRenderer font = Fonts.getSize(13);
        float relativeX = (float) mouseX - x - PADDING - 3 + xOffset;
        int position = 0;
        while (position < inputText.length()) {
            float textWidth = font.getStringWidth(inputText.substring(0, position + 1));
            if (textWidth > relativeX) {
                break;
            }
            position++;
        }
        return position;
    }

    private void updateXOffset(FontRenderer font, int cursorPosition) {
        float cursorX = font.getStringWidth(inputText.substring(0, cursorPosition));
        if (cursorX < xOffset) {
            xOffset = cursorX;
        } else if (cursorX - xOffset > width - 2 * PADDING - 7) {
            xOffset = cursorX - (width - 2 * PADDING - 7);
        }
    }

    private void updateEditingXOffset(FontRenderer font, int cursorPosition) {
        float cursorX = font.getStringWidth(editingText.substring(0, cursorPosition));
        float fieldWidth = width - PADDING * 2 - 50 - 6;
        if (cursorX < editingXOffset) {
            editingXOffset = cursorX;
        } else if (cursorX - editingXOffset > fieldWidth) {
            editingXOffset = cursorX - fieldWidth;
        }
    }


    private void renderInlineEditField(DrawContext context, MatrixStack matrix, float fieldX, float fieldY, float fieldWidth) {
        FontRenderer font = Fonts.getSize(12, INTER_BOLD);
        updateEditingXOffset(font, editingCursorPosition);

        ScissorManager scissorManager = Main.getInstance().getScissorManager();
        scissorManager.push(context.getMatrices().peek().getPositionMatrix(), fieldX + 2, fieldY, fieldWidth - 4, (float) 10);

        font.drawString(matrix, editingText, fieldX + 3 - editingXOffset, fieldY + 4, -1);

        long currentTime = System.currentTimeMillis();
        boolean focused = currentTime % 1000 < 500;
        if (focused) {
            float cursorX = font.getStringWidth(editingText.substring(0, editingCursorPosition));
            rectangle.render(ShapeProperties.create(matrix, fieldX + 3 - editingXOffset + cursorX, fieldY + 1, 0.5f, (float) 10 - 2).color(-1).build());
        }

        scissorManager.pop();
    }

    private void startRenaming(String configName) {
        editingConfigName = configName;
        editingText = configName;
        editingCursorPosition = configName.length();
        editingXOffset = 0;

        SearchComponent.typing = false;
        FriendsListComponent.typing = false;
        typing = false;
    }

    private void renameConfig(String oldName, String newName) {
        try {
            if (ConfigUtils.isConfig(newName)) {
                LoggerUtil.warn("Config with name " + newName + " already exists");
                return;
            }

            Config oldConfig = ConfigUtils.getConfig(oldName);
            if (oldConfig == null) {
                LoggerUtil.warn("Config not found: " + oldName);
                return;
            }

            File configDir = ConfigUtils.getConfigDirectory();
            File oldFile = new File(configDir, oldConfig.getFileName());
            String newFileName = newName.toLowerCase() + ".soup";
            File newFile = new File(configDir, newFileName);

            if (!oldFile.exists()) {
                LoggerUtil.warn("Config file not found: " + oldConfig.getFileName());
                return;
            }

            if (newFile.exists()) {
                LoggerUtil.error("Config file with name '" + newFileName + "' already exists, cannot rename");
                return;
            }

            LoggerUtil.info("Renaming: " + oldFile.getAbsolutePath() + " -> " + newFile.getAbsolutePath());

            boolean renamed = false;
            try {
                try {
                    java.nio.file.Files.move(oldFile.toPath(), newFile.toPath(),
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
                    LoggerUtil.info("File renamed successfully using atomic move");
                    renamed = true;
                } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                    LoggerUtil.info("Atomic move not supported, using regular move");
                    java.nio.file.Files.move(oldFile.toPath(), newFile.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    LoggerUtil.info("File renamed successfully using regular move");
                    renamed = true;
                }
            } catch (java.io.IOException e) {
                LoggerUtil.warn("Failed to move file, trying copy+delete approach: " + e.getMessage());

                try {
                    java.nio.file.Files.copy(oldFile.toPath(), newFile.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    LoggerUtil.info("File copied successfully");

                    if (!newFile.exists()) {
                        LoggerUtil.error("New file was not created!");
                        return;
                    }

                    int attempts = 0;
                    while (attempts < 5 && oldFile.exists()) {
                        if (oldFile.delete()) {
                            LoggerUtil.info("Old file deleted successfully");
                            renamed = true;
                            break;
                        }

                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }
                        attempts++;
                    }

                    if (!renamed) {
                        LoggerUtil.error("Failed to delete old config file after " + attempts + " attempts: " + oldFile.getName());
                        newFile.delete();
                    }
                } catch (java.io.IOException e2) {
                    LoggerUtil.error("Failed to copy config file during rename", e2);
                    if (newFile.exists()) {
                        newFile.delete();
                    }
                }
            }

            if (renamed) {
                boolean wasActive = ConfigUtils.isActiveConfig(oldName);

                ConfigUtils.removeConfig(oldConfig);

                String capitalizedNewName = newName;
                if (!capitalizedNewName.isEmpty()) {
                    capitalizedNewName = capitalizedNewName.substring(0, 1).toUpperCase() + capitalizedNewName.substring(1);
                }

                Config newConfig = new Config(capitalizedNewName, oldConfig.getDescription(), newFileName, newFile.lastModified());
                ConfigUtils.addConfig(newConfig);

                if (wasActive) {
                    if (ConfigUtils.getConfigManager() != null) {
                        ConfigUtils.getConfigManager().setCurrentConfig(newFile);
                        ConfigUtils.getConfigManager().saveCurrentConfig();
                    }
                    ConfigUtils.setActiveConfigName(capitalizedNewName);
                }

                LoggerUtil.info("Successfully renamed config from '" + oldName + "' to '" + capitalizedNewName + "'");
            } else {
                LoggerUtil.error("Failed to rename config file from " + oldConfig.getFileName() + " to " + newFileName);
            }
        } catch (Exception e) {
            LoggerUtil.error("Failed to rename config from " + oldName + " to " + newName, e);
        }
    }

    private int interpolateColor(int startColor, int endColor, float progress) {
        int startA = (startColor >> 24) & 0xFF;
        int startR = (startColor >> 16) & 0xFF;
        int startG = (startColor >> 8) & 0xFF;
        int startB = startColor & 0xFF;

        int endA = (endColor >> 24) & 0xFF;
        int endR = (endColor >> 16) & 0xFF;
        int endG = (endColor >> 8) & 0xFF;
        int endB = endColor & 0xFF;

        int a = (int) (startA + (endA - startA) * progress);
        int r = (int) (startR + (endR - startR) * progress);
        int g = (int) (startG + (endG - startG) * progress);
        int b = (int) (startB + (endB - startB) * progress);

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private void refreshConfigsOptimized() {
        try {
            File configDir = ConfigUtils.getConfigDirectory();
            if (!configDir.exists()) {
                return;
            }

            File[] configFiles = configDir.listFiles((dir, name) -> name.endsWith(".soup"));
            String[] currentFiles = new String[0];

            if (configFiles != null) {
                currentFiles = new String[configFiles.length];
                for (int i = 0; i < configFiles.length; i++) {
                    currentFiles[i] = configFiles[i].getName();
                }
                Arrays.sort(currentFiles);
            }

            if (!Arrays.equals(lastScannedFiles, currentFiles)) {
                ConfigUtils.loadConfigsFromDirectory();
                lastScannedFiles = currentFiles;
            }

        } catch (Exception e) {
            LoggerUtil.warn("Failed to refresh configs, will retry later", e);
        }
    }
}