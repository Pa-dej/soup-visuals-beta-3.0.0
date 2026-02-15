package padej.soup.implement.features.draggables;

import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.entity.PlayerIntersectionUtil;
import padej.soup.implement.features.draggables.playerinfo.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import padej.soup.base.util.math.MathUtil;
import padej.soup.implement.features.draggables.playerinfo.BPSComponent;
import padej.soup.implement.features.draggables.playerinfo.PlayerInfoComponent;
import padej.soup.implement.features.draggables.playerinfo.TPSComponent;
import padej.soup.implement.features.draggables.playerinfo.XYZComponent;

import java.util.ArrayList;
import java.util.List;

import static padej.soup.api.system.animation.Direction.BACKWARDS;
import static padej.soup.api.system.animation.Direction.FORWARDS;

public class PlayerInfo extends AbstractDraggable {
    private final List<PlayerInfoComponent> components = new ArrayList<>();

    private final Animation chatHideAnimation = new DecelerateAnimation()
            .setMs(250)
            .setValue(1.0);

    public PlayerInfo() {
        super("PlayerInfo", 3, 0, 92, 16, false);
        initializeComponents();
    }

    private void initializeComponents() {
        components.add(new BPSComponent());
        components.add(new TPSComponent());
        components.add(new XYZComponent());
    }

    @Override
    public void tick() {
        for (PlayerInfoComponent component : components) {
            component.tick();
        }
    }

    @Override
    public void drawDraggable(DrawContext e) {
        MatrixStack matrix = e.getMatrices();
        FontRenderer font = Fonts.getSize(15, Fonts.Type.INTER_DEFAULT);

        List<PlayerInfoComponent> enabledComponents = getEnabledComponents();
        if (enabledComponents.isEmpty()) return;

        padej.soup.implement.features.modules.hud.PlayerInfo playerInfo =
            padej.soup.implement.features.modules.hud.PlayerInfo.getInstance();

        boolean isVertical = playerInfo.position.isSelected("Vertical");
        boolean isChatOpen = PlayerIntersectionUtil.isChat(mc.currentScreen);

        int offset = isChatOpen ? -13 : 0;

        if (isVertical) {
            chatHideAnimation.setDirection(isChatOpen ? BACKWARDS : FORWARDS);

            float alpha = chatHideAnimation.getOutput().floatValue();

            if (alpha < 0.01f) {
                return;
            }

            float lineHeight = 16;
            boolean isSplitStyle = playerInfo.style.isSelected("Split");
            boolean hasBackground = playerInfo.getShowBackground().isValue();

            float lineGap = (hasBackground && !isSplitStyle) ? -6 : 2;

            int totalHeight = (int) (enabledComponents.size() * lineHeight + (enabledComponents.size() - 1) * lineGap);
            setY(window.getScaledHeight() + offset - totalHeight - 5);

            MathUtil.setAlpha(alpha, () -> {
                drawVerticalStyle(matrix, font, enabledComponents);
            });
        } else {
            setY(window.getScaledHeight() + offset - 24);
            boolean isSplitStyle = playerInfo.style.isSelected("Split");
            if (isSplitStyle) {
                drawSplitStyle(matrix, font, enabledComponents);
            } else {
                drawMonoStyle(matrix, font, enabledComponents);
            }
        }
    }

    private void drawMonoStyle(MatrixStack matrix, FontRenderer font, List<PlayerInfoComponent> enabledComponents) {
        float padding = 5;
        float separatorSpacing = 10;
        float lineGap = 4;
        float lineHeight = 16;

        float maxWidth = 300;

        List<Float> componentWidths = new ArrayList<>();
        for (PlayerInfoComponent comp : enabledComponents) {
            componentWidths.add(comp.getSmoothedWidth(font, lineHeight));
        }

        float totalWidth = 0;
        for (int i = 0; i < enabledComponents.size(); i++) {
            float componentWidth = componentWidths.get(i);
            totalWidth += componentWidth + padding * 2;
            if (i > 0) {
                totalWidth += separatorSpacing;
            }
        }

        List<List<Integer>> lines;
        if (totalWidth <= maxWidth) {
            lines = new ArrayList<>();
            List<Integer> singleLine = new ArrayList<>();
            for (int i = 0; i < enabledComponents.size(); i++) {
                singleLine.add(i);
            }
            lines.add(singleLine);
        } else {
            lines = balanceLines(enabledComponents, componentWidths, maxWidth, padding, separatorSpacing, lineHeight);
        }

        float currentY = getY();
        float maxLineWidth = 0;

        for (List<Integer> line : lines) {
            float lineContentWidth = 0;
            for (int idx : line) {
                lineContentWidth += componentWidths.get(idx);
            }
            if (line.size() > 1) {
                lineContentWidth += separatorSpacing * (line.size() - 1);
            }

            float backgroundX = getX();

            if (lineContentWidth > 0) {
                float actualWidth = lineContentWidth + padding * 2;

                if (padej.soup.implement.features.modules.hud.PlayerInfo.getInstance().getShowBackground().isValue()) {
                    blur.render(ShapeProperties.create(matrix, backgroundX, currentY, actualWidth, lineHeight)
                            .round(3).softness(1).thickness(2)
                            .outlineColor(ColorUtil.getOutline())
                            .color(ColorUtil.getRect(0.7F))
                            .build());
                }

                maxLineWidth = Math.max(maxLineWidth, actualWidth);
            }

            float currentX = backgroundX + padding;
            for (int i = 0; i < line.size(); i++) {
                int componentIndex = line.get(i);
                PlayerInfoComponent component = enabledComponents.get(componentIndex);

                component.render(matrix, currentX, currentY, lineHeight, font);
                currentX += componentWidths.get(componentIndex);

                if (i < line.size() - 1) {
                    currentX += separatorSpacing;
                }
            }

            renderLineSeparators(matrix, line, enabledComponents, componentWidths, padding, separatorSpacing, currentY, lineHeight);

            currentY += lineHeight + lineGap;
        }

        int totalHeight = (int) (lines.size() * lineHeight + (lines.size() - 1) * lineGap);
        setWidth((int) maxLineWidth);
        setHeight(totalHeight);
    }

