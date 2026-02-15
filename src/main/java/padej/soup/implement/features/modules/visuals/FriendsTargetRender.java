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
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.repository.friend.FriendUtils;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.base.util.entity.VisibleUtils;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.render.TargetRenderer;
import padej.soup.core.server.ServerLimitCfg;
import padej.soup.implement.events.player.TickEvent;
import padej.soup.implement.events.render.WorldRenderEvent;
import padej.soup.implement.features.modules.particles.render.ParticleBatchRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Getter
public class FriendsTargetRender extends Module implements ITargetRenderModule {

    public static FriendsTargetRender getInstance() {
        return Instance.get(FriendsTargetRender.class);
    }

    @NonFinal
    Map<UUID, FriendTargetData> friendTargets = new HashMap<>();

    Animation animation = new DecelerateAnimation().setMs(500).setValue(1);

    SelectSetting colorMode = new SelectSetting("setting.friendstargetrender.colormode.name", "setting.friendstargetrender.colormode.desc")
            .value("Sync", "Custom").selected("Custom");
    SelectSetting customColorsCount = new SelectSetting("setting.friendstargetrender.colorcount.name", "setting.friendstargetrender.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> colorMode.isSelected("Custom"));
    MultiColorSetting customColors = new MultiColorSetting("setting.friendstargetrender.gradientcolors.name", "setting.friendstargetrender.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom"));

    SelectSetting targetEspType = new SelectSetting("setting.friendstargetrender.rendertype.name", "setting.friendstargetrender.rendertype.desc")
            .value("Legacy", "Circle", "Ghosts").selected("Legacy");

    SelectSetting legacyTexture = new SelectSetting("setting.friendstargetrender.legacytexture.name", "setting.friendstargetrender.legacytexture.desc")
            .value("Amogus", "Bo", "Capture", "Jeka", "Marker", "Scifi", "Simple", "Skull", "Vegas").selected("Capture");
    BooleanSetting optimalAim = new BooleanSetting("setting.friendstargetrender.optimalaim.name", "setting.friendstargetrender.optimalaim.desc")
            .setValue(false);
    ValueSetting legacySize = new ValueSetting("setting.friendstargetrender.legacysize.name", "setting.friendstargetrender.legacysize.desc")
            .setValue(1.0f).range(0.5f, 1.5f);

    SelectSetting ghostsTexture = new SelectSetting("setting.friendstargetrender.ghoststexture.name", "setting.friendstargetrender.ghoststexture.desc")
            .value("Bloom", "Soft").selected("Soft");
    SelectSetting ghostsBlend = new SelectSetting("setting.friendstargetrender.ghostsblend.name", "setting.friendstargetrender.ghostsblend.desc")
            .value("Smoke", "Plasma").selected("Plasma");
    ValueSetting ghostsLength = new ValueSetting("setting.friendstargetrender.ghostslength.name", "setting.friendstargetrender.ghostslength.desc")
            .setValue(1.3f).range(0.5f, 1.5f);
    SelectSetting ghostsTrajectory = new SelectSetting("setting.friendstargetrender.ghoststrajectory.name", "setting.friendstargetrender.ghoststrajectory.desc")
            .value("Standard", "Spiral", "Atomic").selected("Standard");
    ValueSetting ghostsRadiusModifier = new ValueSetting("setting.friendstargetrender.ghostsradiusmodifier.name", "setting.friendstargetrender.ghostsradiusmodifier.desc")
            .setValue(1.6f).range(0.5f, 2.0f);
    ValueSetting ghostsEndSize = new ValueSetting("setting.friendstargetrender.ghostsstartsize.name", "setting.friendstargetrender.ghostsstartsize.desc")
            .setValue(0.1f).range(0.1f, 1.0f);
    ValueSetting ghostsStartSize = new ValueSetting("setting.friendstargetrender.ghostsendsize.name", "setting.friendstargetrender.ghostsendsize.desc")
            .setValue(0.7f).range(0.1f, 1.0f);
    ValueSetting ghostsCount = new ValueSetting("setting.friendstargetrender.ghostscount.name", "setting.friendstargetrender.ghostscount.desc")
            .setValue(4).range(1, 8);
    ValueSetting ghostsSubdivision = new ValueSetting("setting.friendstargetrender.ghostssubdivision.name", "setting.friendstargetrender.ghostssubdivision.desc")
            .setValue(5).range(1, 8);

    SelectSetting renderPriority = new SelectSetting("setting.friendstargetrender.priority.name", "setting.friendstargetrender.priority.desc")
            .value("Self", "Friend", "Both").selected("Friend");

    MultiSelectSetting showOn = new MultiSelectSetting("setting.friendstargetrender.showon.name", "setting.friendstargetrender.showon.desc")
            .value("Self", "Friends")
            .selected("Friends");

