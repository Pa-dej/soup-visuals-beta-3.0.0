package padej.soup.implement.events.render;

import padej.soup.api.event.events.Event;
import net.minecraft.client.render.LightmapTextureManager;

public record LightmapUpdateEvent(LightmapTextureManager lightmapTextureManager) implements Event {

}