    private List<List<Integer>> balanceLines(List<PlayerInfoComponent> components, List<Float> widths,
                                            float maxWidth, float padding, float separatorSpacing, float lineHeight) {
        List<List<Integer>> lines = new ArrayList<>();
        List<Integer> currentLine = new ArrayList<>();
        float currentLineWidth = 0;

        for (int i = 0; i < components.size(); i++) {
            float componentWidth = widths.get(i);

            boolean needsSeparator = !currentLine.isEmpty();
            float widthNeeded = componentWidth + padding * 2;
            if (needsSeparator) {
                widthNeeded += separatorSpacing;
            }

            if (!currentLine.isEmpty() && currentLineWidth + widthNeeded > maxWidth) {
                lines.add(new ArrayList<>(currentLine));
                currentLine.clear();
                currentLineWidth = 0;
                widthNeeded = componentWidth + padding * 2;
            }

            currentLine.add(i);
            currentLineWidth += widthNeeded;
        }

        if (!currentLine.isEmpty()) {
            lines.add(currentLine);
        }

        return lines;
    }

    private void renderLineSeparators(MatrixStack matrix, List<Integer> line, List<PlayerInfoComponent> allComponents,
                                      List<Float> componentWidths, float padding, float separatorSpacing,
                                      float y, float lineHeight) {
        float backgroundX = getX();
        float currentX = backgroundX + padding;

        padej.soup.implement.features.modules.hud.PlayerInfo playerInfo =
            padej.soup.implement.features.modules.hud.PlayerInfo.getInstance();
        int separatorColor;

        if (!playerInfo.getColoredSeparators().isValue()) {
            separatorColor = ColorUtil.getOutline(0.75F, 0.5f);
        } else if (playerInfo.getSeparatorGradient().isValue()) {
            separatorColor = ColorUtil.fade(8);
        } else {
            separatorColor = ColorUtil.getClientColor();
        }

        for (int i = 0; i < line.size() - 1; i++) {
            int componentIndex = line.get(i);
            float width = componentWidths.get(componentIndex);
            currentX += width;

            float separatorX = currentX + separatorSpacing / 2f;
            rectangle.render(ShapeProperties.create(matrix, separatorX, y + 4, 0.5F, lineHeight - 8)
                    .color(separatorColor)
                    .build());

            currentX += separatorSpacing;
        }
    }

    private void drawSplitStyle(MatrixStack matrix, FontRenderer font, List<PlayerInfoComponent> enabledComponents) {
        float padding = 5;
        float componentGap = 4;
        float lineGap = 4;
        float lineHeight = 16;

        float maxWidth = 300;

        List<Float> componentWidths = new ArrayList<>();
        for (PlayerInfoComponent comp : enabledComponents) {
            componentWidths.add(comp.getSmoothedWidth(font, lineHeight));
        }

        float totalWidth = 0;
        for (int i = 0; i < enabledComponents.size(); i++) {
            float componentWidth = componentWidths.get(i);
            float fullWidth = componentWidth + padding * 2;
            totalWidth += fullWidth;
            if (i > 0) {
                totalWidth += componentGap;
            }
        }

        List<List<Integer>> lines;
        if (totalWidth <= maxWidth) {
            lines = new ArrayList<>();
            List<Integer> singleLine = new ArrayList<>();
            for (int i = 0; i < enabledComponents.size(); i++) {
                singleLine.add(i);
            }
            lines.add(singleLine);
        } else {
            lines = balanceSplitLines(enabledComponents, componentWidths, maxWidth, padding, componentGap);
        }

        float currentY = getY();
        float maxLineWidth = 0;

        for (List<Integer> line : lines) {
            float currentX = getX();
            float lineWidth = 0;

            for (int i = 0; i < line.size(); i++) {
                int componentIndex = line.get(i);
                PlayerInfoComponent component = enabledComponents.get(componentIndex);
                float componentWidth = componentWidths.get(componentIndex);

                if (padej.soup.implement.features.modules.hud.PlayerInfo.getInstance().getShowBackground().isValue()) {
                    blur.render(ShapeProperties.create(matrix, currentX, currentY, componentWidth + padding * 2, lineHeight)
                            .round(3).softness(1).thickness(2)
                            .outlineColor(ColorUtil.getOutline())
                            .color(ColorUtil.getRect(0.7F))
                            .build());
                }

                float renderX = currentX + padding;
                component.render(matrix, renderX, currentY, lineHeight, font);

                float fullComponentWidth = componentWidth + padding * 2;
                currentX += fullComponentWidth;
                lineWidth += fullComponentWidth;

                if (i < line.size() - 1) {
                    currentX += componentGap;
                    lineWidth += componentGap;
                }
            }

            maxLineWidth = Math.max(maxLineWidth, lineWidth);
            currentY += lineHeight + lineGap;
        }

        int totalHeight = (int) (lines.size() * lineHeight + (lines.size() - 1) * lineGap);
        setWidth((int) maxLineWidth);
        setHeight(totalHeight);
    }

