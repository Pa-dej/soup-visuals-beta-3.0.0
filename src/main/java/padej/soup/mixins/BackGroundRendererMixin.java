package padej.soup.mixins;

import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.FogShape;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import padej.soup.api.event.EventManager;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.implement.events.render.FogEvent;

@Mixin(BackgroundRenderer.class)
public class BackGroundRendererMixin {

    @Unique
    private static boolean shouldntApplyCustomFog(Camera camera, BackgroundRenderer.FogType fogType) {
        if (fogType != BackgroundRenderer.FogType.FOG_TERRAIN) {
            return true;
        }

        CameraSubmersionType submersionType = camera.getSubmersionType();
        if (submersionType != CameraSubmersionType.NONE) {
            return true;
        }

        Entity entity = camera.getFocusedEntity();

        if (entity instanceof LivingEntity livingEntity) {
            if (livingEntity.hasStatusEffect(StatusEffects.BLINDNESS)) {
                return true;
            }
            return livingEntity.hasStatusEffect(StatusEffects.DARKNESS);
        }

        return false;
    }

    @Inject(method = "getFogColor", at = @At(value = "HEAD"), cancellable = true)
    private static void getFogColorHook(Camera camera, float tickDelta, ClientWorld world, int clampedViewDistance, float skyDarkness, CallbackInfoReturnable<Vector4f> cir) {
        if (shouldntApplyCustomFog(camera, BackgroundRenderer.FogType.FOG_TERRAIN)) {
            return;
        }

        FogEvent event = new FogEvent();
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            int color = event.getColor();
            cir.setReturnValue(new Vector4f(ColorUtil.redf(color), ColorUtil.greenf(color), ColorUtil.bluef(color), ColorUtil.alphaf(color)));
        }
    }

    @Inject(method = "applyFog", at = @At(value = "HEAD"), cancellable = true)
    private static void modifyFog(Camera camera, BackgroundRenderer.FogType fogType, Vector4f vector4f, float viewDistance, boolean thickenFog, float tickDelta, CallbackInfoReturnable<Fog> cir) {
        if (shouldntApplyCustomFog(camera, fogType)) {
            return;
        }

        FogEvent event = new FogEvent();
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            int color = event.getColor();
            cir.setReturnValue(new Fog(2.0F, event.getDistance(), FogShape.CYLINDER, ColorUtil.redf(color), ColorUtil.greenf(color), ColorUtil.bluef(color), ColorUtil.alphaf(color)));
        }
    }
}
