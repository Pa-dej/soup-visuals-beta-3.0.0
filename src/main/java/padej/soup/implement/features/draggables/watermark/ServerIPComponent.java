package padej.soup.implement.features.draggables.watermark;

import padej.soup.api.system.font.FontRenderer;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.util.math.MatrixStack;

public class ServerIPComponent implements WatermarkComponent, QuickImports {

    @Override
    public float render(MatrixStack matrix, float x, float y, float height, FontRenderer font) {
        String serverIP = getServerIP();
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        float yIconOffset = 4;
        float xIconOffset = -1;

        if (shouldShowIcons()) {
            image.setTexture("textures/server.png")
                    .render(ShapeProperties.create(matrix, x + xIconOffset, y + yIconOffset, iconSize, iconSize)
                            .color(getIconColor())
                            .build());
        }

        font.drawString(matrix, serverIP, x + iconOffset, y + 6.5F, ColorUtil.getText());

        return iconOffset + font.getStringWidth(serverIP);
    }

    @Override
    public float getWidth(FontRenderer font, float height) {
        String serverIP = getServerIP();
        float iconSize = 8;
        float iconOffset = shouldShowIcons() ? iconSize + 2 : 0;
        return iconOffset + font.getStringWidth(serverIP);
    }

    @Override
    public String getName() {
        return "Server IP";
    }

    @Override
    public boolean hasSeparator() {
        return false;
    }

    private String getServerIP() {
        if (mc.getCurrentServerEntry() != null) {
            ServerInfo serverInfo = mc.getCurrentServerEntry();
            return serverInfo.address;
        }
        return "Singleplayer";
    }
}
