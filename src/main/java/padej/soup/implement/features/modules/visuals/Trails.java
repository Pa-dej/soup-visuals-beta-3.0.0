package padej.soup.implement.features.modules.visuals;

import lombok.Getter;
import padej.soup.api.accessor.IEntity;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.repository.friend.FriendUtils;
import padej.soup.base.QuickImports;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.entity.VisibleUtils;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.render.TrailRenderer;
import padej.soup.core.server.ServerConfigManager;
import padej.soup.core.server.ServerLimitCfg;
import padej.soup.implement.events.player.TickEvent;
import padej.soup.implement.events.render.WorldRenderEvent;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

import java.awt.*;
import java.util.List;

public class Trails extends Module {

    public static Trails getInstance() {
        return Instance.get(Trails.class);
    }

    private long lastTrailUpdateTime = 0;

    @Getter
    private final SelectSetting colorMode = new SelectSetting("setting.trails.colormode.name", "setting.trails.colormode.desc")
            .value("Sync", "Custom").selected("Sync");
    private final SelectSetting customColorsCount = new SelectSetting("setting.trails.colorcount.name", "setting.trails.colorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> colorMode.isSelected("Custom"));
    private final MultiColorSetting customColors = new MultiColorSetting("setting.trails.gradientcolors.name", "setting.trails.gradientcolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> colorMode.isSelected("Custom"));
    @Getter
    private final SelectSetting colorAnimation = new SelectSetting("setting.trails.coloranimation.name", "setting.trails.coloranimation.desc")
            .value("Wave", "Vertex").selected("Wave")
            .visible(() -> colorMode.isSelected("Custom"));

    private final SelectSetting players = new SelectSetting("setting.trails.players.name", "setting.trails.players.desc")
            .value("Trail", "Tail", "None").selected("Trail");

    private final BooleanSetting friends = new BooleanSetting("setting.trails.friends.name", "setting.trails.friends.desc")
            .setValue(false).visible(() -> !players.isSelected("None"));
    private final BooleanSetting onlyF5 = new BooleanSetting("setting.trails.onlyf5.name", "setting.trails.onlyf5.desc")
            .setValue(false).visible(() -> players.isSelected("Trail"));

    @Getter
    private final SelectSetting style = new SelectSetting("setting.trails.style.name", "setting.trails.style.desc")
            .value("Solid", "Faded", "Invert").selected("Solid")
            .visible(() -> players.isSelected("Trail"));
    @Getter
    private final BooleanSetting renderHalf = new BooleanSetting("setting.trails.renderhalf.name", "setting.trails.renderhalf.desc")
            .setValue(false).visible(() -> players.isSelected("Trail"));
    @Getter
    private final ValueSetting alphaFactor = new ValueSetting("setting.trails.alphafactor.name", "setting.trails.alphafactor.desc")
            .setValue(50f).range(0f, 100f)
            .visible(() -> players.isSelected("Trail") && style.isSelected("Invert"));
    @Getter
    private final ValueSetting trailAlpha = new ValueSetting("setting.trails.alpha.name", "setting.trails.alpha.desc")
            .setValue(100f).range(0f, 100f)
            .visible(() -> players.isSelected("Trail"));

    @Getter
    private final ValueSetting down = new ValueSetting("setting.trails.down.name", "setting.trails.down.desc").setValue(0).range(-1.0f, 1.0f);
    @Getter
    private final ValueSetting height = new ValueSetting("setting.trails.height.name", "setting.trails.height.desc")
            .setValue(100).range(10, 100)
            .visible(() -> players.isSelected("Trail"));
    @Getter
    private final ValueSetting trailDuration = new ValueSetting("setting.trails.duration.name", "setting.trails.duration.desc")
            .setValue(1.5f).range(1.0f, 4.0f)
            .visible(() -> players.isSelected("Trail"));
    private final BooleanSetting debugLines = new BooleanSetting("setting.trails.debuglines.name", "setting.trails.debuglines.desc")
            .setValue(false);
    @Getter
    private final ValueSetting lineWidth = new ValueSetting("setting.trails.linewidth.name", "setting.trails.linewidth.desc")
            .setValue(3.0f).range(1.5f, 5.0f).visible(debugLines::isValue);

    public Trails() {
        super("module.trails.name", ModuleCategory.VISUALS);
        GroupSetting colorGroup = new GroupSetting("group.trails.colors.name", "group.trails.colors.desc", false)
                .settings(colorMode, customColorsCount, customColors, colorAnimation);
        GroupSetting renderGroup = new GroupSetting("group.trails.render.name", "group.trails.render.desc", false)
                .settings(players, friends, onlyF5);
        GroupSetting styleGroup = new GroupSetting("group.trails.style.name", "group.trails.style.desc", false)
                .settings(style, renderHalf, alphaFactor, trailAlpha).visible(() -> players.isSelected("Trail"));
        GroupSetting dimensionGroup = new GroupSetting("group.trails.dimensions.name", "group.trails.dimensions.desc", false)
                .settings(down, height, trailDuration, debugLines, lineWidth).visible(() -> players.isSelected("Trail"));
        setup(colorGroup, renderGroup, styleGroup, dimensionGroup);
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

    @EventHandler
    public void onTick(TickEvent event) {
        if (players.isSelected("Tail")) {
            updateTrails();
        }

        if (!players.isSelected("None")) {
            cleanupExpiredTrails();
        }
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent event) {
        MatrixStack stack = event.getStack();

        if (players.isSelected("Trail")) {
            long currentTime = System.currentTimeMillis();
            long frameDuration = currentTime - lastTrailUpdateTime;

            if (frameDuration > 0) {
                lastTrailUpdateTime = currentTime;
                updateTrails();
            }

            queuePlayerTrails(stack);
        } else if (players.isSelected("Tail")) {
            queuePlayerTails(stack);
        }

        TrailRenderer.renderBatches();
    }

    private void queuePlayerTrails(MatrixStack stack) {
        Vec3d cameraPos = mc.gameRenderer.getCamera().getPos();
        double maxRenderDistSq = 64 * 64;

        mc.world.getPlayers().stream()
                .filter(entity -> {
                    if (entity == mc.player) {
                        return !onlyF5.isValue() || !mc.options.getPerspective().isFirstPerson();
                    }
                    return friends.isValue() && FriendUtils.isFriend(entity);
                })
                .filter(entity -> {
                    double distSq = entity.squaredDistanceTo(cameraPos);
                    return distSq <= maxRenderDistSq;
                })
                .filter(entity -> {
                    return !entity.isGliding() || ServerLimitCfg.showElytraTrail();
                })
                .filter(entity -> {
                    VisibleUtils.VisibilityLevel level =
                        VisibleUtils.getVisibilityLevel(entity);
                    return ServerConfigManager.showTrails(level.name());
                })
                .map(entity -> ((IEntity) entity).getTrails())
                .filter(trails -> !trails.isEmpty())
                .forEach(trails -> {
                    TrailRenderer.queueTrails(stack, trails, this);

                    if (debugLines.isValue()) {
                        TrailRenderer.queueDebugLines(stack, trails, this);
                    }
                });
    }

    private void queuePlayerTails(MatrixStack stack) {
        Vec3d cameraPos = mc.gameRenderer.getCamera().getPos();
        double maxRenderDistSq = 64 * 64;

        mc.world.getPlayers().stream()
                .filter(entity -> {
                    if (entity == mc.player) {
                        return !mc.options.getPerspective().isFirstPerson();
                    }
                    return friends.isValue() && FriendUtils.isFriend(entity);
                })
                .filter(entity -> {
                    double distSq = entity.squaredDistanceTo(cameraPos);
                    return distSq <= maxRenderDistSq;
                })
                .filter(entity -> {
                    return !entity.isGliding() || ServerLimitCfg.showElytraTrail();
                })
                .filter(entity -> {
                    VisibleUtils.VisibilityLevel level =
                        VisibleUtils.getVisibilityLevel(entity);
                    return ServerConfigManager.showTrails(level.name());
                })
                .map(entity -> ((IEntity) entity).getTrails())
                .filter(trails -> !trails.isEmpty())
                .forEach(trails -> TrailRenderer.queueTails(stack, trails, this));
    }

    private void updateTrails() {
        Color c;
        if (colorMode.isSelected("Custom")) {
            int[] colors = getCustomColors();
            c = new Color(colors != null && colors.length > 0 ? colors[0] : 0xFFFFFFFF);
        } else {
            c = new Color(ColorUtil.getClientColor());
        }

        mc.world.getPlayers().forEach(player -> {
            List<Trail> trails = ((IEntity) player).getTrails();

            boolean shouldCreateTrail = false;

            if (player.isGliding() && !ServerLimitCfg.showElytraTrail()) {
                return;
            }

            VisibleUtils.VisibilityLevel level =
                VisibleUtils.getVisibilityLevel(player);
            if (!ServerConfigManager.showTrails(level.name())) {
                return;
            }

            if (player != mc.player && (player.getPos().getZ() != player.prevZ || player.getPos().getX() != player.prevX)) {
                if (friends.isValue() && FriendUtils.isFriend(player)) {
                    shouldCreateTrail = true;
                }
            }

            if (player == mc.player && (mc.player.getVelocity().x != 0 || mc.player.getVelocity().z != 0)
                    && (!onlyF5.isValue() || !mc.options.getPerspective().isFirstPerson())) {
                shouldCreateTrail = true;
            }

            if (shouldCreateTrail) {
                Vec3d interpolatedPos = MathUtil.interpolate(player);
                Vec3d lastPos = trails.isEmpty() ? new Vec3d(player.prevX, player.prevY, player.prevZ) : trails.getLast().currentPos;
                long lifetime = (long) trailDuration.getValue() * 1000L;

                double distance = lastPos.distanceTo(interpolatedPos);

                int subdivisions = Math.max(1, (int) Math.ceil(distance * 3.0));
                subdivisions = Math.min(subdivisions, 10);

                for (int sub = 0; sub < subdivisions; sub++) {
                    float t = (float) sub / subdivisions;
                    float nextT = (float) (sub + 1) / subdivisions;

                    Vec3d subFrom = new Vec3d(
                            lastPos.x + (interpolatedPos.x - lastPos.x) * t,
                            lastPos.y + (interpolatedPos.y - lastPos.y) * t,
                            lastPos.z + (interpolatedPos.z - lastPos.z) * t
                    );

                    Vec3d subTo = new Vec3d(
                            lastPos.x + (interpolatedPos.x - lastPos.x) * nextT,
                            lastPos.y + (interpolatedPos.y - lastPos.y) * nextT,
                            lastPos.z + (interpolatedPos.z - lastPos.z) * nextT
                    );

                    trails.add(new Trail(
                            subFrom,
                            subTo,
                            c,
                            player.getHeight(),
                            lifetime
                    ));
                }
            }
        });
    }

    private void cleanupExpiredTrails() {
        mc.world.getPlayers().forEach(player -> {
            List<Trail> trails = ((IEntity) player).getTrails();
            trails.removeIf(Trail::shouldRemove);
        });
    }

    public static class Trail implements QuickImports {
        private final Vec3d prevPos;
        public Vec3d currentPos;
        private final Color color;
        public final float entityHeight;

        private final long creationTime;
        private final long maxLifetime;

        private long lastCacheTime = -1;
        private float cachedProgress = 0;
        private float cachedAlpha = 1.0f;

        public Trail(Vec3d from, Vec3d to, Color color, float entityHeight, long maxLifetimeMs) {
            this.prevPos = from;
            this.currentPos = to;
            this.color = color;
            this.entityHeight = entityHeight;
            this.creationTime = System.currentTimeMillis();
            this.maxLifetime = maxLifetimeMs;
        }

        public Vec3d interpolate(float pt) {
            double x = prevPos.x + ((currentPos.x - prevPos.x) * pt);
            double y = prevPos.y + ((currentPos.y - prevPos.y) * pt);
            double z = prevPos.z + ((currentPos.z - prevPos.z) * pt);
            return new Vec3d(x, y, z);
        }

        public Color color() {
            return color;
        }

        private void updateCache() {
            long currentTime = System.currentTimeMillis();
            if (currentTime != lastCacheTime) {
                lastCacheTime = currentTime;
                long age = currentTime - creationTime;
                cachedProgress = Math.min(1.0f, (float) age / (float) maxLifetime);
                cachedAlpha = 1.0f - cachedProgress;
            }
        }

        public float getProgress() {
            updateCache();
            return cachedProgress;
        }

        public float getAlpha() {
            updateCache();
            return cachedAlpha;
        }

        public boolean shouldRemove() {
            return System.currentTimeMillis() - creationTime >= maxLifetime;
        }
    }
}
