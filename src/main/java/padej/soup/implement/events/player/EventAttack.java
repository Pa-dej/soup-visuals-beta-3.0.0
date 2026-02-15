package padej.soup.implement.events.player;

import lombok.Getter;
import padej.soup.api.event.events.Event;
import padej.soup.api.event.events.callables.EventCancellable;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

@Getter
public class EventAttack extends EventCancellable implements Event {
    private final Entity target;
    private final boolean pre;
    private final Vec3d hitPos;

    public EventAttack(Entity target, boolean pre, Vec3d hitPos) {
        this.target = target;
        this.pre = pre;
        this.hitPos = hitPos;
    }
}
