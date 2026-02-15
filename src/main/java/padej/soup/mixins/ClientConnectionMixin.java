package padej.soup.mixins;

import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.network.ClientConnection;

/**
 * Packet handling mixin removed.
 * This client does not contain packet manipulation code.
 */
@Mixin(ClientConnection.class)
public abstract class ClientConnectionMixin {
    // Packet interception code removed
}
