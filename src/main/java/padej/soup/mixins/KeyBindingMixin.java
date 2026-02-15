package padej.soup.mixins;

import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyBinding.class)
public class KeyBindingMixin {

    @Shadow
    private InputUtil.Key boundKey;

    @Inject(method = "getBoundKeyLocalizedText", at = @At("HEAD"), cancellable = true)
    private void onGetBoundKeyLocalizedText(CallbackInfoReturnable<net.minecraft.text.Text> cir) {
        cir.setReturnValue(this.boundKey.getLocalizedText());
    }
}
