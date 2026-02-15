package padej.soup.implement.features.draggables;

import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.implement.features.draggables.watermark.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import padej.soup.implement.features.draggables.watermark.*;

import java.util.ArrayList;
import java.util.List;

public class Watermark extends AbstractDraggable {
    private final List<WatermarkComponent> components = new ArrayList<>();

    public Watermark() {
        super("Watermark", 10, 10, 92, 16, true);
        initializeComponents();
    }

    private void initializeComponents() {
        components.add(new ClientIconComponent());
        components.add(new ClientNameComponent());
        components.add(new RoleComponent());
        components.add(new UserComponent());
        components.add(new FPSComponent());
        components.add(new ServerIPComponent());
        components.add(new PingComponent());
        components.add(new MemoryComponent());
        components.add(new CPUComponent());
    }

    @Override
    public void tick() {
        for (WatermarkComponent component : components) {
            component.tick();
        }
    }

    @Override
    public void drawDraggable(DrawContext e) {
        MatrixStack matrix = e.getMatrices();
        FontRenderer font = Fonts.getSize(15, Fonts.Type.INTER_DEFAULT);

        List<WatermarkComponent> enabledComponents = getEnabledComponents();
        if (enabledComponents.isEmpty()) return;

        boolean isSplitStyle = padej.soup.implement.features.modules.hud.Watermark.getInstance().style.isSelected("Split");

        if (isSplitStyle) {
            drawSplitStyle(matrix, font, enabledComponents);
        } else {
            drawMonoStyle(matrix, font, enabledComponents);
        }
    }

    private void drawMonoStyle(MatrixStack matrix, FontRenderer font, List<WatermarkComponent> enabledComponents) {
        boolean hasIcon = enabledComponents.getFirst().getName().equals("Icon");
        float padding = 5;
        float iconGap = 4;
        float separatorSpacing = 10;
        float lineGap = 4;
        float lineHeight = 16;

        float maxWidth = 300;

        List<Float> componentWidths = new ArrayList<>();
        for (WatermarkComponent comp : enabledComponents) {
            componentWidths.add(comp.getSmoothedWidth(font, lineHeight));
        }

        float totalWidth = 0;
        for (int i = 0; i < enabledComponents.size(); i++) {
            boolean isIcon = (i == 0 && hasIcon);
            float componentWidth = componentWidths.get(i);

            if (isIcon) {
                totalWidth += lineHeight + iconGap;
            } else {
                totalWidth += componentWidth + padding * 2;
                if (i > (hasIcon ? 1 : 0)) {
                    totalWidth += separatorSpacing;
                }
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
            lines = balanceLines(enabledComponents, componentWidths, hasIcon, maxWidth, padding, separatorSpacing, iconGap, lineHeight);
        }

        float currentY = getY();
        float maxLineWidth = 0;

        for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
            List<Integer> line = lines.get(lineIndex);
            boolean isFirstLineFlag = lineIndex == 0;
            boolean hasIconInLine = isFirstLineFlag && hasIcon;

            float lineContentWidth = 0;
            int nonIconCount = 0;
            for (int idx : line) {
                if (idx == 0 && hasIconInLine) continue;
                lineContentWidth += componentWidths.get(idx);
                nonIconCount++;
            }
            if (nonIconCount > 1) {
                lineContentWidth += separatorSpacing * (nonIconCount - 1);
            }

            float iconX = getX();
            float iconWidth = hasIconInLine ? lineHeight : 0;
            float gapWidth = hasIconInLine ? iconGap : 0;
            float backgroundX = iconX + iconWidth + gapWidth;

            if (lineContentWidth > 0) {
                float actualWidth = lineContentWidth + padding * 2;

                if (padej.soup.implement.features.modules.hud.Watermark.getInstance().getShowBackground().isValue()) {
                    blur.render(ShapeProperties.create(matrix, backgroundX, currentY, actualWidth, lineHeight)
                            .round(3).softness(1).thickness(2)
                            .outlineColor(ColorUtil.getOutline())
                            .color(ColorUtil.getRect(0.7F))
                            .build());
                }

                maxLineWidth = Math.max(maxLineWidth, iconWidth + gapWidth + actualWidth);
            }

            float currentX = iconX;
            for (int i = 0; i < line.size(); i++) {
                int componentIndex = line.get(i);
                WatermarkComponent component = enabledComponents.get(componentIndex);

                if (i == 1 && hasIconInLine) {
                    currentX = backgroundX + padding;
                } else if (i == 0 && !hasIconInLine) {
                    currentX = backgroundX + padding;
                }

                component.render(matrix, currentX, currentY, lineHeight, font);
                currentX += componentWidths.get(componentIndex);

                boolean isIconInList = (i == 0 && hasIconInLine);
                if (!isIconInList && i < line.size() - 1) {
                    currentX += separatorSpacing;
                }
            }

            renderLineSeparators(matrix, line, enabledComponents, componentWidths, hasIconInLine, padding, separatorSpacing, currentY, lineHeight);

            currentY += lineHeight + lineGap;
        }

        int totalHeight = (int) (lines.size() * lineHeight + (lines.size() - 1) * lineGap);
        setWidth((int) maxLineWidth);
        setHeight(totalHeight);
    }

