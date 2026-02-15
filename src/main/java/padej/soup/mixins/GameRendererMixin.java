package padej.soup.mixins;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import padej.soup.api.event.EventManager;
import padej.soup.base.util.render.Render3DUtil;
import padej.soup.base.util.render.shader.ShaderHelper;
import padej.soup.implement.events.render.WorldRenderEvent;
import padej.soup.implement.features.modules.hud.TotemPop;
import padej.soup.implement.features.modules.other.AspectRatio;
import padej.soup.implement.features.modules.visuals.HandsShader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GameRenderer.class, priority = 1001)
public abstract class GameRendererMixin {
    @Final
    @Shadow
    private MinecraftClient client;

    @Shadow
    private float zoom;

    @Shadow
    private float zoomX;

    @Shadow
    private float zoomY;

    @Shadow
    private float viewDistance;

    @Inject(method = "renderWorld", at = @At(value = "FIELD", target = "Lnet/minecraft/client/render/GameRenderer;renderHand:Z", opcode = Opcodes.GETFIELD, ordinal = 0))
    public void hookWorldRender(RenderTickCounter tickCounter, CallbackInfo ci, @Local(ordinal = 2) Matrix4f matrix4f) {
        MatrixStack matrixStack = new MatrixStack();
        matrixStack.multiplyPositionMatrix(matrix4f);
        matrixStack.translate(client.getEntityRenderDispatcher().camera.getPos().negate());

        Render3DUtil.setLastProjMat(RenderSystem.getProjectionMatrix());
        Render3DUtil.setLastWorldSpaceMatrix(matrixStack.peek());

        WorldRenderEvent event = new WorldRenderEvent(matrixStack, tickCounter.getTickDelta(false));
        EventManager.callEvent(event);
        Render3DUtil.onWorldRender();
    }

    @Inject(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;renderHand(Lnet/minecraft/client/render/Camera;FLorg/joml/Matrix4f;)V"))
    public void beforeRenderHand(RenderTickCounter tickCounter, CallbackInfo ci) {
        if (!ShaderHelper.isInitialized()) {
            ShaderHelper.initShadersIfNeeded();
        }

        HandsShader hands = HandsShader.getInstance();
        if (hands != null && hands.isEnabled() &&
            hands.getMainShader().isSelected("Glass") &&
            hands.getGlassHideHand().isValue()) {
            RenderSystem.colorMask(false, false, false, false);
        }
    }

    @Inject(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;renderHand(Lnet/minecraft/client/render/Camera;FLorg/joml/Matrix4f;)V", shift = At.Shift.AFTER))
    public void afterRenderHand(RenderTickCounter tickCounter, CallbackInfo ci) {
        HandsShader hands = HandsShader.getInstance();
        if (hands != null && hands.isEnabled()) {
            if (hands.getMainShader().isSelected("Glass") && hands.getGlassHideHand().isValue()) {
                RenderSystem.colorMask(true, true, true, true);
            }

            ShaderHelper.checkFramebuffers();
            hands.render();
        }
    }

    @Inject(
            method = "renderFloatingItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/util/math/MatrixStack;translate(FFF)V",
                    ordinal = 0,
                    shift = At.Shift.AFTER
            )
    )
    private void afterTranslateInject(DrawContext context, float tickDelta, CallbackInfo ci) {
        MatrixStack matrices = context.getMatrices();
        TotemPop instance = TotemPop.getInstance();

        if (instance == null || !instance.isEnabled()) return;
        float scale = instance.totemSize.getValue();

        matrices.scale(scale, scale, scale);
        RenderSystem.setShaderColor(1, 1, 1, instance.totemAlpha.getValue());
    }

    @Inject(
            method = "renderFloatingItem",
            at = @At("TAIL")
    )
    private void afterRenderFloatingItem(DrawContext context, float tickDelta, CallbackInfo ci) {
        TotemPop instance = TotemPop.getInstance();

        if (instance != null && instance.isEnabled()) {
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    @Inject(method = "getBasicProjectionMatrix", at = @At("TAIL"), cancellable = true)
    public void getBasicProjectionMatrixHook(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
        AspectRatio aspectRatio = AspectRatio.getInstance();

        if (aspectRatio == null || !aspectRatio.isEnabled()) return;

        MatrixStack matrixStack = new MatrixStack();
        matrixStack.peek().getPositionMatrix().identity();

        float factor = aspectRatio.getRatio();

        if (zoom != 1.0f) {
            matrixStack.translate(zoomX, -zoomY, 0.0f);
            matrixStack.scale(zoom, zoom, 1.0f);
        }

        matrixStack.peek().getPositionMatrix().mul(
                new Matrix4f().setPerspective(
                        (float) (fovDegrees * (Math.PI / 180f)),
                        factor,
                        0.05f,
                        viewDistance * 4.0f
                )
        );

        cir.setReturnValue(matrixStack.peek().getPositionMatrix());
    }
}
