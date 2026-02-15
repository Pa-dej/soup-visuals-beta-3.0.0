package padej.soup.implement.events.item;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.event.events.Event;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class HandScaleEvent implements Event {
    final MatrixStack matrices;

    final ItemStack stack;

    final Hand hand;

    @Setter
    float scale = 1.0f;

    public HandScaleEvent(MatrixStack matrices, ItemStack stack, Hand hand) {
        this.matrices = matrices;
        this.stack = stack;
        this.hand = hand;
    }
}