    private List<List<Integer>> balanceLines(List<WatermarkComponent> components, List<Float> widths,
                                            boolean hasIcon, float maxWidth, float padding,
                                            float separatorSpacing, float iconGap, float lineHeight) {
        List<List<Integer>> bestLines = null;
        float bestDifference = Float.MAX_VALUE;

        for (int numLines = 2; numLines <= components.size(); numLines++) {
            List<List<Integer>> lines = tryBalanceWithLines(components, widths, hasIcon, maxWidth,
                                                            padding, separatorSpacing, iconGap, lineHeight, numLines);

            if (lines == null) continue;

            float maxLineWidth = 0;
            float minLineWidth = Float.MAX_VALUE;

            for (List<Integer> line : lines) {
                float lineWidth = calculateLineWidth(line, widths, hasIcon, padding, separatorSpacing, iconGap, lineHeight);
                maxLineWidth = Math.max(maxLineWidth, lineWidth);
                minLineWidth = Math.min(minLineWidth, lineWidth);
            }

            float difference = maxLineWidth - minLineWidth;

            if (difference < bestDifference && maxLineWidth <= maxWidth) {
                bestLines = lines;
                break;
            }
        }

        return bestLines != null ? bestLines : createFallbackLines(components, widths, hasIcon, maxWidth,
                                                                   padding, separatorSpacing, iconGap, lineHeight);
    }

    private List<List<Integer>> tryBalanceWithLines(List<WatermarkComponent> components, List<Float> widths,
                                                    boolean hasIcon, float maxWidth, float padding,
                                                    float separatorSpacing, float iconGap,
                                                    float lineHeight, int targetLines) {
        List<List<Integer>> lines = new ArrayList<>();
        List<Integer> currentLine = new ArrayList<>();
        float currentLineWidth = 0;
        boolean isFirstLine = true;

        float totalWidth = 0;
        for (int i = 0; i < components.size(); i++) {
            totalWidth += getComponentFullWidth(i, widths.get(i), hasIcon, padding, iconGap, lineHeight,
                                               i > (hasIcon ? 1 : 0));
        }
        float targetWidthPerLine = totalWidth / targetLines;

        for (int i = 0; i < components.size(); i++) {
            boolean isIcon = (i == 0 && hasIcon);
            float componentWidth = widths.get(i);

            boolean needsSeparator = !currentLine.isEmpty() && !(currentLine.size() == 1 && isFirstLine && hasIcon);
            float widthNeeded = getComponentFullWidth(i, componentWidth, hasIcon, padding, iconGap, lineHeight, needsSeparator);

            boolean shouldWrap = !currentLine.isEmpty() && lines.size() < targetLines - 1 && Math.abs(currentLineWidth + widthNeeded - targetWidthPerLine) >
                    Math.abs(currentLineWidth - targetWidthPerLine);

            if (shouldWrap) {
                lines.add(new ArrayList<>(currentLine));
                currentLine.clear();
                currentLineWidth = 0;
                isFirstLine = false;
                widthNeeded = getComponentFullWidth(i, componentWidth, hasIcon, padding, iconGap, lineHeight, false);
            }

            currentLine.add(i);
            currentLineWidth += widthNeeded;
        }

        if (!currentLine.isEmpty()) {
            lines.add(currentLine);
        }

        return lines.size() == targetLines ? lines : null;
    }

    private float getComponentFullWidth(int index, float componentWidth, boolean hasIcon,
                                       float padding, float iconGap, float lineHeight, boolean needsSeparator) {
        boolean isIcon = (index == 0 && hasIcon);

        if (isIcon) {
            return lineHeight + iconGap;
        } else {
            float width = componentWidth + padding * 2;
            if (needsSeparator) {
                width += 10;
            }
            return width;
        }
    }

