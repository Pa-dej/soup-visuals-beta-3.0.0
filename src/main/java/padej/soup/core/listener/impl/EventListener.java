package padej.soup.core.listener.impl;

import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.draggable.AbstractDraggable;
import padej.soup.base.util.world.ServerUtil;
import padej.soup.core.Main;
import padej.soup.core.listener.Listener;
import padej.soup.implement.events.packet.PacketEvent;
import padej.soup.implement.events.player.TickEvent;

public class EventListener implements Listener {
    public static boolean serverSprint;
    public static int selectedSlot;

    @EventHandler
    public void onTick(TickEvent e) {
        ServerUtil.tick();
        Main.getInstance().getDraggableRepository().draggable().forEach(AbstractDraggable::tick);
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        // Packet handling removed
        ServerUtil.packet(e);
        Main.getInstance().getDraggableRepository().draggable().forEach(drag -> drag.packet(e));
    }
}
