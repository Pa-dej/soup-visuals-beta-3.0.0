package padej.soup.implement.menu.components.implement.other;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.lwjgl.glfw.GLFW;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.render.ScissorManager;
import padej.soup.core.Main;
import padej.soup.implement.menu.MenuScreen;
import padej.soup.implement.menu.components.AbstractComponent;
import net.minecraft.util.math.MathHelper;
import padej.soup.api.feature.module.setting.implement.GroupSetting;

public class SearchComponent extends AbstractComponent {
    public static boolean typing = false;
    private int cursorPosition = 0;
    private long lastClickTime = 0;
    private float xOffset = 0;
    @Getter
    private String text = "";
    @Setter
    private ModuleCategory previousCategory = ModuleCategory.VISUALS;

    private float animatedWidth = 17;
    private static final float COLLAPSED_WIDTH = 17;
    private static final float EXPANDED_WIDTH = 78;
    private static final float ICON_SIZE = 7;
    private final Animation hoverAnimation = new DecelerateAnimation().setMs(200).setValue(0.15f);
    private final Animation selectAnimation = new DecelerateAnimation().setMs(200).setValue(1);

    public float getAnimationProgress() {
        return (animatedWidth - COLLAPSED_WIDTH) / (EXPANDED_WIDTH - COLLAPSED_WIDTH);
    }

    public void setText(String text) {
        this.text = text;
        cursorPosition = text.length();
    }

