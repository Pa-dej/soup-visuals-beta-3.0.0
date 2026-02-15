package padej.soup.implement.menu.components.implement.settings;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import padej.soup.api.feature.module.setting.Setting;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.implement.menu.components.AbstractComponent;

@Getter
@RequiredArgsConstructor
public abstract class AbstractSettingComponent extends AbstractComponent {
    private final Setting setting;
    private final Animation visibilityAnimation = new DecelerateAnimation().setMs(350).setValue(1);
    protected final ResetIconComponent resetIcon = new ResetIconComponent();

    public float currentAlpha = 1.0f;

    public void updateVisibilityAnimation() {
        visibilityAnimation.setDirection(setting.isVisible() ? Direction.FORWARDS : Direction.BACKWARDS);
        currentAlpha = visibilityAnimation.getOutput().floatValue();
    }

    public double getVisibilityProgress() {
        return visibilityAnimation.getOutput();
    }

    public boolean shouldSkipRender() {
        return getVisibilityProgress() <= 0.01;
    }

    public float getExpandedHeight() {
        return height;
    }
}
