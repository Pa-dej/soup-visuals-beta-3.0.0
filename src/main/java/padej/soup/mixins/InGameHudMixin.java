package padej.soup.mixins;

import padej.soup.api.event.EventManager;
import padej.soup.base.QuickImports;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.render.HotBarStatusRenderer;
import padej.soup.base.util.render.Render2DUtil;
import padej.soup.core.Main;
import padej.soup.implement.events.render.DrawEvent;
import padej.soup.implement.features.modules.hud.CrossHair;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import padej.soup.implement.features.modules.hud.HotBar;
import padej.soup.implement.features.modules.hud.Potions;
import padej.soup.implement.features.modules.hud.ScoreBoard;
import padej.soup.implement.features.modules.hud.TargetHud;

import java.util.ConcurrentModificationException;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin implements QuickImports {
    @Final
    @Shadow
    private MinecraftClient client;

    @Shadow
    protected abstract void renderStatusBars(DrawContext context);

    @Shadow
    protected abstract void renderMountHealth(DrawContext context);

    @Unique
    private float displayedHealth = 20.0F;
    @Unique
    private float displayedArmor = 0.0F;
    @Unique
    private float displayedFood = 20.0F;
    @Unique
    private float displayedAir = 300.0F;
    @Unique
    private float displayedAbsorption = 0.0F;

    @Inject(method = "render", at = @At("RETURN"))
    public void onRender(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        blur.setup();
        DrawEvent event = new DrawEvent(context, drawEngine, tickCounter.getTickDelta(false));
        EventManager.callEvent(event);
        Render2DUtil.onRender(context);
        if (!client.options.hudHidden) {
            Main.getInstance().getDraggableRepository().draggable().forEach(draggable -> {
                if (draggable.canDraw(draggable)) {
                    draggable.startAnimation();
                } else {
                    draggable.stopAnimation();
                }

                float scale = draggable.getScaleAnimation().getOutput().floatValue();
                if (scale > 0.01f) {
                    draggable.validPosition();
                    try {
                        MathUtil.setAlpha(scale, () -> draggable.drawDraggable(context));
                    } catch (ConcurrentModificationException ignored) {
                    }
                }
            });

            try {
                if (TargetHud.getInstance().isEnabled()) {
                    padej.soup.implement.features.draggables.TargetHud targetHud =
                            (padej.soup.implement.features.draggables.TargetHud) Main.getInstance()
                                    .getDraggableRepository().draggable().stream()
                                    .filter(d -> d instanceof padej.soup.implement.features.draggables.TargetHud)
                                    .findFirst()
                                    .orElse(null);

                    if (targetHud != null) {
                        targetHud.renderParticlesAlways(context);
                    }
                }
            } catch (Exception ignored) {
            }
        }
    }

    @Inject(method = "renderCrosshair", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/hud/InGameHud;CROSSHAIR_TEXTURE:Lnet/minecraft/util/Identifier;"), cancellable = true)
    public void renderCrosshairHook(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        CrossHair crossHair = CrossHair.getInstance();
        if (crossHair.isState()) {
            crossHair.onRenderCrossHair();
            ci.cancel();
        }
    }

    @Inject(at = @At(value = "HEAD"), method = "renderStatusEffectOverlay", cancellable = true)
    public void renderStatusEffectOverlayHook(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (Potions.getInstance().isEnabled()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V", at = @At(value = "HEAD"), cancellable = true)
    private void renderScoreboardSidebarHook(DrawContext context, ScoreboardObjective objective, CallbackInfo ci) {
        if (ScoreBoard.getInstance().isEnabled()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderOverlayMessage", at = @At(value = "HEAD"), cancellable = true)
    private void renderOverlayMessage(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (HotBar.getInstance().isEnabled()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderExperienceLevel", at = @At(value = "HEAD"), cancellable = true)
    private void renderExperienceLevel(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (HotBar.getInstance().isEnabled()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderMainHud", at = @At(value = "HEAD"), cancellable = true)
    private void renderMainHud(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (HotBar.getInstance().isEnabled()) {
            context.drawGuiTexture(RenderLayer::getGuiTextured, InGameHud.HOTBAR_ATTACK_INDICATOR_BACKGROUND_TEXTURE, 0, 0, 1, 1);

            String statusBarsMode = HotBar.getInstance().getStatusBarsMode().getSelected();

            if (client.interactionManager.hasStatusBars()) {
                if (statusBarsMode.equals("Bars")) {
                    renderCustomStatusBars(context);
                } else {
                    renderStatusBars(context);
                }
            }

            this.renderMountHealth(context);
            ci.cancel();
        }
    }

    @Unique
    private void renderCustomStatusBars(DrawContext context) {
        if (client.player == null) return;

        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();

        int offsetT = 12;

        float maxHealth = client.player.getMaxHealth();
        float health = client.player.getHealth();
        float absorption = client.player.getAbsorptionAmount();
        float armor = client.player.getArmor();
        float food = client.player.getHungerManager().getFoodLevel();
        float saturation = client.player.getHungerManager().getSaturationLevel();
        int maxAir = client.player.getMaxAir();
        int air = client.player.getAir();

        displayedHealth = displayedHealth + (health - displayedHealth) * 0.2F;
        displayedAbsorption = displayedAbsorption + (absorption - displayedAbsorption) * 0.2F;
        displayedArmor = displayedArmor + (armor - displayedArmor) * 0.2F;
        displayedFood = displayedFood + (food - displayedFood) * 0.2F;
        displayedAir = displayedAir + (air - displayedAir) * 0.2F;

        int barWidth = 81;
        int barHeight = 9;
        int cornerRadius = 2;

        int centerX = screenWidth / 2;
        int offset = 91;

        int healthX = centerX - offset;
        int healthY = screenHeight - 55;
        HotBarStatusRenderer.renderHealthBar(context, healthX, healthY + offsetT, barWidth, barHeight, cornerRadius, displayedHealth, maxHealth, displayedAbsorption);

        if (armor > 0) {
            int armorY = healthY - 15;
            HotBarStatusRenderer.renderArmorBar(context, healthX, armorY + offsetT, barWidth, barHeight, cornerRadius, displayedArmor);
        }

        int hungerX = centerX + offset - barWidth;
        int hungerY = screenHeight - 55;
        HotBarStatusRenderer.renderHungerBar(context, hungerX, hungerY + offsetT, barWidth, barHeight, cornerRadius, displayedFood, saturation);

        if (air < maxAir) {
            int airY = hungerY - 15;
            HotBarStatusRenderer.renderAirBar(context, hungerX, airY + offsetT, barWidth, barHeight, cornerRadius, displayedAir, maxAir);
        }

        if (HotBar.getInstance().getExperienceBar().isValue()) {
            float experienceProgress = client.player.experienceProgress;
            int experienceLevel = client.player.experienceLevel;
            int expBarWidth = 182;
            int expBarHeight = 4;
            int expBarX = centerX - expBarWidth / 2;
            int expBarY = screenHeight - 33;
            HotBarStatusRenderer.renderExperienceBar(context, expBarX, expBarY, expBarWidth, expBarHeight, cornerRadius, experienceProgress, experienceLevel);
        }
    }
}
