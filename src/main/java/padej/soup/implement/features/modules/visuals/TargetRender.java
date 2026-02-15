package padej.soup.implement.features.modules.visuals;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.ITargetRenderModule;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.base.util.entity.VisibleUtils;
import padej.soup.base.util.math.ProjectionUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.render.TargetRenderer;
import padej.soup.implement.events.player.TickEvent;
import padej.soup.implement.events.render.WorldRenderEvent;
import padej.soup.implement.features.modules.particles.render.ParticleBatchRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Getter
public class TargetRender extends Module implements ITargetRenderModule {

    public static TargetRender getInstance() {
        return Instance.get(TargetRender.class);
    }

    @NonFinal
    LivingEntity targetEntity;
    @NonFinal
    LivingEntity lastTargetEntity;
    @NonFinal
    long lastTargetTime;

    Animation animation = new DecelerateAnimation().setMs(500).setValue(1);

    SelectSetting colorMode = new SelectSetting("setting.targetrender.colormode.name", "setting.targetrender.colormode.desc")
            .value("Sync", "Custom").selected("Sync");
    SelectSetting customColorsCount = new SelectSetting("setting.targetrender.colorcount.name", "setting.targetrender.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> colorMode.isSelected("Custom"));
    MultiColorSetting customColors = new MultiColorSetting("setting.targetrender.gradientcolors.name", "setting.targetrender.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom"));

    SelectSetting targetRenderType = new SelectSetting("setting.targetrender.rendertype.name", "setting.targetrender.rendertype.desc")
            .value("Legacy", "Circle", "Ghosts").selected("Legacy");

    SelectSetting legacyTexture = new SelectSetting("setting.targetrender.legacytexture.name", "setting.targetrender.legacytexture.desc")
            .value("Amogus", "Bo", "Capture", "Jeka", "Marker", "Scifi", "Simple", "Skull", "Vegas", "Rockfly").selected("Capture");
    BooleanSetting optimalAim = new BooleanSetting("setting.targetrender.optimalaim.name", "setting.targetrender.optimalaim.desc")
            .setValue(false);
    BooleanSetting staticMode = new BooleanSetting("setting.targetrender.staticmode.name", "setting.targetrender.staticmode.desc")
            .setValue(false);
    ValueSetting legacySize = new ValueSetting("setting.targetrender.legacysize.name", "setting.targetrender.legacysize.desc")
            .setValue(1.0f).range(0.5f, 1.5f);

    SelectSetting ghostsTexture = new SelectSetting("setting.targetrender.ghoststexture.name", "setting.targetrender.ghoststexture.desc")
            .value("Bloom", "Soft").selected("Soft");
    SelectSetting ghostsBlend = new SelectSetting("setting.targetrender.ghostsblend.name", "setting.targetrender.ghostsblend.desc")
            .value("Smoke", "Plasma").selected("Plasma");
    ValueSetting ghostsLength = new ValueSetting("setting.targetrender.ghostslength.name", "setting.targetrender.ghostslength.desc")
            .setValue(1.3f).range(0.5f, 1.5f);
    SelectSetting ghostsTrajectory = new SelectSetting("setting.targetrender.ghoststrajectory.name", "setting.targetrender.ghoststrajectory.desc")
            .value("Standard", "Spiral", "Atomic").selected("Standard");
    ValueSetting ghostsRadiusModifier = new ValueSetting("setting.targetrender.ghostsradiusmodifier.name", "setting.targetrender.ghostsradiusmodifier.desc")
            .setValue(1.6f).range(0.5f, 2.0f);
    ValueSetting ghostsEndSize = new ValueSetting("setting.targetrender.ghostsstartsize.name", "setting.targetrender.ghostsstartsize.desc")
            .setValue(0.1f).range(0.1f, 1.0f);
    ValueSetting ghostsStartSize = new ValueSetting("setting.targetrender.ghostsendsize.name", "setting.targetrender.ghostsendsize.desc")
            .setValue(0.7f).range(0.1f, 1.0f);
    ValueSetting ghostsCount = new ValueSetting("setting.targetrender.ghostscount.name", "setting.targetrender.ghostscount.desc")
            .setValue(4).range(1, 8);
    ValueSetting ghostsSubdivision = new ValueSetting("setting.targetrender.ghostssubdivision.name", "setting.targetrender.ghostssubdivision.desc")
            .setValue(5).range(1, 8);

