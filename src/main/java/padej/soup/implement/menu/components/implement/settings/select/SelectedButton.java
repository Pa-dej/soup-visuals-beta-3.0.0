package padej.soup.implement.menu.components.implement.settings.select;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.render.TargetHudRenderer;
import padej.soup.implement.menu.components.AbstractComponent;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Vector4f;
import padej.soup.implement.features.modules.hud.TargetHud;

import java.util.List;

import static padej.soup.api.system.font.Fonts.Type.INTER_BOLD;

public class SelectedButton extends AbstractComponent {
    private final SelectSetting setting;
    @Getter
    private final String text;

    @Setter
    @Accessors(chain = true)
    private float alpha;

    @Getter
    private boolean isHovered = false;

    private final Animation alphaAnimation = new DecelerateAnimation()
            .setMs(300).setValue(0.5F);

    public SelectedButton(SelectSetting setting, String text) {
        this.setting = setting;
        this.text = text;

        alphaAnimation.setDirection(Direction.BACKWARDS);
    }


    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MatrixStack matrices = context.getMatrices();

        isHovered = MathUtil.isHovered(mouseX, mouseY, x, y, width, height);

        alphaAnimation.setDirection(setting.getSelected().contains(text) ? Direction.FORWARDS : Direction.BACKWARDS);

        float opacity = alphaAnimation.getOutput().floatValue();
        int selectedOpacity = ColorUtil.multAlpha(ColorUtil.multAlpha(ColorUtil.getClientColor(), opacity), alpha);

        if (!alphaAnimation.isFinished(Direction.BACKWARDS)) {
            rectangle.render(ShapeProperties.create(matrices, x, y, width, height + 0.15F).round(getRound(setting.getList(), text)).color(selectedOpacity).build());
        }
        Fonts.getSize(12, INTER_BOLD).drawString(matrices, text, x + 4, y + 5, ColorUtil.getText(alpha));
    }


    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (MathUtil.isHovered(mouseX, mouseY, x, y, width, height) && button == 0) {
            SoundManager.playSound(SoundManager.CLICK);
            setting.setSelected(text);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }


    public void renderTargetHudTooltip(DrawContext context) {
        if (!isTargetHudStyleSetting() || !isHovered) return;

        int screenWidth = window.getScaledWidth();
        int screenHeight = window.getScaledHeight();

        if (mc.player != null) {
            TargetHud hudModule =
                TargetHud.getInstance();
            float scale = hudModule.scale.getValue();

            float baseWidth = text.equals("Default") ? 100 : 120;
            float baseHeight = text.equals("Default") ? 36 : 46;

            float scaledWidth = baseWidth * scale;
            float scaledHeight = baseHeight * scale;

            float xScaleOffset = scaledWidth - baseWidth;
            float yScaleOffset = scaledHeight - baseHeight;

            float tooltipX = screenWidth / 2f - 205;
            float tooltipY = screenHeight / 2f + 120;

            tooltipX += xScaleOffset / 2f;
            tooltipY += yScaleOffset / 2f;

            context.getMatrices().push();
            context.getMatrices().translate(tooltipX + 10 + baseWidth / 2f, tooltipY + 5 + baseHeight / 2f, 0);
            context.getMatrices().scale(scale, scale, 1);
            context.getMatrices().translate(-baseWidth / 2f, -baseHeight / 2f, 0);

            switch (text) {
                case "Default" ->
                        TargetHudRenderer.renderStyleZenith(context, mc.player, 0, 0, 100, 36, 50);
                case "Round" ->
                        TargetHudRenderer.renderStyleAres(context, mc.player, 0, 0, 120, 46, 50);
            }

            context.getMatrices().pop();
        }
    }

    private boolean isTargetHudStyleSetting() {
        return setting.getNameKey().equals("setting.targethud.style.name");
    }

    public static Vector4f getRound(List<String> list, String text) {
        if (list.size() == 1) return new Vector4f(4);
        if (list.getLast().contains(text)) return new Vector4f(0, 4, 0, 4);
        if (list.getFirst().contains(text)) return new Vector4f(4, 0, 4, 0);
        return new Vector4f(0);
    }
}
