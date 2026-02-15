package padej.soup.implement.features.draggables;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.scoreboard.*;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class ScoreBoard extends AbstractDraggable {
    private List<ScoreboardEntry> scoreboardEntries = new ArrayList<>();
    private ScoreboardObjective objective;

    public ScoreBoard() {
        super("ScoreBoard", 10, 100, 100, 120,true);
    }

    @Override
    public boolean visible() {
        return !scoreboardEntries.isEmpty();
    }

    @Override
    public void tick() {
        objective = Objects.requireNonNull(mc.world).getScoreboard().getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        scoreboardEntries = mc.world.getScoreboard().getScoreboardEntries(objective).stream().sorted(Comparator.comparing(ScoreboardEntry::value).reversed().thenComparing(ScoreboardEntry::owner, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    @Override
    public void drawDraggable(DrawContext context) {
        MatrixStack matrix = context.getMatrices();
        FontRenderer font = Fonts.getSize(16);
        MutableText text = Text.empty();
        Text mainText = objective != null ? objective.getDisplayName() : Text.empty();

        scoreboardEntries.forEach(entry -> text.append(Team.decorateName(Objects.requireNonNull(mc.world).getScoreboard().getScoreHolderTeam(entry.owner()), entry.name())).append("\n"));

        padej.soup.implement.features.modules.hud.ScoreBoard scoreboardModule =
            padej.soup.implement.features.modules.hud.ScoreBoard.getInstance();

        float headerHeight = 14;
        int padding = 3;
        boolean showHeader = scoreboardModule.getShowHeader().isValue();
        boolean darkenHeader = scoreboardModule.getDarkenHeader().isValue();

        int width = (int) Math.max(font.getStringWidth(text) + padding * 2 + 1, 100);
        float contentHeight = font.getStringHeight(text) / 2.16F + padding;
        float totalHeight = showHeader ? (headerHeight + contentHeight) : contentHeight;

        if (showHeader) {
            int headerColor = darkenHeader ? ColorUtil.getRectDarker(0.9F) : ColorUtil.getRect(0.7F);
            blur.render(ShapeProperties.create(matrix, getX(), getY(), getWidth(), headerHeight)
                    .round(4,0,4,0).thickness(2).softness(1).outlineColor(ColorUtil.getOutline()).color(headerColor).build());
            blur.render(ShapeProperties.create(matrix, getX(), getY() + headerHeight, getWidth(), contentHeight)
                    .quality(40).round(0,4,0,4).thickness(2).softness(1).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());

            font.drawText(matrix, mainText, (int) (getX() + (getWidth() - font.getStringWidth(mainText)) / 2), getY() + padding + 1.5F);
        } else {
            blur.render(ShapeProperties.create(matrix, getX(), getY(), getWidth(), contentHeight)
                    .quality(40).round(4).thickness(2).softness(1).outlineColor(ColorUtil.getOutline()).color(ColorUtil.getRect(0.7F)).build());
        }

        int offsetText = showHeader ? (int) (headerHeight + padding) : padding;
        font.drawText(matrix, text, getX() + padding, getY() + offsetText);

        if (getX() > mc.getWindow().getScaledWidth() / 2) setX(getX() + getWidth() - width);
        setWidth(width);
        setHeight((int) totalHeight);
    }
}