    ValueSetting followTime = new ValueSetting("setting.targetrender.followtime.name", "setting.targetrender.followtime.desc")
            .setValue(0).range(0, 10);
    ValueSetting speedMod = new ValueSetting("setting.targetrender.speedmod.name", "setting.targetrender.speedmod.desc")
            .setValue(0.5f).range(0.5f, 2.0f);
    ValueSetting maxDistance = new ValueSetting("setting.targetrender.maxdistance.name", "setting.targetrender.maxdistance.desc")
            .setValue(64.0f).range(16.0f, 128.0f);

    public TargetRender() {
        super("module.targetrender.name", ModuleCategory.VISUALS, true, false);
        GroupSetting colorGroup = new GroupSetting("group.targetrender.colors.name", "group.targetrender.colors.desc", false)
                .settings(colorMode, customColorsCount, customColors);
        GroupSetting legacyGroup = new GroupSetting("group.targetrender.legacy.name", "group.targetrender.legacy.desc", false)
                .settings(legacyTexture, optimalAim, staticMode, legacySize)
                .visible(() -> targetRenderType.isSelected("Legacy"));
        GroupSetting ghostsVisualGroup = new GroupSetting("group.targetrender.ghosts.visual.name", "group.targetrender.ghosts.visual.desc", false)
                .settings(ghostsTexture, ghostsBlend);
        GroupSetting ghostsAnimationGroup = new GroupSetting("group.targetrender.ghosts.animation.name", "group.targetrender.ghosts.animation.desc", false)
                .settings(ghostsLength, ghostsTrajectory);
        GroupSetting ghostsSizeGroup = new GroupSetting("group.targetrender.ghosts.size.name", "group.targetrender.ghosts.size.desc", false)
                .settings(ghostsRadiusModifier, ghostsStartSize, ghostsEndSize, ghostsCount, ghostsSubdivision);
        GroupSetting ghostsGroup = new GroupSetting("group.targetrender.ghosts.name", "group.targetrender.ghosts.desc", false)
                .settings(ghostsVisualGroup, ghostsAnimationGroup, ghostsSizeGroup)
                .visible(() -> targetRenderType.isSelected("Ghosts"));
        GroupSetting behaviorGroup = new GroupSetting("group.targetrender.behavior.name", "group.targetrender.behavior.desc", false)
                .settings(followTime, speedMod, maxDistance);
        setup(colorGroup, targetRenderType, legacyGroup, ghostsGroup, behaviorGroup);
    }

