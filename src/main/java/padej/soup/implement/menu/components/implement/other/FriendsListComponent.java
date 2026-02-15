package padej.soup.implement.menu.components.implement.other;

import padej.soup.api.file.impl.FriendFile;
import padej.soup.api.repository.friend.Friend;
import padej.soup.api.repository.friend.FriendUtils;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.localization.LocalizationManager;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.logger.LoggerUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.render.ScissorManager;
import padej.soup.core.Main;
import padej.soup.implement.menu.components.AbstractComponent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

import static padej.soup.api.system.font.Fonts.Type.INTER_BOLD;

public class FriendsListComponent extends AbstractComponent {
    public static boolean typing = false;
    private String inputText = "";
    private int cursorPosition = 0;
    private long lastClickTime = 0;
    private float xOffset = 0;
    private final Animation hoverAnimation = new DecelerateAnimation().setMs(200).setValue(1);
    private final Animation typingAnimation = new DecelerateAnimation().setMs(200).setValue(0.3f);
    private final Map<String, Animation> cardAppearAnimations = new HashMap<>();
    private final Map<String, Boolean> cardDisappearing = new HashMap<>();
    private double listScrollOffset = 0;
    private double smoothListScrollOffset = 0;

    private static final int HEADER_HEIGHT = 18;
    private static final int INPUT_HEIGHT = 15;
    private static final int FRIEND_ENTRY_HEIGHT = 14;
    private static final int FRIEND_ENTRY_SPACING = 2;
    private static final int PADDING = 9;
    private static final int MIN_CARD_HEIGHT = 130;

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MatrixStack matrix = context.getMatrices();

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

        Fonts.getSize(14, INTER_BOLD).drawCenteredString(matrix, LocalizationManager.getInstance().get("ui.friends_list"), x + width / 2, y + 7, ColorUtil.getText());

        renderInputField(context, mouseX, mouseY);
        renderFriendsList(context, mouseX, mouseY);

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

        String displayText = inputText.equalsIgnoreCase("") && !typing ? LocalizationManager.getInstance().get("ui.friends.placeholder") : inputText;
        int textColor = inputText.isEmpty() && !typing ? ColorUtil.getDescription() : ColorUtil.getText();

        ScissorManager scissorManager = Main.getInstance().getScissorManager();
        scissorManager.push(context.getMatrices().peek().getPositionMatrix(), x + PADDING + 3, inputY, width - 2 * PADDING - 6, INPUT_HEIGHT);

        if (!inputText.isEmpty() && typing) {
            getSuggestion(inputText).ifPresent(suggestion -> {
                String remainingText = suggestion.substring(inputText.length());
                float textWidth = font.getStringWidth(inputText);

                FontRenderer italicFont = Fonts.getSize(13, Fonts.Type.INTER_DEFAULT);
                italicFont.drawString(context.getMatrices(), remainingText,
                        x + PADDING + 3 - xOffset + textWidth, inputY + 6, ColorUtil.getDescription(0.47f));
            });
        }

        font.drawString(matrix, displayText, x + PADDING + 3 - xOffset, inputY + 6, textColor);

        long currentTime = System.currentTimeMillis();
        boolean focused = typing && (currentTime % 1000 < 500);
        if (focused) {
            float cursorX = font.getStringWidth(inputText.substring(0, cursorPosition));
            rectangle.render(ShapeProperties.create(matrix, x + PADDING + 3 - xOffset + cursorX, inputY + 2, 0.5f, 9).color(-1).build());
        }


        scissorManager.pop();