    private float calculateLineWidth(List<Integer> line, List<Float> widths, boolean hasIcon,
                                    float padding, float separatorSpacing, float iconGap, float lineHeight) {
        float width = 0;
        boolean isFirstLine = line.contains(0);
        boolean hasIconInLine = isFirstLine && hasIcon;

        for (int i = 0; i < line.size(); i++) {
            int idx = line.get(i);
            boolean isIcon = (idx == 0 && hasIconInLine);

            if (isIcon) {
                width += lineHeight + iconGap;
            } else {
                width += widths.get(idx) + padding * 2;
                if (i > (hasIconInLine ? 1 : 0)) {
                    width += separatorSpacing;
                }
            }
        }

        return width;
    }

    private List<List<Integer>> createFallbackLines(List<WatermarkComponent> components, List<Float> widths,
                                                    boolean hasIcon, float maxWidth, float padding,
                                                    float separatorSpacing, float iconGap, float lineHeight) {
        List<List<Integer>> lines = new ArrayList<>();
        List<Integer> currentLine = new ArrayList<>();
        float currentLineWidth = 0;
        boolean isFirstLine = true;

        for (int i = 0; i < components.size(); i++) {
            boolean isIcon = (i == 0 && hasIcon);
            float componentWidth = widths.get(i);

            boolean needsSeparator = !currentLine.isEmpty() && !(currentLine.size() == 1 && isFirstLine && hasIcon);
            float widthNeeded = getComponentFullWidth(i, componentWidth, hasIcon, padding, iconGap, lineHeight, needsSeparator);

            if (!currentLine.isEmpty() && currentLineWidth + widthNeeded > maxWidth) {
                lines.add(new ArrayList<>(currentLine));
                currentLine.clear();
                currentLineWidth = 0;
                isFirstLine = false;
                widthNeeded = getComponentFullWidth(i, componentWidth, hasIcon, padding, iconGap, lineHeight, false);
            }

            currentLine.add(i);
            currentLineWidth += widthNeeded;
        }

        if (!currentLine.isEmpty()) {
            lines.add(currentLine);
        }

        return lines;
    }

    private void renderLineSeparators(MatrixStack matrix, List<Integer> line, List<WatermarkComponent> allComponents,
                                      List<Float> componentWidths, boolean hasIcon, float padding,
                                      float separatorSpacing, float y, float lineHeight) {
        float iconX = getX();
        float iconGap = 4;
        float iconWidth = hasIcon ? lineHeight : 0;
        float gapWidth = hasIcon ? iconGap : 0;
        float backgroundX = iconX + iconWidth + gapWidth;
        float currentX = iconX;

        padej.soup.implement.features.modules.hud.Watermark watermark =
            padej.soup.implement.features.modules.hud.Watermark.getInstance();
        int separatorColor;

        if (!watermark.getColoredSeparators().isValue()) {
            separatorColor = ColorUtil.getOutline(0.75F, 0.5f);
        } else if (watermark.getSeparatorGradient().isValue()) {
            separatorColor = ColorUtil.fade(8);
        } else {
            separatorColor = ColorUtil.getClientColor();
        }

        for (int i = 0; i < line.size() - 1; i++) {
            int componentIndex = line.get(i);

            if (i == 0 && hasIcon) {
                currentX += componentWidths.get(componentIndex);
                continue;
            }

            if (i == 1 && hasIcon) {
                currentX = backgroundX + padding;
            } else if (i == 0) {
                currentX = backgroundX + padding;
            }

            float width = componentWidths.get(componentIndex);
            currentX += width;

            float separatorX = currentX + separatorSpacing / 2f;
            rectangle.render(ShapeProperties.create(matrix, separatorX, y + 4, 0.5F, lineHeight - 8)
                    .color(separatorColor)
                    .build());

            currentX += separatorSpacing;
        }
    }