    @Override
    public void deactivate() {
        targetEntity = null;
        lastTargetEntity = null;
        lastTargetTime = 0;
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent e) {
        if (shouldSkipDueToPriority()) {
            return;
        }

        boolean shouldRender = targetEntity != null &&
                VisibleUtils.canBeTargeted(targetEntity) &&
                ProjectionUtil.canSeeEntity(targetEntity);

        if (targetEntity == null && lastTargetEntity != null) {
            long currentTime = System.currentTimeMillis();
            long followTimeMs = (long) (followTime.getValue() * 1000);
            shouldRender = (currentTime - lastTargetTime) < followTimeMs &&
                    VisibleUtils.canBeTargeted(lastTargetEntity) &&
                    ProjectionUtil.canSeeEntity(lastTargetEntity);

            if (lastTargetEntity.isDead() || !lastTargetEntity.isAlive()) {
                shouldRender = false;
            }
        }

        animation.setDirection(shouldRender ? Direction.FORWARDS : Direction.BACKWARDS);
        float animationDelta = animation.getOutput().floatValue();

        if (targetEntity != null) {
            lastTargetEntity = targetEntity;
        }

        if (lastTargetEntity == null || animation.isFinished(Direction.BACKWARDS)) return;

        float tickDelta = tickCounter.getTickDelta(false);
        float red = MathHelper.clamp((lastTargetEntity.hurtTime - tickDelta) / 10.0f, 0.0f, 1.0f);
        switch (targetRenderType.getSelected()) {
            case "Legacy" -> TargetRenderer.drawLegacy(lastTargetEntity, animationDelta, red, this);
            case "Circle" -> TargetRenderer.drawCircle(e.getStack(), lastTargetEntity, animationDelta, red, this);
            case "Ghosts" -> {
                TargetRenderer.drawGhosts(lastTargetEntity, animationDelta, red, speedMod.getValue(),
                        ghostsLength.getValue(), ghostsRadiusModifier.getValue(),
                        ghostsStartSize.getValue(), ghostsEndSize.getValue(),
                        ghostsSubdivision.getValue(), this);
                ParticleBatchRenderer.renderBatches();
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        LivingEntity previousTarget = targetEntity;

        if (mc.crosshairTarget instanceof EntityHitResult entityHit) {
            if (entityHit.getEntity() instanceof LivingEntity entity && !entity.isDead() && entity.isAlive()) {
                if (VisibleUtils.canBeTargeted(entity) && mc.player.distanceTo(entity) <= maxDistance.getValue()) {
                    targetEntity = entity;
                } else {
                    targetEntity = null;
                }
            } else {
                targetEntity = null;
            }
        } else {
            targetEntity = null;
        }

        if (targetEntity != null && (targetEntity.isDead() || !targetEntity.isAlive())) {
            targetEntity = null;
            if (previousTarget != null) {
                lastTargetTime = System.currentTimeMillis();
            }
        }

        if (previousTarget != null && targetEntity == null) {
            lastTargetTime = System.currentTimeMillis();
        }

        TargetRenderer.updateAnimations(speedMod.getValue());
    }

    public int[] getCustomColors() {
        if (!colorMode.isSelected("Custom")) {
            return null;
        }

        return switch (customColorsCount.getSelected()) {
            case "Solo" -> new int[]{customColors.getColor1().getColor()};
            case "Duo" -> new int[]{customColors.getColor1().getColor(), customColors.getColor2().getColor()};
            case "Triple" ->
                    new int[]{customColors.getColor1().getColor(), customColors.getColor2().getColor(), customColors.getColor3().getColor()};
            case "Quartet" -> customColors.getColorValues();
            default -> null;
        };
    }

    public boolean isOptimalAim() {
        return optimalAim.isValue();
    }

    public boolean isStaticMode() {
        return staticMode.isValue();
    }

    public float getLegacySize() {
        return legacySize.getValue();
    }

    public Identifier getGhostTexture() {
        return switch (ghostsTexture.getSelected()) {
            case "Bloom" -> Identifier.of("textures/particles/bloom/bloom.png");
            case "Soft" -> Identifier.of("textures/particles/bloom/bloom_soft.png");
            default -> null;
        };
    }

    public Identifier getLegacyTexture() {
        return switch (this.legacyTexture.getSelected()) {
            case "Amogus" -> Identifier.of("textures/legacy/amongus.png");
            case "Bo" -> Identifier.of("textures/legacy/bo.png");
            case "Capture" -> Identifier.of("textures/legacy/capture.png");
            case "Jeka" -> Identifier.of("textures/legacy/jeka.png");
            case "Marker" -> Identifier.of("textures/legacy/marker.png");
            case "Scifi" -> Identifier.of("textures/legacy/scifi.png");
            case "Simple" -> Identifier.of("textures/legacy/simple.png");
            case "Skull" -> Identifier.of("textures/legacy/skull.png");
            case "Vegas" -> Identifier.of("textures/legacy/vegas.png");
            case "Rockfly" -> Identifier.of("textures/legacy/rockfly.png");
            default -> null;
        };
    }

    private boolean shouldSkipDueToPriority() {
        FriendsTargetRender friendsTargetRender = FriendsTargetRender.getInstance();
        if (friendsTargetRender == null || !friendsTargetRender.isEnabled()) {
            return false;
        }

        if (targetEntity == null) {
            return false;
        }

        boolean friendTargetingSame = friendsTargetRender.isFriendTargeting(targetEntity);
        if (!friendTargetingSame) {
            return false;
        }

        String priority = friendsTargetRender.getRenderPriority().getSelected();
        return "Friend".equals(priority);
    }

}
