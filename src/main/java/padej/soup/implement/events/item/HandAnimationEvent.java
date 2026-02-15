package padej.soup.implement.events.item;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.event.events.callables.EventCancellable;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;

@FieldDefaults(level = AccessLevel.PRIVATE)
@AllArgsConstructor
@Getter
@Setter
public class HandAnimationEvent extends EventCancellable {
    MatrixStack matrices;

    Hand hand;

    float swingProgress;
}