    private List<List<Integer>> balanceSplitLines(List<PlayerInfoComponent> components, List<Float> widths,
                                                  float maxWidth, float padding, float componentGap) {
        List<List<Integer>> lines = new ArrayList<>();
        List<Integer> currentLine = new ArrayList<>();
        float currentLineWidth = 0;

        for (int i = 0; i < components.size(); i++) {
            float fullWidth = widths.get(i) + padding * 2;
            float widthToAdd = fullWidth + (currentLine.isEmpty() ? 0 : componentGap);

            if (!currentLine.isEmpty() && (currentLineWidth + widthToAdd) > maxWidth) {
                lines.add(new ArrayList<>(currentLine));
                currentLine.clear();
                currentLineWidth = 0;
                widthToAdd = fullWidth;
            }

            currentLine.add(i);
            currentLineWidth += widthToAdd;
        }

        if (!currentLine.isEmpty()) {
            lines.add(currentLine);
        }

        return lines;
    }

    private List<PlayerInfoComponent> getEnabledComponents() {
        List<PlayerInfoComponent> enabled = new ArrayList<>();
        for (PlayerInfoComponent component : components) {
            if (isComponentEnabled(component.getName())) {
                enabled.add(component);
            }
        }
        return enabled;
    }

    private boolean isComponentEnabled(String componentName) {
        return padej.soup.implement.features.modules.hud.PlayerInfo.getInstance().playerInfoComponents.isSelected(componentName);
    }

    private void drawVerticalStyle(MatrixStack matrix, FontRenderer font, List<PlayerInfoComponent> enabledComponents) {
        float padding = 5;
        float lineHeight = 16;

        padej.soup.implement.features.modules.hud.PlayerInfo playerInfo =
            padej.soup.implement.features.modules.hud.PlayerInfo.getInstance();
        boolean isSplitStyle = playerInfo.style.isSelected("Split");
        boolean hasBackground = playerInfo.getShowBackground().isValue();

        float lineGap = (hasBackground && !isSplitStyle) ? -6 : 2;

        List<Float> componentWidths = new ArrayList<>();
        for (PlayerInfoComponent comp : enabledComponents) {
            componentWidths.add(comp.getSmoothedWidth(font, lineHeight));
        }

        float maxComponentWidth = 0;
        for (float width : componentWidths) {
            maxComponentWidth = Math.max(maxComponentWidth, width);
        }

        float currentY = getY();
        float maxWidth = 0;

        for (int i = 0; i < enabledComponents.size(); i++) {
            PlayerInfoComponent component = enabledComponents.get(i);
            float componentWidth = componentWidths.get(i);
            float backgroundX = getX();

            if (isSplitStyle) {
                if (playerInfo.getShowBackground().isValue()) {
                    blur.render(ShapeProperties.create(matrix, backgroundX, currentY, componentWidth + padding * 2, lineHeight)
                            .round(3).softness(1).thickness(2)
                            .outlineColor(ColorUtil.getOutline())
                            .color(ColorUtil.getRect(0.7F))
                            .build());
                }
                maxWidth = Math.max(maxWidth, componentWidth + padding * 2);
            } else {
                if (i == 0 && playerInfo.getShowBackground().isValue()) {
                    float totalHeight = enabledComponents.size() * lineHeight + (enabledComponents.size() - 1) * lineGap;
                    blur.render(ShapeProperties.create(matrix, backgroundX, currentY, maxComponentWidth + padding * 2, totalHeight)
                            .round(3).softness(1).thickness(2)
                            .outlineColor(ColorUtil.getOutline())
                            .color(ColorUtil.getRect(0.7F))
                            .build());
                }
                maxWidth = maxComponentWidth + padding * 2;
            }

            float renderX = backgroundX + padding;
            component.render(matrix, renderX, currentY, lineHeight, font);

            currentY += lineHeight + lineGap;
        }

        int totalHeight = (int) (enabledComponents.size() * lineHeight + (enabledComponents.size() - 1) * lineGap);
        setWidth((int) maxWidth);
        setHeight(totalHeight);
    }
}
