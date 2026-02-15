package padej.soup.implement.menu.components.implement.other;

import lombok.Setter;
import lombok.experimental.Accessors;
import net.minecraft.client.gui.DrawContext;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.EaseInOutAnimation;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.math.MathUtil;
import padej.soup.implement.menu.components.AbstractComponent;
import net.minecraft.util.math.RotationAxis;

@Setter
@Accessors(chain = true)
public class SettingComponent extends AbstractComponent {
    private Runnable runnable;
    private boolean windowOpen = false;

    private final Animation rotationAnimation = new EaseInOutAnimation().setMs(600).setValue(1);

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (windowOpen) {
            rotationAnimation.setDirection(Direction.FORWARDS);
        } else {
            rotationAnimation.setDirection(Direction.BACKWARDS);
        }

        float rotationProgress = rotationAnimation.getOutput().floatValue();
        float rotationAngle = 90 + (rotationProgress * 360);

        float centerX = x + 7 / 2f;
        float centerY = y + 7 / 2f;

        context.getMatrices().push();
        context.getMatrices().translate(centerX, centerY, 0);
        context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotationAngle));
        context.getMatrices().translate(-centerX, -centerY, 0);

        image.setTexture("textures/settings.png").render(
            ShapeProperties.create(context.getMatrices(), x, y, 7, 7)
                .color(0xFFafb0bc)
                .build()
        );

        context.getMatrices().pop();
    }


    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (MathUtil.isHovered(mouseX, mouseY, x, y, 7, 7) && button == 0) {
            runnable.run();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
