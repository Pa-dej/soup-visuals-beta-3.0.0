package padej.soup.mixins;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.network.ClientLoginNetworkHandler;
import net.minecraft.network.ClientConnection;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents connection to multiplayer servers.
 * Server configuration code has been removed from this client.
 */
@Mixin(ClientLoginNetworkHandler.class)
public class ClientConnectionKickMixin {

    @Shadow
    @Final
    private ClientConnection connection;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onInit(ClientConnection connection, MinecraftClient client, CallbackInfo ci) {
        // Disconnect immediately after login handler is created
        connection.disconnect(Text.literal("Server configurations not found"));
        
        client.execute(() -> {
            client.setScreen(new DisconnectedScreen(
                new MultiplayerScreen(new TitleScreen()),
                Text.literal("Connection Rejected"),
                Text.literal("Server configurations not found")
            ));
        });
    }
}
