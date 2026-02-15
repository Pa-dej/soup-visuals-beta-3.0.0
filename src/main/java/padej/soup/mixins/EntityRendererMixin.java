package padej.soup.mixins;

import padej.soup.api.repository.client.ClientUserRepository;
import padej.soup.base.util.render.BadgeRenderer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.ArmorStandEntityRenderState;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<S extends EntityRenderState> {

    @Shadow
    public abstract TextRenderer getTextRenderer();

    @Unique
    private static final int ICON_SIZE = 10;
    @Unique
    private static final int SPACING = 2;
    @Unique
    private static final int ICON_WIDTH = ICON_SIZE + SPACING;

    @Unique
    private Text soupapi$modifiedText = null;

    @Unique
    private String soupapi$originalUsername = null;

    @Unique
    private boolean soupapi$shouldRenderBadge(EntityRenderState state) {
        if (state instanceof PlayerEntityRenderState) {
            return true;
        }

        if (state instanceof ArmorStandEntityRenderState) {
            return state.invisible;
        }

        return false;
    }

    @ModifyVariable(
            method = "renderLabelIfPresent(Lnet/minecraft/client/render/entity/state/EntityRenderState;Lnet/minecraft/text/Text;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private Text modifyText(Text text, EntityRenderState state) {
        if (!soupapi$shouldRenderBadge(state)) {
            soupapi$modifiedText = null;
            soupapi$originalUsername = null;
            return text;
        }

        String displayText = text.getString();

        String realUsername = null;
        for (String username : ClientUserRepository.getAllUsers()) {
            if (displayText.contains(username)) {
                realUsername = username;
                break;
            }
        }

        if (realUsername != null) {
            soupapi$originalUsername = realUsername;

            TextRenderer textRenderer = this.getTextRenderer();
            int spaceWidth = textRenderer.getWidth(" ");
            int spacesNeeded = (ICON_WIDTH + spaceWidth - 1) / spaceWidth;

            soupapi$modifiedText = Text.literal(" ".repeat(Math.max(0, spacesNeeded)) + displayText);
            return soupapi$modifiedText;
        }

        soupapi$modifiedText = null;
        soupapi$originalUsername = null;
        return text;
    }

    @Inject(
            method = "renderLabelIfPresent(Lnet/minecraft/client/render/entity/state/EntityRenderState;Lnet/minecraft/text/Text;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/font/TextRenderer;draw(Lnet/minecraft/text/Text;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;II)I",
                    ordinal = 0
            )
    )
    private void onRenderLabel(S state, Text text, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (soupapi$modifiedText != null && soupapi$originalUsername != null) {
            Vec3d vec3d = state.nameLabelPos;
            if (vec3d != null) {
                TextRenderer textRenderer = this.getTextRenderer();
                Matrix4f matrix4f = matrices.peek().getPositionMatrix();

                float textWidth = (float) (-textRenderer.getWidth(soupapi$modifiedText) / 2);
                float badgeX = textWidth - SPACING + 1.0f;
                float badgeY = -1;

                boolean seeThrough = !state.sneaking;

                BadgeRenderer.render3D(matrices, vertexConsumers, badgeX, badgeY, seeThrough, light, soupapi$originalUsername);
            }
        }
    }
}