    private void drawSplitStyle(MatrixStack matrix, FontRenderer font, List<WatermarkComponent> enabledComponents) {
        float padding = 5;
        float componentGap = 4;
        float lineGap = 4;
        float lineHeight = 16;

        float maxWidth = 300;

        List<Float> componentWidths = new ArrayList<>();
        for (WatermarkComponent comp : enabledComponents) {
            componentWidths.add(comp.getSmoothedWidth(font, lineHeight));
        }

        float totalWidth = 0;
        for (int i = 0; i < enabledComponents.size(); i++) {
            float componentWidth = componentWidths.get(i);
            boolean isIcon = enabledComponents.get(i).getName().equals("Icon");
            float fullWidth = isIcon ? componentWidth : componentWidth + padding * 2;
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
                WatermarkComponent component = enabledComponents.get(componentIndex);
                float componentWidth = componentWidths.get(componentIndex);

                if (!component.getName().equals("Icon")) {
                    if (padej.soup.implement.features.modules.hud.Watermark.getInstance().getShowBackground().isValue()) {
                        blur.render(ShapeProperties.create(matrix, currentX, currentY, componentWidth + padding * 2, lineHeight)
                                .round(3).softness(1).thickness(2)
                                .outlineColor(ColorUtil.getOutline())
                                .color(ColorUtil.getRect(0.7F))
                                .build());
                    }
                }

                float renderX = component.getName().equals("Icon") ? currentX : currentX + padding;
                component.render(matrix, renderX, currentY, lineHeight, font);

                float fullComponentWidth = component.getName().equals("Icon") ? componentWidth : componentWidth + padding * 2;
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

    private List<List<Integer>> balanceSplitLines(List<WatermarkComponent> components, List<Float> widths,
                                                  float maxWidth, float padding, float componentGap) {
        List<List<Integer>> bestLines = null;
        float bestDifference = Float.MAX_VALUE;

        for (int numLines = 2; numLines <= components.size(); numLines++) {
            List<List<Integer>> lines = tryBalanceSplitLines(components, widths, maxWidth, padding, componentGap, numLines);

            if (lines == null) continue;

            float maxLineWidth = 0;
            float minLineWidth = Float.MAX_VALUE;

            for (List<Integer> line : lines) {
                float lineWidth = calculateSplitLineWidth(line, widths, components, padding, componentGap);
                maxLineWidth = Math.max(maxLineWidth, lineWidth);
                minLineWidth = Math.min(minLineWidth, lineWidth);
            }

            float difference = maxLineWidth - minLineWidth;

            if (difference < bestDifference && maxLineWidth <= maxWidth) {
                bestLines = lines;
                break;
            }
        }

        return bestLines != null ? bestLines : createFallbackSplitLines(components, widths, maxWidth, padding, componentGap);
    }

    private List<List<Integer>> tryBalanceSplitLines(List<WatermarkComponent> components, List<Float> widths,
                                                     float maxWidth, float padding, float componentGap, int targetLines) {
        List<List<Integer>> lines = new ArrayList<>();
        List<Integer> currentLine = new ArrayList<>();
        float currentLineWidth = 0;

        float totalWidth = 0;
        for (int i = 0; i < components.size(); i++) {
            boolean isIcon = components.get(i).getName().equals("Icon");
            float fullWidth = isIcon ? widths.get(i) : widths.get(i) + padding * 2;
            totalWidth += fullWidth;
            if (i > 0) totalWidth += componentGap;
        }
        float targetWidthPerLine = totalWidth / targetLines;

        for (int i = 0; i < components.size(); i++) {
            boolean isIcon = components.get(i).getName().equals("Icon");
            float fullWidth = isIcon ? widths.get(i) : widths.get(i) + padding * 2;
            float widthToAdd = fullWidth + (currentLine.isEmpty() ? 0 : componentGap);

            boolean shouldWrap = !currentLine.isEmpty() &&
                               lines.size() < targetLines - 1 &&
                               Math.abs((currentLineWidth + widthToAdd) - targetWidthPerLine) >
                               Math.abs(currentLineWidth - targetWidthPerLine);

            if (shouldWrap) {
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

        return lines.size() == targetLines ? lines : null;
    }

    private float calculateSplitLineWidth(List<Integer> line, List<Float> widths,
                                         List<WatermarkComponent> components, float padding, float componentGap) {
        float width = 0;
        for (int i = 0; i < line.size(); i++) {
            int idx = line.get(i);
            boolean isIcon = components.get(idx).getName().equals("Icon");
            float fullWidth = isIcon ? widths.get(idx) : widths.get(idx) + padding * 2;
            width += fullWidth;
            if (i > 0) width += componentGap;
        }
        return width;
    }

    private List<List<Integer>> createFallbackSplitLines(List<WatermarkComponent> components, List<Float> widths,
                                                         float maxWidth, float padding, float componentGap) {
        List<List<Integer>> lines = new ArrayList<>();
        List<Integer> currentLine = new ArrayList<>();
        float currentLineWidth = 0;

        for (int i = 0; i < components.size(); i++) {
            boolean isIcon = components.get(i).getName().equals("Icon");
            float fullWidth = isIcon ? widths.get(i) : widths.get(i) + padding * 2;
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

    private List<WatermarkComponent> getEnabledComponents() {
        List<WatermarkComponent> enabled = new ArrayList<>();
        for (WatermarkComponent component : components) {
            if (isComponentEnabled(component.getName())) {
                enabled.add(component);
            }
        }
        return enabled;
    }

    private boolean isComponentEnabled(String componentName) {
        return padej.soup.implement.features.modules.hud.Watermark.getInstance().watermarkComponents.isSelected(componentName);
    }
}
