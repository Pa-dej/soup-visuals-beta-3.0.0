package padej.soup.implement.menu.components.implement.other;

import lombok.Setter;
import lombok.experimental.Accessors;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.discord.DiscordManager;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.RoleCache;
import padej.soup.base.util.render.Render2DUtil;
import padej.soup.base.util.render.ScissorManager;
import padej.soup.core.Main;
import padej.soup.implement.menu.MenuScreen;
import padej.soup.implement.menu.components.AbstractComponent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

@Setter
@Accessors(chain = true)
public class UserComponent extends AbstractComponent {
    private final Animation hoverAnimation = new DecelerateAnimation().setMs(200).setValue(0.15f);
    private final Animation alphaAnimation = new DecelerateAnimation().setMs(300).setValue(1);

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MatrixStack matrix = context.getMatrices();
        Matrix4f positionMatrix = matrix.peek().getPositionMatrix();
        DiscordManager discord = Main.getInstance().getDiscordManager();

        boolean isUserCategory = MenuScreen.INSTANCE.getCategory() == ModuleCategory.PERSONAL_INFO;
        alphaAnimation.setDirection(isUserCategory ? Direction.FORWARDS : Direction.BACKWARDS);

        boolean isHovered = MathUtil.isHovered(mouseX, mouseY, x + 5, y - 30, 54, 16);
        hoverAnimation.setDirection(isHovered ? Direction.FORWARDS : Direction.BACKWARDS);

        float anim = alphaAnimation.getOutput().floatValue();
        float hoverScale = 1.0f + hoverAnimation.getOutput().floatValue();
        float centerX = x + 5 + 54 / 2.0f;
        float centerY = y - 30 + 16 / 2.0f;

        MathUtil.scale(matrix, centerX, centerY, hoverScale, () -> {
            rectangle.render(ShapeProperties.create(matrix, x + 5, y - 30, 54, 16)
                    .round(4).thickness(2).softness(0.5F).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getGuiRectColor(0.5F)).build());

            if (anim != 0) {
                rectangle.render(ShapeProperties.create(matrix, x + 5, y - 30, 54, 16)
                        .round(4).thickness(2)
                        .outlineColor(ColorUtil.getClientColor(anim))
                        .color(ColorUtil.getGuiRectColor2(anim / 2)).build());
            }

            Render2DUtil.drawTexture(context, discord.getAvatarId(), x + 8, y - 27, 10, 5F, 0, 10, 14, ColorUtil.getGuiRectColor(1));

            rectangle.render(ShapeProperties.create(matrix, x + 15F, y - 20.5F, 3.5F, 3.5F)
                    .round(1.75F).color(ColorUtil.getGuiRectColor(1)).build());

            rectangle.render(ShapeProperties.create(matrix, x + 15.75F, y - 19.75F, 2, 2)
                    .round(1F).color(0xFF26c68c).build());

            ScissorManager scissor = Main.getInstance().getScissorManager();
            scissor.push(positionMatrix, x + 5.5F, y - 29.5F, 53, 15);

            String username = mc.player != null ? mc.player.getName().getString() : mc.getSession().getUsername();
            int textColor = isUserCategory ? ColorUtil.getClientColor() : ColorUtil.getDescription();
            Fonts.getSize(8, Fonts.Type.INTER_BOLD).drawString(matrix, username, x + 20, y - 24, textColor);
            Fonts.getSize(8).drawAnimatedGradientString(matrix, RoleCache.getUserRole(username), x + 20, y - 19, ColorUtil.darker(ColorUtil.getClientColor()), ColorUtil.lighter(ColorUtil.getClientColor()));
            scissor.pop();
        });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (MathUtil.isHovered(mouseX, mouseY, x + 5, y - 30, 54, 16) && button == 0) {
            if (MenuScreen.INSTANCE.getCategory() != ModuleCategory.PERSONAL_INFO) {
                SoundManager.playSound(SoundManager.CHANGE_CATEGORY, 2.0f, 1.3f);
            }
            MenuScreen.INSTANCE.setCategory(ModuleCategory.PERSONAL_INFO);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
