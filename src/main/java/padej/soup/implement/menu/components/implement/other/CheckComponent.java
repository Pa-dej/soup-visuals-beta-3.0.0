package padej.soup.implement.menu.components.implement.other;

import lombok.Setter;
import lombok.experimental.Accessors;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.implement.menu.components.AbstractComponent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

import static padej.soup.api.system.animation.Direction.BACKWARDS;
import static padej.soup.api.system.animation.Direction.FORWARDS;

@Setter
@Accessors(chain = true)
public class CheckComponent extends AbstractComponent {
    private boolean state;
    private Runnable runnable;

    private final Animation alphaAnimation = new DecelerateAnimation()
            .setMs(300)
            .setValue(255);

    private final Animation stencilAnimation = new DecelerateAnimation()
            .setMs(200)
            .setValue(8);


    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MatrixStack matrix = context.getMatrices();

        alphaAnimation.setDirection(state ? FORWARDS : BACKWARDS);
        stencilAnimation.setDirection(state ? FORWARDS : BACKWARDS);

        int stateColor = state ? ColorUtil.getClientColor() : ColorUtil.getGuiRectColor(1);
        int outlineStateColor = state ? ColorUtil.getClientColor() : ColorUtil.getOutline();

        int opacity = alphaAnimation.getOutput().intValue();

        rectangle.render(ShapeProperties.create(matrix, x, y, 8, 8)
                .round(1.5F).thickness(2).softness(0.5F).outlineColor(outlineStateColor).color(MathUtil.applyOpacity(stateColor, opacity)).build());

        float scale = stencilAnimation.getOutput().floatValue() / 8f;

        matrix.push();
        matrix.translate(x + 4, y + 4, 0);
        matrix.scale(scale, scale, 1);
        matrix.translate(-(x + 4), -(y + 4), 0);

        image.setTexture("textures/check.png").render(
                        ShapeProperties.create(matrix, x + 2, y + 2, 4, 4)
                        .color(MathUtil.applyOpacity(0xFFFFFFFF, opacity))
                        .build()
                );

        matrix.pop();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (MathUtil.isHovered(mouseX, mouseY, x, y, 8, 8) && button == 0) {
            SoundManager.playSound(state ? SoundManager.TURN_OFF : SoundManager.TURN_ON);
            runnable.run();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