    ValueSetting followTime = new ValueSetting("setting.friendstargetrender.followtime.name", "setting.friendstargetrender.followtime.desc")
            .setValue(5).range(0, 10);
    ValueSetting speedMod = new ValueSetting("setting.friendstargetrender.speedmod.name", "setting.friendstargetrender.speedmod.desc")
            .setValue(0.7f).range(0.5f, 2.0f);
    ValueSetting maxDistance = new ValueSetting("setting.friendstargetrender.maxdistance.name", "setting.friendstargetrender.maxdistance.desc")
            .setValue(128.0f).range(16.0f, 128.0f);

    public FriendsTargetRender() {
        super("module.friendstargetrender.name", ModuleCategory.VISUALS, true, false);
        GroupSetting colorGroup = new GroupSetting("group.friendstargetrender.colors.name", "group.friendstargetrender.colors.desc", false)
                .settings(colorMode, customColorsCount, customColors);
        GroupSetting legacyGroup = new GroupSetting("group.friendstargetrender.legacy.name", "group.friendstargetrender.legacy.desc", false)
                .settings(legacyTexture, optimalAim, legacySize)
                .visible(() -> targetEspType.isSelected("Legacy"));
        GroupSetting ghostsVisualGroup = new GroupSetting("group.friendstargetrender.ghosts.visual.name", "group.friendstargetrender.ghosts.visual.desc", false)
                .settings(ghostsTexture, ghostsBlend);
        GroupSetting ghostsAnimationGroup = new GroupSetting("group.friendstargetrender.ghosts.animation.name", "group.friendstargetrender.ghosts.animation.desc", false)
                .settings(ghostsLength, ghostsTrajectory);
        GroupSetting ghostsSizeGroup = new GroupSetting("group.friendstargetrender.ghosts.size.name", "group.friendstargetrender.ghosts.size.desc", false)
                .settings(ghostsRadiusModifier, ghostsStartSize, ghostsEndSize, ghostsCount, ghostsSubdivision);
        GroupSetting ghostsGroup = new GroupSetting("group.friendstargetrender.ghosts.name", "group.friendstargetrender.ghosts.desc", false)
                .settings(ghostsVisualGroup, ghostsAnimationGroup, ghostsSizeGroup)
                .visible(() -> targetEspType.isSelected("Ghosts"));
        GroupSetting behaviorGroup = new GroupSetting("group.friendstargetrender.behavior.name", "group.friendstargetrender.behavior.desc", false)
                .settings(showOn, renderPriority, followTime, speedMod, maxDistance);
        setup(colorGroup, targetEspType, legacyGroup, ghostsGroup, behaviorGroup);
    }

    @Override
    public void deactivate() {
        friendTargets.clear();
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent e) {
        if (!ServerLimitCfg.showFriendsTargetRender()) return;

        long currentTime = System.currentTimeMillis();
        long followTimeMs = (long) (followTime.getValue() * 1000);

        LivingEntity playerTarget = getPlayerTarget();
        Map<LivingEntity, TargetRenderData> uniqueTargets = new HashMap<>();

        friendTargets.forEach((uuid, data) -> {
            LivingEntity target = data.targetEntity != null ? data.targetEntity : data.lastTargetEntity;
            if (target != null && !shouldShowTarget(target)) {
                return;
            }

            boolean shouldRender = data.targetEntity != null &&
                    canFriendSeeTarget(data.friend, data.targetEntity);

            if (data.targetEntity == null && data.lastTargetEntity != null) {
                shouldRender = (currentTime - data.lastTargetTime) < followTimeMs &&
                        canFriendSeeTarget(data.friend, data.lastTargetEntity);

                if (data.lastTargetEntity.isDead() || !data.lastTargetEntity.isAlive()) {
                    shouldRender = false;
                }
            }

            data.animation.setDirection(shouldRender ? Direction.FORWARDS : Direction.BACKWARDS);
            float animationDelta = data.animation.getOutput().floatValue();

            if (data.targetEntity != null) {
                data.lastTargetEntity = data.targetEntity;
            }

            if (data.lastTargetEntity == null || data.animation.isFinished(Direction.BACKWARDS)) return;

            if (playerTarget != null && playerTarget == data.lastTargetEntity) {
                switch (renderPriority.getSelected()) {
                    case "Self" -> {
                        return;
                    }
                    case "Friend" -> {
                    }
                    case "Both" -> {
                    }
                }
            }

            TargetRenderData existingData = uniqueTargets.get(data.lastTargetEntity);
            if (existingData == null || animationDelta > existingData.animationDelta) {
                uniqueTargets.put(data.lastTargetEntity, new TargetRenderData(data.lastTargetEntity, animationDelta));
            }
        });

        float tickDelta = tickCounter.getTickDelta(false);
        uniqueTargets.forEach((target, renderData) -> {
            float red = MathHelper.clamp((target.hurtTime - tickDelta) / 10.0f, 0.0f, 1.0f);

            switch (targetEspType.getSelected()) {
                case "Legacy" -> TargetRenderer.drawLegacy(target, renderData.animationDelta, red, this);
                case "Circle" -> TargetRenderer.drawCircle(e.getStack(), target, renderData.animationDelta, red, this);
                case "Ghosts" -> {
                    TargetRenderer.drawGhosts(target, renderData.animationDelta, red, speedMod.getValue(),
                            ghostsLength.getValue(), ghostsRadiusModifier.getValue(),
                            ghostsStartSize.getValue(), ghostsEndSize.getValue(),
                            ghostsSubdivision.getValue(), this);
                    ParticleBatchRenderer.renderBatches();
                }
            }
        });
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (mc.world == null || mc.player == null) return;

        for (AbstractClientPlayerEntity player : mc.world.getPlayers()) {
            if (!FriendUtils.isFriend(player) || player == mc.player) continue;

            if (mc.player.distanceTo(player) > maxDistance.getValue()) {
                friendTargets.remove(player.getUuid());
                continue;
            }

            FriendTargetData data = friendTargets.computeIfAbsent(player.getUuid(),
                    uuid -> new FriendTargetData(player));
            data.friend = player;

            LivingEntity previousTarget = data.targetEntity;

            data.targetEntity = getFriendTarget(player);

            if (data.targetEntity != null && (data.targetEntity.isDead() || !data.targetEntity.isAlive())) {
                data.targetEntity = null;
                if (previousTarget != null) {
                    data.lastTargetTime = System.currentTimeMillis();
                }
            }

            if (previousTarget != null && data.targetEntity == null) {
                data.lastTargetTime = System.currentTimeMillis();
            }
        }

        friendTargets.keySet().removeIf(uuid ->
                mc.world.getPlayers().stream().noneMatch(p -> p.getUuid().equals(uuid)));

        TargetRenderer.updateAnimations(speedMod.getValue());
    }