        String instructionText = inputText.isEmpty() ? LocalizationManager.getInstance().get("ui.friends.instruction_empty") : LocalizationManager.getInstance().get("ui.friends.instruction_add");
        Fonts.getSize(10).drawCenteredString(matrix, instructionText, x + width / 2, inputY + INPUT_HEIGHT + 4, ColorUtil.getDescription());
    }

    private void renderFriendsList(DrawContext context, int mouseX, int mouseY) {
        List<Friend> friends = FriendUtils.getFriends();
        MatrixStack matrix = context.getMatrices();
        Matrix4f positionMatrix = matrix.peek().getPositionMatrix();
        ScissorManager scissorManager = Main.getInstance().getScissorManager();

        String searchText = inputText.toLowerCase();

        if (friends.isEmpty()) {
            float emptyY = y + HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 2 + 14 + 15;
            Fonts.getSize(12).drawCenteredString(matrix, LocalizationManager.getInstance().get("ui.friends.empty_title"), x + width / 2, emptyY, ColorUtil.getDescription());
            Fonts.getSize(10).drawCenteredString(matrix, LocalizationManager.getInstance().get("ui.friends.empty_subtitle"), x + width / 2, emptyY + 12, ColorUtil.getDescription(0.4f));
            return;
        }

        float listStartY = y + HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 2 + 14;
        float listHeight = height - (HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 3 + 14);

        int maxScroll = getScroll(searchText, friends, (int) listHeight);

        listScrollOffset = MathHelper.clamp(listScrollOffset, 0.0, maxScroll);
        smoothListScrollOffset = MathUtil.interpolateSmooth(4, smoothListScrollOffset, listScrollOffset);

        scissorManager.push(positionMatrix, x + PADDING, listStartY, width - 2 * PADDING, listHeight);

        float currentY = listStartY - (float) smoothListScrollOffset;

        int visibleIndex = 0;
        for (int i = 0; i < friends.size(); i++) {
            Friend friend = friends.get(i);

            if (!searchText.isEmpty() && !friend.getName().toLowerCase().contains(searchText)) {
                continue;
            }

            float entryY = currentY + visibleIndex * (FRIEND_ENTRY_HEIGHT + FRIEND_ENTRY_SPACING);

            if (entryY + FRIEND_ENTRY_HEIGHT < listStartY || entryY > listStartY + listHeight) {
                visibleIndex++;
                continue;
            }

            boolean withinScrollableArea = mouseX >= x + PADDING && mouseX <= x + width - PADDING &&
                    mouseY >= listStartY && mouseY <= listStartY + listHeight;
            boolean entryHovered = withinScrollableArea &&
                    mouseY >= entryY && mouseY <= entryY + FRIEND_ENTRY_HEIGHT;

            String friendKey = friend.getName() + "_" + i;
            Animation appearAnimation = cardAppearAnimations.computeIfAbsent(friendKey,
                    k -> new DecelerateAnimation().setMs(300).setValue(1.0f));

            float animValue = appearAnimation.getOutput().floatValue();
            boolean isDisappearing = cardDisappearing.getOrDefault(friendKey, false);
            float effectiveValue = isDisappearing ? (1.0f - animValue) : animValue;
            float scale = 0.8f + effectiveValue * 0.2f;
            int alpha = (int) (255 * effectiveValue);

            float cardCenterX = x + PADDING + (width - 2 * PADDING) / 2f;
            float cardCenterY = entryY + FRIEND_ENTRY_HEIGHT / 2f;
            MathUtil.scale(matrix, cardCenterX, cardCenterY, scale, () -> {
                int bgColor = (alpha << 24) | (ColorUtil.getGuiRectColor(0.4f) & 0x00FFFFFF);
                int outlineColor = (alpha << 24) | ((entryHovered ? ColorUtil.getClientColor(0.8f) : ColorUtil.getOutline()) & 0x00FFFFFF);

                rectangle.render(ShapeProperties.create(matrix, x + PADDING, entryY, width - 2 * PADDING, FRIEND_ENTRY_HEIGHT)
                        .round(2).thickness(2).outlineColor(outlineColor)
                        .color(bgColor).build());

                int textColor = (alpha << 24) | (ColorUtil.getText() & 0x00FFFFFF);
                Fonts.getSize(12, INTER_BOLD).drawString(matrix, friend.getName(), x + PADDING + 5, entryY + 6, textColor);

                float iconSize = 8.4f;
                float deleteX = x + width - PADDING - iconSize - 4;
                float deleteY = entryY + (FRIEND_ENTRY_HEIGHT - iconSize) / 2;

                int baseIconColor = entryHovered ? ColorUtil.getClientColor() : ColorUtil.getDescription();
                int iconColor = (alpha << 24) | (baseIconColor & 0x00FFFFFF);
                image.setTexture("textures/trash.png").render(ShapeProperties.create(matrix, deleteX, deleteY, iconSize, iconSize).color(iconColor).build());
            });

            visibleIndex++;
        }

        cardAppearAnimations.entrySet().removeIf(entry -> {
            String key = entry.getKey();
            Animation animation = entry.getValue();
            boolean isDisappearing = cardDisappearing.getOrDefault(key, false);

            if (isDisappearing && animation.getOutput().floatValue() <= 0.01f) {
                cardDisappearing.remove(key);
                return true;
            }
            return false;
        });

        scissorManager.pop();
    }

    private int getScroll(String searchText, List<Friend> friends, int listHeight) {
        int visibleFriendsCount = 0;
        if (searchText.isEmpty()) {
            visibleFriendsCount = friends.size();
        } else {
            for (Friend friend : friends) {
                if (friend.getName().toLowerCase().contains(searchText)) {
                    visibleFriendsCount++;
                }
            }
        }
        int totalContentHeight = visibleFriendsCount * (FRIEND_ENTRY_HEIGHT + FRIEND_ENTRY_SPACING);
        int maxScroll = Math.max(0, totalContentHeight - listHeight);
        return maxScroll;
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
                ConfigManagerComponent.typing = false;
                typing = true;
                lastClickTime = currentTime;
                cursorPosition = getCursorIndexAt(mouseX);
            }
            return true;
        }

        List<Friend> friends = FriendUtils.getFriends();
        if (!friends.isEmpty()) {
            float listStartY = y + HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 2 + 14;
            float listHeight = height - (HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 3 + 14);

            if (MathUtil.isHovered(mouseX, mouseY, x + PADDING, listStartY, width - 2 * PADDING, listHeight)) {
                float currentY = listStartY - (float) smoothListScrollOffset;

                for (int i = 0; i < friends.size(); i++) {
                    Friend friend = friends.get(i);
                    float entryY = currentY + i * (FRIEND_ENTRY_HEIGHT + FRIEND_ENTRY_SPACING);

                    if (entryY + FRIEND_ENTRY_HEIGHT < listStartY || entryY > listStartY + listHeight) {
                        continue;
                    }

                    float iconSize = 8;
                    float deleteX = x + width - PADDING - iconSize - 4;
                    float deleteY = entryY + (FRIEND_ENTRY_HEIGHT - iconSize) / 2;

                    if (mouseX >= deleteX - 2 && mouseX <= deleteX + iconSize + 2 &&
                            mouseY >= deleteY - 2 && mouseY <= deleteY + iconSize + 2) {
                        removeFriend(friend.getName());
                        return true;
                    }
                }
                return true;
            }
        }

        typing = false;
        return super.mouseClicked(mouseX, mouseY, button);
    }


    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        List<Friend> friends = FriendUtils.getFriends();
        if (friends.isEmpty()) return super.mouseScrolled(mouseX, mouseY, amount);

        float listStartY = y + HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 2 + 14;
        float listHeight = height - (HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 3 + 14);

        if (MathUtil.isHovered(mouseX, mouseY, x + PADDING, listStartY, width - 2 * PADDING, listHeight)) {
            int totalContentHeight = friends.size() * (FRIEND_ENTRY_HEIGHT + FRIEND_ENTRY_SPACING);
            int maxScroll = Math.max(0, totalContentHeight - (int) listHeight);

            if (maxScroll > 0) {
                listScrollOffset = MathHelper.clamp(listScrollOffset - amount * 15, 0.0, maxScroll);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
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

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (typing && Fonts.getSize(13).getStringWidth(inputText) < width - 2 * PADDING - 7) {
            inputText = inputText.substring(0, cursorPosition) + chr + inputText.substring(cursorPosition);
            cursorPosition++;
            return true;
        }
        return false;
    }

    private void addFriend() {
        String friendName = inputText.trim();
        if (!friendName.isEmpty() && !FriendUtils.isFriend(friendName)) {
            FriendUtils.addFriend(friendName);
            inputText = "";
            cursorPosition = 0;
            typing = false;
            saveToFile();
        }
    }

    private void removeFriend(String friendName) {
        cardAppearAnimations.forEach((key, animation) -> {
            if (key.startsWith(friendName + "_")) {
                cardDisappearing.put(key, true);
                animation.setDirection(Direction.BACKWARDS);
            }
        });

        FriendUtils.removeFriend(friendName);
        saveToFile();
    }

    private void saveToFile() {
        try {
            File configDir = new File("./soupapi/files/");
            if (!configDir.exists()) {
                configDir.mkdirs();
            }

            FriendFile friendFile = new FriendFile();
            friendFile.saveToFile(configDir);
        } catch (Exception e) {
            LoggerUtil.error("Failed to save friends to file", e);
        }
    }

    public int getComponentHeight() {
        List<Friend> friends = FriendUtils.getFriends();
        int baseHeight = HEADER_HEIGHT + INPUT_HEIGHT + PADDING * 3 - 40;

        if (friends.isEmpty()) {
            int emptyHeight = baseHeight + 50;
            return Math.max(emptyHeight, MIN_CARD_HEIGHT);
        }

        int friendsListHeight = Math.min(friends.size() * (FRIEND_ENTRY_HEIGHT + FRIEND_ENTRY_SPACING), 120);
        int totalHeight = baseHeight + friendsListHeight + 10;
        return Math.max(totalHeight, MIN_CARD_HEIGHT);
    }


    private void handleTextModification(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            if (cursorPosition > 0) {
                inputText = inputText.substring(0, cursorPosition - 1) + inputText.substring(cursorPosition);
                cursorPosition--;
            }
        } else if (keyCode == GLFW.GLFW_KEY_ENTER) {
            addFriend();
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


    private Optional<String> getSuggestion(String input) {
        if (input.isEmpty()) return Optional.empty();

        String lowerInput = input.toLowerCase();
        List<String> suggestions = new ArrayList<>();

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getNetworkHandler() != null) {
            suggestions.addAll(mc.getNetworkHandler().getPlayerList().stream()
                    .map(PlayerListEntry::getProfile)
                    .map(profile -> profile.getName())
                    .filter(name -> name.toLowerCase().startsWith(lowerInput))
                    .collect(Collectors.toList()));
        }

        List<Friend> friends = FriendUtils.getFriends();
        for (Friend friend : friends) {
            String friendName = friend.getName();
            if (friendName.toLowerCase().startsWith(lowerInput) &&
                    !suggestions.contains(friendName)) {
                suggestions.add(friendName);
            }
        }

        return suggestions.stream().findFirst();
    }

    private void handleTabCompletion() {
        if (!inputText.isEmpty()) {
            getSuggestion(inputText).ifPresent(suggestion -> {
                inputText = suggestion;
                cursorPosition = inputText.length();
            });
        }
    }
}