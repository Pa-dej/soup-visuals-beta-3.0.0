package padej.soup.implement.features.draggables.watermark;

import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import net.minecraft.client.util.math.MatrixStack;

import java.lang.management.ManagementFactory;
import com.sun.management.OperatingSystemMXBean;

public class CPUComponent implements WatermarkComponent, QuickImports {
    private double cpuLoad = 0.0;
    private int tickCounter = 0;
    private float smoothedWidth = 0;

    @Override
    public void tick() {
        tickCounter++;
        if (tickCounter >= 20) {
            tickCounter = 0;
            OperatingSystemMXBean osBean = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
            cpuLoad = osBean.getProcessCpuLoad() * 100.0;

            if (cpuLoad < 0) {
                cpuLoad = 0;
            }
        }
    }

    @Override
    public float render(MatrixStack matrix, float x, float y, float height, FontRenderer font) {
        String cpuText = String.format("%.1f%%", cpuLoad);
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        float yIconOffset = 4;
        float xIconOffset = -1;

        if (shouldShowIcons()) {
            image.setTexture("textures/cpu.png")
                    .render(ShapeProperties.create(matrix, x + xIconOffset, y + yIconOffset, iconSize, iconSize)
                            .color(getIconColor())
                            .build());
        }

        font.drawString(matrix, cpuText, x + iconOffset, y + 6.5F, ColorUtil.getText());

        return iconOffset + font.getStringWidth(cpuText);
    }

    @Override
    public float getWidth(FontRenderer font, float height) {

        int wholeDigits = ((int) cpuLoad == 0) ? 1 : (int) Math.log10(Math.max(1, (int) cpuLoad)) + 1;
        String widestCpu = "8".repeat(wholeDigits) + ".8%";

        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        return iconOffset + font.getStringWidth(widestCpu);
    }

    @Override
    public float getSmoothedWidth(FontRenderer font, float height) {
        return getWidth(font, height);
    }

    @Override
    public String getName() {
        return "CPU";
    }

    @Override
    public boolean hasSeparator() {
        return false;
    }
}
