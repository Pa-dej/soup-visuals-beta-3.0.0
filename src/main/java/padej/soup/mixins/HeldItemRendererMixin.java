package padej.soup.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import padej.soup.api.event.EventManager;
import padej.soup.implement.events.item.HandAnimationEvent;
import padej.soup.implement.events.item.HandOffsetEvent;
import padej.soup.implement.events.item.HandScaleEvent;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

    @Inject(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/util/math/MatrixStack;push()V",
                    shift = At.Shift.AFTER
            )
    )
    private void onRenderFirstPersonItem(
            AbstractClientPlayerEntity player,
            float tickDelta,
            float pitch,
            Hand hand,
            float swingProgress,
            ItemStack stack,
            float equipProgress,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        HandOffsetEvent offsetEvent = new HandOffsetEvent(matrices, stack, hand);
        EventManager.callEvent(offsetEvent);
    }

    @WrapOperation(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"
            )
    )
    private void onRenderItem(
            HeldItemRenderer instance,
            net.minecraft.entity.LivingEntity entity,
            ItemStack stack,
            net.minecraft.item.ModelTransformationMode mode,
            boolean leftHanded,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            Operation<Void> original,
            @Local(ordinal = 0, argsOnly = true) Hand hand
    ) {
        HandScaleEvent scaleEvent = new HandScaleEvent(matrices, stack, hand);
        EventManager.callEvent(scaleEvent);

        if (scaleEvent.getScale() != 1.0f) {
            matrices.push();
            float scale = scaleEvent.getScale();
            matrices.scale(scale, scale, scale);
            original.call(instance, entity, stack, mode, leftHanded, matrices, vertexConsumers, light);
            matrices.pop();
        } else {
            original.call(instance, entity, stack, mode, leftHanded, matrices, vertexConsumers, light);
        }
    }

    @WrapOperation(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;" +
                            "swingArm(FFLnet/minecraft/client/util/math/MatrixStack;" +
                            "ILnet/minecraft/util/Arm;)V",
                    ordinal = 2
            )
    )
    private void onSwingArmMainHand(
            HeldItemRenderer instance,
            float swingProgress,
            float equipProgress,
            MatrixStack matrices,
            int armX,
            Arm arm,
            Operation<Void> original,
            @Local(ordinal = 0, argsOnly = true) AbstractClientPlayerEntity player,
            @Local(ordinal = 0, argsOnly = true) Hand hand
    ) {
        HandAnimationEvent event = new HandAnimationEvent(matrices, hand, swingProgress);
        EventManager.callEvent(event);

        if (!event.isCancelled()) {
            original.call(instance, swingProgress, equipProgress, matrices, armX, arm);
        }
    }
}