    private boolean canFriendSeeTarget(AbstractClientPlayerEntity friend, LivingEntity target) {
        if (friend == null || target == null) return false;

        double distance = friend.getPos().distanceTo(target.getPos());
        if (distance > 16.0) return false;

        if (friend.canSee(target)) {
            return VisibleUtils.canBeTargeted(target);
        }

        return false;
    }

    private boolean shouldShowTarget(LivingEntity target) {
        boolean showOnSelf = showOn.isSelected("Self");
        boolean showOnFriends = showOn.isSelected("Friends");

        if (target == mc.player) {
            return showOnSelf;
        }

        if (FriendUtils.isFriend(target)) {
            return showOnFriends;
        }

        return true;
    }

    private LivingEntity getPlayerTarget() {
        TargetRender targetRender = TargetRender.getInstance();
        if (targetRender != null && targetRender.isEnabled()) {
            return targetRender.getTargetEntity();
        }
        return null;
    }

    private LivingEntity getFriendTarget(AbstractClientPlayerEntity friend) {
        float raycastDistance = friend.isCreative() ? 5.3f : 3.3f;

        Vec3d start = friend.getCameraPosVec(tickCounter.getTickDelta(false));
        Vec3d direction = friend.getRotationVec(tickCounter.getTickDelta(false));
        Vec3d end = start.add(direction.multiply(raycastDistance));

        Box box = friend.getBoundingBox().stretch(direction.multiply(raycastDistance)).expand(1.0);

        EntityHitResult result = ProjectileUtil.raycast(
                friend,
                start,
                end,
                box,
                entity -> !entity.isSpectator() && entity.isAlive() && entity instanceof LivingEntity,
                raycastDistance * raycastDistance
        );

        if (result != null && result.getEntity() instanceof LivingEntity target) {
            if (VisibleUtils.canBeTargeted(target)) {
                return target;
            }
        }

        return null;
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
        return false;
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
            default -> null;
        };
    }

    public boolean isFriendTargeting(LivingEntity entity) {
        if (entity == null) return false;

        for (FriendTargetData data : friendTargets.values()) {
            if (data.targetEntity == entity || data.lastTargetEntity == entity) {
                return true;
            }
        }
        return false;
    }

    @FieldDefaults(level = AccessLevel.PRIVATE)
    private static class FriendTargetData {
        AbstractClientPlayerEntity friend;
        LivingEntity targetEntity;
        LivingEntity lastTargetEntity;
        long lastTargetTime;
        final Animation animation = new DecelerateAnimation().setMs(500).setValue(1);

        FriendTargetData(AbstractClientPlayerEntity friend) {
            this.friend = friend;
        }
    }

    private record TargetRenderData(LivingEntity entity, float animationDelta) {
    }
}
