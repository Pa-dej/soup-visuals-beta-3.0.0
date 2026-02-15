package padej.soup.mixins;

import padej.soup.core.server.ServerConfigManager;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiplayerScreen.class)
public class MultiplayerScreenMixin {

    @Inject(
            method = "connect(Lnet/minecraft/client/network/ServerInfo;)V",
            at = @At("HEAD")
    )
    private void connectHook(CallbackInfo ci) {
        ServerConfigManager.refreshAll();
    }

}
