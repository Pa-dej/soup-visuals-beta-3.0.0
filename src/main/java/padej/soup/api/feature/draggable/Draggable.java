package padej.soup.api.feature.draggable;

import net.minecraft.client.gui.DrawContext;
import padej.soup.implement.events.container.SetScreenEvent;
import padej.soup.implement.events.packet.PacketEvent;

public interface Draggable {
    boolean visible();

    void tick();

    void render(DrawContext context, int mouseX, int mouseY, float delta);

    void packet(PacketEvent e);

    void setScreen(SetScreenEvent screen);

    boolean mouseClicked(double mouseX, double mouseY, int button);

    boolean mouseReleased(double mouseX, double mouseY, int button);
}
