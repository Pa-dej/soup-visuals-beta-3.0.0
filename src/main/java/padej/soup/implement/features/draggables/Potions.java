package padej.soup.implement.features.draggables;

import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.entity.PlayerIntersectionUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.StringUtil;
import padej.soup.base.util.render.Render2DUtil;
import padej.soup.implement.events.packet.PacketEvent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;

import java.util.List;
import java.util.Objects;

public class Potions extends AbstractDraggable {
    private final List<Potion> list = new java.util.ArrayList<>();

    public Potions() {
        super("Potions", 210, 10, 80, 23, true);
    }

    @Override
    public boolean visible() {
        return !list.isEmpty() || PlayerIntersectionUtil.isChat(mc.currentScreen);
    }

    @Override
    public void tick() {
        list.removeIf(p -> p.anim.isFinished(Direction.BACKWARDS));
        list.forEach(p -> p.effect.update(mc.player, null));

        if (mc.player != null) {
            for (StatusEffectInstance playerEffect : mc.player.getStatusEffects()) {
                boolean exists = list.stream().anyMatch(p ->
                        p.effect.getEffectType().getIdAsString().equals(playerEffect.getEffectType().getIdAsString())
                );
                if (!exists) {
                    list.add(new Potion(playerEffect, new DecelerateAnimation().setMs(150).setValue(1.0F)));
                }
            }
        }
    }

    @Override
    public void packet(PacketEvent e) {
        // Packet handling removed
    }

    @Override
    public void drawDraggable(DrawContext context) {
        MatrixStack matrix = context.getMatrices();
        FontRenderer font = Fonts.getSize(15, Fonts.Type.INTER_DEFAULT);
        FontRenderer fontPotion = Fonts.getSize(13, Fonts.Type.INTER_DEFAULT);

        padej.soup.implement.features.modules.hud.Potions potionsModule =
                padej.soup.implement.features.modules.hud.Potions.getInstance();

        float headerHeight = 16;
        float padding = 5;
        boolean showHeader = potionsModule.getShowHeader().isValue();
        boolean darkenHeader = potionsModule.getDarkenHeader().isValue();

        if (showHeader) {
            int headerColor = darkenHeader ? ColorUtil.getRectDarker(0.9F) : ColorUtil.getRect(0.7F);
            blur.render(ShapeProperties.create(matrix, getX(), getY(), getWidth(), headerHeight)
                    .round(4, 0, 4, 0).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(headerColor).build());

            blur.render(ShapeProperties.create(matrix, getX(), getY() + headerHeight, getWidth(), getHeight() - headerHeight)
                    .round(0, 4, 0, 4).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());
        } else {
            blur.render(ShapeProperties.create(matrix, getX(), getY(), getWidth(), getHeight())
                    .round(4).softness(1).thickness(2).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());
        }

        float centerX = getX() + getWidth() / 2.0F;
        int offset = showHeader ? (int) (headerHeight + 7) : 7;
        int maxWidth = 80;

        if (showHeader) {
            font.drawString(matrix, getName(), (int) (getX() + padding), (int) (getY() + 6.5F), ColorUtil.getText());

            float iconSize = 8;
            float iconPadding = 4;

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

            image.setTexture("textures/potion.png")
                    .render(ShapeProperties.create(matrix, getX() + getWidth() - iconSize - iconPadding, getY() + 4, iconSize, iconSize)
                            .color(iconColor)
                            .build());
        }
        for (Potion potion : list) {
            StatusEffectInstance effect = potion.effect;
            float animation = potion.anim.getOutput().floatValue();
            float centerY = getY() + offset;
            int amplifier = effect.getAmplifier();

            String name = effect.getEffectType().value().getName().getString();
            String duration = getDuration(effect);

            String lvl;
            if (amplifier > 0) {
                String levelStr = potionsModule.getRomanNumerals().isValue()
                        ? StringUtil.toRoman(amplifier + 1)
                        : String.valueOf(amplifier + 1);
                lvl = " " + levelStr;
            } else {
                lvl = "";
            }

            MathUtil.scale(matrix, centerX, centerY, 1, animation, () -> {
                Render2DUtil.drawSprite(matrix, mc.getStatusEffectSpriteManager().getSprite(effect.getEffectType()), getX() + 5, (int) centerY - 2, 8, 8);
                rectangle.render(ShapeProperties.create(matrix, getX() + 14, centerY - 1, 0.5F, 7).color(ColorUtil.getOutline(0.75F, 0.5F)).build());

                int nameColor;
                if (potionsModule.getColoredEffects().isValue()) {
                    boolean isBeneficial = effect.getEffectType().value().isBeneficial();
                    nameColor = isBeneficial ? 0xFF55FF55 : 0xFFFF5555;
                } else {
                    nameColor = ColorUtil.getText();
                }

                int durationColor;
                if (effect.getDuration() != -1 && effect.getDuration() <= 120) {
                    float blinkProgress = MathUtil.blinking(1000, 8);
                    durationColor = ColorUtil.overCol(ColorUtil.getText(), 0xFFFF5555, blinkProgress);
                } else {
                    durationColor = ColorUtil.getText();
                }

                fontPotion.drawString(matrix, name + lvl, getX() + 18, centerY + 1, nameColor);
                fontPotion.drawString(matrix, duration, getX() + getWidth() - 5 - fontPotion.getStringWidth(duration), centerY + 1, durationColor);
            });

            int width = (int) fontPotion.getStringWidth(name + lvl + duration) + 30;
            maxWidth = Math.max(width, maxWidth);
            offset += (int) (11 * animation);
        }

        setWidth(maxWidth);
        setHeight(offset);
    }

    private String getDuration(StatusEffectInstance pe) {
        int var1 = pe.getDuration();
        int mins = var1 / 1200;
        return pe.isInfinite() || mins > 60 ? "**:**" : mins + ":" + String.format("%02d", (var1 % 1200) / 20);
    }

    private record Potion(StatusEffectInstance effect, Animation anim) {
    }
}
