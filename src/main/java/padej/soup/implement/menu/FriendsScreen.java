package padej.soup.implement.menu;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import padej.soup.api.repository.friend.Friend;
import padej.soup.api.repository.friend.FriendUtils;
import padej.soup.api.file.impl.FriendFile;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.logger.LoggerUtil;

import java.io.File;
import java.util.List;

@Setter
@Getter
public class FriendsScreen extends Screen implements QuickImports {
    private final Animation animation = new DecelerateAnimation().setMs(200).setValue(1);
    private TextFieldWidget friendNameField;
    private ButtonWidget addButton;
    private int x, y, width, height;
    private int scrollOffset = 0;
    private static final int ENTRY_HEIGHT = 20;
    private static final int MAX_VISIBLE_ENTRIES = 8;

    public FriendsScreen() {
        super(Text.of("Friends List"));
    }

    @Override
    protected void init() {
        animation.setDirection(Direction.FORWARDS);

        x = this.width / 2 - 150;
        y = this.height / 2 - 100;
        width = 300;
        height = 200;

        friendNameField = new TextFieldWidget(textRenderer, x + 10, y + 10, 200, 20, Text.of("Friend Name"));
        friendNameField.setPlaceholder(Text.of("Enter friend name..."));
        addDrawableChild(friendNameField);

        addButton = ButtonWidget.builder(Text.of("Add"), button -> addFriend())
                .dimensions(x + 220, y + 10, 70, 20)
                .build();
        addDrawableChild(addButton);

        super.init();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        x = this.width / 2 - 150;
        y = this.height / 2 - 100;

        rectangle.render(ShapeProperties.create(context.getMatrices(), 0, 0, this.width, this.height)
                .color(MathUtil.applyOpacity(0xFF000000, 100 * getScaleAnimation())).build());

        MathUtil.scale(context.getMatrices(), x + (float) width / 2, y + (float) height / 2, getScaleAnimation(), () -> {
            rectangle.render(ShapeProperties.create(context.getMatrices(), x, y, width, height)
                    .color(0xFF2A2A2A).round(8).build());

            context.drawCenteredTextWithShadow(textRenderer, "Friends List", x + width / 2, y + 40, 0xFFFFFF);

            rectangle.render(ShapeProperties.create(context.getMatrices(), x + 10, y + 50, width - 20, height - 70)
                    .color(0xFF1A1A1A).round(4).build());

            renderFriendsList(context, mouseX, mouseY);
        });

        super.render(context, mouseX, mouseY, delta);
    }

    private void renderFriendsList(DrawContext context, int mouseX, int mouseY) {
        List<Friend> friends = FriendUtils.getFriends();
        int listY = y + 55;
        int listHeight = height - 75;
        int maxScroll = Math.max(0, friends.size() - MAX_VISIBLE_ENTRIES);

        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        for (int i = scrollOffset; i < Math.min(friends.size(), scrollOffset + MAX_VISIBLE_ENTRIES); i++) {
            Friend friend = friends.get(i);
            int entryY = listY + (i - scrollOffset) * ENTRY_HEIGHT;

            boolean isHovered = mouseX >= x + 15 && mouseX <= x + width - 25 &&
                               mouseY >= entryY && mouseY <= entryY + ENTRY_HEIGHT;

            if (isHovered) {
                rectangle.render(ShapeProperties.create(context.getMatrices(), x + 15, entryY, width - 50, ENTRY_HEIGHT - 2)
                        .color(0xFF404040).round(2).build());
            }

            context.drawTextWithShadow(textRenderer, friend.getName(), x + 20, entryY + 6, 0xFFFFFF);

            String deleteText = "×";
            int deleteX = x + width - 40;
            int deleteY = entryY + 6;
            boolean deleteHovered = mouseX >= deleteX && mouseX <= deleteX + 10 &&
                                   mouseY >= deleteY && mouseY <= deleteY + 10;

            context.drawTextWithShadow(textRenderer, deleteText, deleteX, deleteY,
                    deleteHovered ? 0xFF6666 : 0xCC6666);
        }

        if (friends.size() > MAX_VISIBLE_ENTRIES) {
            int scrollBarHeight = Math.max(10, (MAX_VISIBLE_ENTRIES * listHeight) / friends.size());
            int scrollBarY = listY + (scrollOffset * (listHeight - scrollBarHeight)) / maxScroll;

            rectangle.render(ShapeProperties.create(context.getMatrices(), x + width - 15, scrollBarY, 3, scrollBarHeight)
                    .color(0xFF666666).round(1).build());
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            List<Friend> friends = FriendUtils.getFriends();
            int listY = y + 55;

            for (int i = scrollOffset; i < Math.min(friends.size(), scrollOffset + MAX_VISIBLE_ENTRIES); i++) {
                Friend friend = friends.get(i);
                int entryY = listY + (i - scrollOffset) * ENTRY_HEIGHT;
                int deleteX = x + width - 40;
                int deleteY = entryY + 6;

                if (mouseX >= deleteX && mouseX <= deleteX + 10 &&
                    mouseY >= deleteY && mouseY <= deleteY + 10) {
                    removeFriend(friend.getName());
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        List<Friend> friends = FriendUtils.getFriends();
        if (friends.size() > MAX_VISIBLE_ENTRIES) {
            scrollOffset = Math.max(0, Math.min(scrollOffset - (int) vertical,
                    friends.size() - MAX_VISIBLE_ENTRIES));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256 && shouldCloseOnEsc()) {
            animation.setDirection(Direction.BACKWARDS);
            return true;
        }

        if (keyCode == 257 && friendNameField.isFocused()) {
            addFriend();
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void addFriend() {
        String friendName = friendNameField.getText().trim();
        if (!friendName.isEmpty() && !FriendUtils.isFriend(friendName)) {
            FriendUtils.addFriend(friendName);
            friendNameField.setText("");
            saveToFile();
        }
    }

    private void removeFriend(String friendName) {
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

    public void openGui() {
        animation.setDirection(Direction.FORWARDS);
        mc.setScreen(this);
    }

    public float getScaleAnimation() {
        return animation.getOutput().floatValue();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (animation.isFinished(Direction.BACKWARDS)) {
            super.close();
        }
    }
}