package padej.soup.mixins;

import padej.soup.api.event.EventManager;
import padej.soup.implement.events.item.SwingDurationEvent;
import padej.soup.implement.events.player.JumpEvent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffectUtil;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntity.class, priority = 999)
public abstract class LivingEntityMixin {

    @Shadow
    public abstract boolean hasStatusEffect(RegistryEntry<StatusEffect> effect);

    @Shadow
    @Nullable
    public abstract StatusEffectInstance getStatusEffect(RegistryEntry<StatusEffect> effect);

    @Unique
    private final MinecraftClient client = MinecraftClient.getInstance();

    @Inject(method = "jump", at = @At("HEAD"), cancellable = true, require = 0)
    private void jump(CallbackInfo info) {
        if ((Object) this instanceof ClientPlayerEntity player) {
            JumpEvent event = new JumpEvent(player);
            EventManager.callEvent(event);
            if (event.isCancelled()) info.cancel();
        }
    }

    @Inject(method = "getHandSwingDuration", at = @At("HEAD"), cancellable = true, require = 0)
    private void onGetHandSwingDuration(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this != client.player) {
            return;
        }

        SwingDurationEvent event = new SwingDurationEvent();
        EventManager.callEvent(event);

        if (event.isCancelled()) {
            float animation = event.getAnimation();

            if (StatusEffectUtil.hasHaste(client.player)) {
                animation *= (6 - (1 + StatusEffectUtil.getHasteAmplifier(client.player)));
            } else if (hasStatusEffect(StatusEffects.MINING_FATIGUE)) {
                StatusEffectInstance effect = getStatusEffect(StatusEffects.MINING_FATIGUE);
                animation *= (6 + (1 + effect.getAmplifier()) * 2);
            } else {
                animation *= 6;
            }

            cir.setReturnValue((int) animation);
        }
    }
}
