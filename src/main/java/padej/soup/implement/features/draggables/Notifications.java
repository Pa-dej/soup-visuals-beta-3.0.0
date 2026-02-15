package padej.soup.implement.features.draggables;

import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.entity.PlayerIntersectionUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.implement.events.container.SetScreenEvent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Notifications extends AbstractDraggable {
    public static Notifications getInstance() {
        return Instance.getDraggable(Notifications.class);
    }

    private final List<Notification> list = new ArrayList<>();
    private final List<Stack> stacks = new ArrayList<>();

    public Notifications() {
        super("Notifications", 0, 50, 100, 15, true);
    }

    @Override
    public void tick() {
        list.forEach(notif -> {
            if (System.currentTimeMillis() > notif.removeTime || (notif.text.getString().contains("Пример Уведомления") && !PlayerIntersectionUtil.isChat(mc.currentScreen)))
                notif.anim.setDirection(Direction.BACKWARDS);
        });
        list.removeIf(notif -> notif.anim.isFinished(Direction.BACKWARDS));
        while (!stacks.isEmpty()) {
            addTextIfNotEmpty(TypePickUp.INVENTORY, "Подняты предметы: ");
            addTextIfNotEmpty(TypePickUp.SHULKER_INVENTORY, "Сложены предметы в шалкер: ");
            addTextIfNotEmpty(TypePickUp.SHULKER, "Поднят шалкер с: ");
        }
    }

    @Override
    public void setScreen(SetScreenEvent e) {
        if (e.getScreen() instanceof ChatScreen) {
            addList("Пример Уведомления", Integer.MAX_VALUE);
        }
    }

    @Override
    public void drawDraggable(DrawContext context) {
        MatrixStack matrix = context.getMatrices();
        FontRenderer font = Fonts.getSize(12, Fonts.Type.INTER_DEFAULT);

        setX((window.getScaledWidth() - getWidth()) / 2);

        float offsetY = 0;
        float iconSize = 8;
        float iconGap = 3;
        float padding = 5;

        padej.soup.implement.features.modules.hud.Notifications notificationsModule =
            padej.soup.implement.features.modules.hud.Notifications.getInstance();

        for (Notification notification : list) {
            float anim = notification.anim.getOutput().floatValue();
            float textWidth = font.getStringWidth(notification.text);
            float width = iconSize + iconGap + textWidth + padding * 2;
            float startY = getY() + offsetY;
            float startX = getX() + (getWidth() - width) / 2;

            MathUtil.setAlpha(anim, () -> {
                blur.render(ShapeProperties.create(matrix, startX, startY, width, getHeight()).round(3)
                        .outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());

                padej.soup.implement.features.modules.hud.Icons iconsModule =
                    padej.soup.implement.features.modules.hud.Icons.getInstance();

                int iconColor;
                if (!iconsModule.getColoredIcons().isValue()) {
                    iconColor = ColorUtil.getText();
                } else if (iconsModule.getIconGradient().isValue()) {
                    iconColor = ColorUtil.fade(8);
                } else {
                    iconColor = ColorUtil.getClientColor();
                }

                image.setTexture("textures/bell.png")
                        .render(ShapeProperties.create(matrix, startX + padding, startY + 3.5F, iconSize, iconSize)
                                .color(iconColor)
                                .build());

                font.drawText(matrix, notification.text, (int) (startX + padding + iconSize + iconGap), startY + 6.5F);
            });
            offsetY += (getHeight() + 3) * anim;
        }
    }

    private void addTextIfNotEmpty(TypePickUp type, String prefix) {
        MutableText text = Text.empty();
        List<Stack> list = stacks.stream().filter(stack -> stack.type.equals(type)).toList();
        for (int i = 0, size = list.size(); i < size; i++) {
            Stack stack = list.get(i);
            if (stack.type != type) continue;
            text.append(stack.text);
            stacks.remove(stack);
            if (text.getString().length() > 150) break;
            if (i + 1 != size) text.append(" ,  ");
        }
        if (!text.equals(Text.empty())) addList(Text.empty().append(prefix).append(text), 8000);
    }

    public void addList(String text, long removeTime) {
        addList(text, removeTime, null);
    }

    public void addList(Text text, long removeTime) {
        addList(text, removeTime, null);
    }

    public void addList(String text, long removeTime, SoundEvent sound) {
        addList(Text.empty().append(text), removeTime, sound);
    }

    public void addList(Text text, long removeTime, SoundEvent sound) {
        list.add(new Notification(text, new DecelerateAnimation().setMs(300).setValue(1), System.currentTimeMillis() + removeTime));
        if (list.size() > 12) list.removeFirst();
        list.sort(Comparator.comparingDouble(notif -> -notif.removeTime));
        if (sound != null) SoundManager.playSound(sound);
    }

    public record Notification(Text text, Animation anim, long removeTime) {
    }

    public record Stack(TypePickUp type, MutableText text) {
    }

    public enum TypePickUp {
        INVENTORY, SHULKER, SHULKER_INVENTORY
    }
}
