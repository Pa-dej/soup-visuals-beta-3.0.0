package padej.soup.implement.features.draggables.watermark;

import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.math.MatrixStack;

public class PingComponent implements WatermarkComponent, QuickImports {
    private int ping = 0;
    private float smoothedWidth = 0;

    @Override
    public void tick() {
        if (mc.player != null && mc.getNetworkHandler() != null) {
            ClientPlayNetworkHandler networkHandler = mc.getNetworkHandler();
            PlayerListEntry playerEntry = networkHandler.getPlayerListEntry(mc.player.getUuid());
            if (playerEntry != null) {
                ping = playerEntry.getLatency();
            }
        }
    }

    @Override
    public float render(MatrixStack matrix, float x, float y, float height, FontRenderer font) {
        String pingText = ping + " ms";
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        float yIconOffset = 4;
        float xIconOffset = -1;

        if (shouldShowIcons()) {
            image.setTexture("textures/ping.png")
                    .render(ShapeProperties.create(matrix, x + xIconOffset, y + yIconOffset, iconSize, iconSize)
                            .color(getIconColor())
                            .build());
        }

        font.drawString(matrix, pingText, x + iconOffset, y + 6.5F, ColorUtil.getText());

        return iconOffset + font.getStringWidth(pingText);
    }

    @Override
    public float getWidth(FontRenderer font, float height) {
        int digitCount = String.valueOf(ping).length();
        String widestPing = "8".repeat(digitCount) + " ms";

        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        return iconOffset + font.getStringWidth(widestPing);
    }

    @Override
    public float getSmoothedWidth(FontRenderer font, float height) {
        return getWidth(font, height);
    }

    @Override
    public String getName() {
        return "Ping";
    }

    @Override
    public boolean hasSeparator() {
        return false;
    }
}