    public void setCursorPosition(int position) {
        this.cursorPosition = Math.max(0, Math.min(position, text.length()));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MatrixStack matrix = context.getMatrices();
        FontRenderer font = Fonts.getSize(12);

        updateXOffset(font, cursorPosition);

        float targetWidth = typing ? EXPANDED_WIDTH : COLLAPSED_WIDTH;
        animatedWidth = MathHelper.lerp(delta * 0.5F, animatedWidth, targetWidth);

        width = animatedWidth;
        height = 17;

        boolean isSearchSelected = MenuScreen.INSTANCE.getCategory() == ModuleCategory.SEARCH;

        boolean isHovered = MathUtil.isHovered(mouseX, mouseY, x, y, width, height);
        hoverAnimation.setDirection(isHovered ? Direction.FORWARDS : Direction.BACKWARDS);

        selectAnimation.setDirection(isSearchSelected ? Direction.FORWARDS : Direction.BACKWARDS);

        float hoverScale = 1.0f + hoverAnimation.getOutput().floatValue();
        float selectProgress = selectAnimation.getOutput().floatValue();

        float centerX = x + width / 2.0f;
        float centerY = y + height / 2.0f;

        MathUtil.scale(matrix, centerX, centerY, hoverScale, () -> {
            int outlineColor = ColorUtil.overCol(ColorUtil.getOutline(), ColorUtil.getClientColor(), selectProgress);
            int iconColor = ColorUtil.overCol(ColorUtil.getText(), ColorUtil.getClientColor(), selectProgress);

            rectangle.render(ShapeProperties.create(matrix, x, y, width, height)
                    .round(3).thickness(2).softness(1).outlineColor(outlineColor).color(ColorUtil.getGuiRectColor(0.5F)).build());

            float iconX;
            float iconY = y + (height - ICON_SIZE) / 2;

            if (animatedWidth < EXPANDED_WIDTH - 1) {
                float progress = (animatedWidth - COLLAPSED_WIDTH) / (EXPANDED_WIDTH - COLLAPSED_WIDTH);
                float collapsedIconX = x + (COLLAPSED_WIDTH - ICON_SIZE) / 2;
                float expandedIconX = x + width - ICON_SIZE - 5;
                iconX = MathHelper.lerp(progress, collapsedIconX, expandedIconX);
            } else {
                iconX = x + width - ICON_SIZE - 5;
            }

            image.setTexture("textures/search.png").render(ShapeProperties.create(matrix, iconX, iconY, ICON_SIZE, ICON_SIZE).color(iconColor).build());

            float animationProgress = (animatedWidth - COLLAPSED_WIDTH) / (EXPANDED_WIDTH - COLLAPSED_WIDTH);
        float textAlpha = Math.max(0, Math.min(1.0F, (animationProgress - 0.2F) / 0.6F));

            if (textAlpha > 0.01F) {
            String displayText = text;

            ScissorManager scissor = Main.getInstance().getScissorManager();
            scissor.push(matrix.peek().getPositionMatrix(), x + 1, y, width - ICON_SIZE - 8, height);

            if (!text.isEmpty() && typing) {
                String searchText = text.toLowerCase();

                int autocompleteAlpha = (int) (textAlpha * 0x77) << 24;
                int autocompleteColor = autocompleteAlpha | 0x777777;

                Main.getInstance().getModuleProvider().getModules().stream()
                        .filter(mod -> mod.getLocalizedName().toLowerCase().startsWith(searchText))
                        .findFirst()
                        .ifPresentOrElse(module -> {
                            String completion = module.getLocalizedName();
                            String remainingText = completion.substring(text.length());
                            float textWidth = font.getStringWidth(text);

                            FontRenderer italicFont = Fonts.getSize(12, Fonts.Type.INTER_DEFAULT);
                            italicFont.drawString(context.getMatrices(), remainingText,
                                    x + 4 + textWidth, y + (height / 2) - 1.0F, autocompleteColor);
                        }, () -> {
                            findFirstMatchingSetting(searchText).ifPresent(setting -> {
                                String completion = setting.getLocalizedName();
                                String remainingText = completion.substring(text.length());
                                float textWidth = font.getStringWidth(text);

                                FontRenderer italicFont = Fonts.getSize(12, Fonts.Type.INTER_DEFAULT);
                                italicFont.drawString(context.getMatrices(), remainingText,
                                        x + 4 + textWidth, y + (height / 2) - 1.0F, autocompleteColor);
                            });
                        });
            }

                int alpha = (int) (textAlpha * 255) << 24;

            font.drawString(context.getMatrices(), displayText, x + 4, y + (height / 2) - 1.0F, ColorUtil.getDescription());

            scissor.pop();

                long currentTime = System.currentTimeMillis();
            boolean focused = typing && (currentTime % 1000 < 500);

            if (focused && textAlpha > 0.5F) {
                float cursorX = font.getStringWidth(text.substring(0, cursorPosition));
                int cursorColor = (int) (textAlpha * 255) << 24 | 0xFFFFFF;
                rectangle.render(ShapeProperties.create(matrix, x + 4 - xOffset + cursorX, y + (height / 2) - 3.5F, 0.5F, 7).color(cursorColor).build());
            }
        }
        });
    }

    
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (MathUtil.isHovered(mouseX, mouseY, x, y, width, height) && button == 0) {
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastClickTime < 250 && typing) {
                cursorPosition = text.length();
            } else {
                FriendsListComponent.typing = false;
                ConfigManagerComponent.typing = false;

                boolean wasTyping = typing;
                typing = true;
                lastClickTime = currentTime;

                if (wasTyping && animatedWidth > EXPANDED_WIDTH - 5) {
                    cursorPosition = getCursorIndexAt(mouseX);
                } else {
                    text = "";
                    cursorPosition = 0;
                    xOffset = 0;
                }

                MenuScreen menuScreen = MenuScreen.INSTANCE;
                if (menuScreen.getCategory() != ModuleCategory.SEARCH) {
                    previousCategory = menuScreen.getCategory();
                }
                if (!text.isEmpty()) {
                    menuScreen.setCategory(ModuleCategory.SEARCH);
                }
            }
        } else {
            if (typing) {
                typing = false;
                if (text.isEmpty()) {
                    MenuScreen menuScreen = MenuScreen.INSTANCE;
                    if (menuScreen.getCategory() == ModuleCategory.SEARCH) {
                        menuScreen.setCategory(previousCategory);
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    

    
    @Override
    public boolean charTyped(char chr, int modifiers) {
        float maxTextWidth = EXPANDED_WIDTH - ICON_SIZE - 12;
        if (typing && Fonts.getSize(12).getStringWidth(text) < maxTextWidth) {
            if ((chr == '/' || chr == '.') && text.isEmpty()) {
                return true;
            }

            if (text.isEmpty()) {
                MenuScreen menuScreen = MenuScreen.INSTANCE;
                if (menuScreen.getCategory() != ModuleCategory.SEARCH) {
                    previousCategory = menuScreen.getCategory();
                    menuScreen.setCategory(ModuleCategory.SEARCH);
                }
            }

            text = text.substring(0, cursorPosition) + chr + text.substring(cursorPosition);
            cursorPosition++;
            return true;
        }
        return false;
    }

    
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (typing) {
            switch (keyCode) {
                case GLFW.GLFW_KEY_BACKSPACE, GLFW.GLFW_KEY_ENTER -> handleTextModification(keyCode);
                case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT -> moveCursor(keyCode);
                case GLFW.GLFW_KEY_TAB -> handleTabCompletion();
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    


    private void handleTextModification(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            if (cursorPosition > 0) {
                text = text.substring(0, cursorPosition - 1) + text.substring(cursorPosition);
                cursorPosition--;

                if (text.isEmpty()) {
                    MenuScreen menuScreen = MenuScreen.INSTANCE;
                    if (menuScreen.getCategory() == ModuleCategory.SEARCH) {
                        menuScreen.setCategory(previousCategory);
                    }
                }
            }
        } else if (keyCode == GLFW.GLFW_KEY_ENTER) {
            typing = false;
            if (text.isEmpty()) {
                MenuScreen menuScreen = MenuScreen.INSTANCE;
                if (menuScreen.getCategory() == ModuleCategory.SEARCH) {
                    menuScreen.setCategory(previousCategory);
                }
            }
        }
    }

    
    private void moveCursor(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_LEFT && cursorPosition > 0) {
            cursorPosition--;
        } else if (keyCode == GLFW.GLFW_KEY_RIGHT && cursorPosition < text.length()) {
            cursorPosition++;
        }
    }

    

    
    private int getCursorIndexAt(double mouseX) {
        FontRenderer font = Fonts.getSize(12);
        float relativeX = (float) mouseX - x - 4 + xOffset;
        int position = 0;
        while (position < text.length()) {
            float textWidth = font.getStringWidth(text.substring(0, position + 1));
            if (textWidth > relativeX) {
                break;
            }
            position++;
        }
        return position;
    }

    
    private void updateXOffset(FontRenderer font, int cursorPosition) {
        float cursorX = font.getStringWidth(text.substring(0, cursorPosition));
        float availableWidth = width - ICON_SIZE - 12;
        if (cursorX < xOffset) {
            xOffset = cursorX;
        } else if (cursorX - xOffset > availableWidth) {
            xOffset = cursorX - availableWidth;
        }
    }


    private void handleTabCompletion() {
        if (!text.isEmpty()) {
            String searchText = text.toLowerCase();

            Main.getInstance().getModuleProvider().getModules().stream()
                    .filter(mod -> mod.getLocalizedName().toLowerCase().startsWith(searchText))
                    .findFirst()
                    .ifPresentOrElse(module -> {
                        text = module.getLocalizedName();
                        cursorPosition = text.length();
                    }, () -> {
                        findFirstMatchingSetting(searchText).ifPresent(setting -> {
                            text = setting.getLocalizedName();
                            cursorPosition = text.length();
                        });
                    });
        }
    }

    private java.util.Optional<Setting> findFirstMatchingSetting(String searchText) {
        return Main.getInstance().getModuleProvider().getModules().stream()
                .flatMap(module -> findMatchingSettingInModule(module, searchText).stream())
                .findFirst();
    }

    private java.util.Optional<Setting> findMatchingSettingInModule(
            Module module, String searchText) {
        return module.settings().stream()
                .flatMap(setting -> findMatchingSettingRecursive(setting, searchText).stream())
                .findFirst();
    }

    private java.util.Optional<Setting> findMatchingSettingRecursive(
            Setting setting, String searchText) {

        if (setting.getLocalizedName().toLowerCase().startsWith(searchText)) {
            return java.util.Optional.of(setting);
        }

        if (setting instanceof GroupSetting groupSetting) {
            return groupSetting.getSubSettings().stream()
                    .flatMap(subSetting -> findMatchingSettingRecursive(subSetting, searchText).stream())
                    .findFirst();
        }

        return java.util.Optional.empty();
    }
}
