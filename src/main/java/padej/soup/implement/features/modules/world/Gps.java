package padej.soup.implement.features.modules.world;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.ColorSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.localization.LocalizationManager;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.ProjectionUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.implement.events.player.TickEvent;
import padej.soup.implement.events.render.DrawEvent;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import static com.mojang.brigadier.Command.SINGLE_SUCCESS;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Gps extends Module {

    public static Gps getInstance() {
        return Instance.get(Gps.class);
    }

    final Animation radiusAnim = new DecelerateAnimation().setMs(150).setValue(12);
    BlockPos targetPos = null;
    boolean ignoreY = false;

    final SelectSetting anchorType = new SelectSetting("setting.gps.anchor.name", "setting.gps.anchor.desc")
            .value("Point", "Crosshair").selected("Point");

    final SelectSetting arrowType = new SelectSetting("setting.gps.arrowtype.name", "setting.gps.arrowtype.desc")
            .value("Fill", "Outline").selected("Fill");
    final ValueSetting arrowSize = new ValueSetting("setting.gps.arrowsize.name", "setting.gps.arrowsize.desc")
            .setValue(16).range(8, 32);
    final ValueSetting radiusSetting = new ValueSetting("setting.gps.arrowradius.name", "setting.gps.arrowradius.desc")
            .setValue(50).range(30, 100);
    final ValueSetting markerSize = new ValueSetting("setting.gps.markersize.name", "setting.gps.markersize.desc")
            .setValue(16).range(8, 32);

    final BooleanSetting showDistance = new BooleanSetting("setting.gps.showdistance.name", "setting.gps.showdistance.desc")
            .setValue(false);
    final SelectSetting distancePosition = new SelectSetting("setting.gps.distanceposition.name", "setting.gps.distanceposition.desc")
            .value("Arrow", "Location Icon").selected("Arrow");
    final SelectSetting distanceTextPosition = new SelectSetting("setting.gps.distancetextposition.name", "setting.gps.distancetextposition.desc")
            .value("Above", "Follow", "Bottom").selected("Bottom")
            .visible(() -> showDistance.isValue() && distancePosition.isSelected("Arrow") && anchorType.isSelected("Point"));
    final ColorSetting distanceColor = new ColorSetting("setting.gps.distancecolor.name", "setting.gps.distancecolor.desc")
            .value(0xFF_FFFFFF);

    final BooleanSetting showBeam = new BooleanSetting("setting.gps.showbeam.name", "setting.gps.showbeam.desc")
            .setValue(true);

    final BooleanSetting autoDelete = new BooleanSetting("setting.gps.autodelete.name", "setting.gps.autodelete.desc")
            .setValue(false);
    final ValueSetting autoDeleteDistance = new ValueSetting("setting.gps.autodeletedistance.name", "setting.gps.autodeletedistance.desc")
            .setValue(5).range(1, 10)
            .visible(autoDelete::isValue);

    public Gps() {
        super("module.gps.name", ModuleCategory.WORLD);
        GroupSetting arrowGroup = new GroupSetting("group.gps.arrow.name", "group.gps.arrow.desc", false)
                .settings(arrowType, arrowSize, radiusSetting);
        GroupSetting markerGroup = new GroupSetting("group.gps.marker.name", "group.gps.marker.desc", false)
                .settings(showBeam, markerSize);
        GroupSetting distanceGroup = new GroupSetting("group.gps.distance.name", "group.gps.distance.desc", false)
                .settings(showDistance, distancePosition, distanceTextPosition, distanceColor);
        GroupSetting autoDeleteGroup = new GroupSetting("group.gps.autodelete.name", "group.gps.autodelete.desc", false)
                .settings(autoDelete, autoDeleteDistance);
        setup(anchorType, arrowGroup, markerGroup, distanceGroup, autoDeleteGroup);
        registerCommands();
    }

    private void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(ClientCommandManager.literal("gps")
                .then(ClientCommandManager.literal("clear")
                        .executes(context -> {
                            targetPos = null;
                            ignoreY = false;
                            String message = LocalizationManager.getInstance().get("message.gps.cleared");
                            context.getSource().sendFeedback(Text.of("§a" + message));
                            return SINGLE_SUCCESS;
                        }))
                .then(ClientCommandManager.argument("x", IntegerArgumentType.integer())
                        .then(ClientCommandManager.argument("y", IntegerArgumentType.integer())
                                .then(ClientCommandManager.argument("z", IntegerArgumentType.integer())
                                        .executes(context -> {
                                            int x = IntegerArgumentType.getInteger(context, "x");
                                            int y = IntegerArgumentType.getInteger(context, "y");
                                            int z = IntegerArgumentType.getInteger(context, "z");
                                            targetPos = new BlockPos(x, y, z);
                                            ignoreY = false;
                                            String message = LocalizationManager.getInstance().getFormatted("message.gps.set", x, y, z);
                                            context.getSource().sendFeedback(Text.of("§a" + message));
                                            return SINGLE_SUCCESS;
                                        }))
                                .executes(context -> {
                                    int x = IntegerArgumentType.getInteger(context, "x");
                                    int z = IntegerArgumentType.getInteger(context, "y");
                                    targetPos = new BlockPos(x, 0, z);
                                    ignoreY = true;
                                    String message = LocalizationManager.getInstance().getFormatted("message.gps.setnoheight", x, z);
                                    context.getSource().sendFeedback(Text.of("§a" + message));
                                    return SINGLE_SUCCESS;
                                })))));
    }

    @EventHandler
    public void onTick(TickEvent e) {
        radiusAnim.setDirection(mc.player.isSprinting() ? Direction.FORWARDS : Direction.BACKWARDS);

        if (autoDelete.isValue() && targetPos != null) {
            float distance = getDistanceToTarget();
            if (distance <= autoDeleteDistance.getValue()) {
                targetPos = null;
                ignoreY = false;
                if (mc.player != null) {
                    String message = LocalizationManager.getInstance().get("message.gps.targetreached");
                    mc.player.sendMessage(Text.of("§a" + message), false);
                }
            }
        }
    }

    @EventHandler
    public void onDraw(DrawEvent e) {
        if (targetPos == null) return;

        MatrixStack matrix = e.getDrawContext().getMatrices();
        float middleW = mc.getWindow().getScaledWidth() / 2f;
        float middleH = mc.getWindow().getScaledHeight() / 2f;
        float size = arrowSize.getValue();

        float anchorX, anchorY, posY, radius;

        if (anchorType.isSelected("Point")) {
            anchorX = middleW;
            anchorY = middleH / 2f;
            posY = anchorY;
        } else {
            anchorX = middleW;
            anchorY = middleH;
            radius = radiusSetting.getValue() + radiusAnim.getOutput().floatValue();
            posY = anchorY - radius;
        }

        if (!mc.options.hudHidden && mc.options.getPerspective().equals(Perspective.FIRST_PERSON)) {
            float yaw = getRotationToTarget() - getInterpolatedYaw();

            RenderSystem.enableBlend();
            RenderSystem.disableCull();
            RenderSystem.disableDepthTest();
            RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_CONSTANT_ALPHA);
            RenderSystem.setShaderTexture(0, getArrowTexture());
            RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

            BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

            int color = ColorUtil.getClientColor();

            matrix.push();
            matrix.translate(anchorX, anchorY, 0.0F);
            matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(yaw));
            matrix.translate(-anchorX, -anchorY, 0.0F);

            Matrix4f matrix4f = matrix.peek().getPositionMatrix();

            buffer.vertex(matrix4f, anchorX - (size / 2f), posY + size, 0)
                    .texture(0f, 1f)
                    .color(ColorUtil.multAlpha(ColorUtil.multDark(color, 0.4F), 0.5F));
            buffer.vertex(matrix4f, anchorX + size / 2f, posY + size, 0)
                    .texture(1f, 1f)
                    .color(ColorUtil.multAlpha(ColorUtil.multDark(color, 0.4F), 0.5F));
            buffer.vertex(matrix4f, anchorX + size / 2f, posY, 0)
                    .texture(1f, 0)
                    .color(color);
            buffer.vertex(matrix4f, anchorX - (size / 2f), posY, 0)
                    .texture(0, 0)
                    .color(color);

            BufferRenderer.drawWithGlobalProgram(buffer.end());

            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();

            if (showDistance.isValue() && distancePosition.isSelected("Arrow")) {
                renderDistanceOnArrow(matrix, anchorX, anchorY, posY, size, yaw);
            }

            matrix.pop();
        }

        if (showBeam.isValue()) {
            renderLocationIcon(matrix);
        }
    }

    private void renderDistanceOnArrow(MatrixStack matrix, float anchorX, float anchorY, float posY, float size, float yaw) {
        float distance = getDistanceToTarget();
        String distanceText = String.format("%.1fm", distance);
        float textWidth = mc.textRenderer.getWidth(distanceText);

        if (anchorType.isSelected("Point")) {
            float textX = anchorX - textWidth / 2f;
            float textY;

            switch (distanceTextPosition.getSelected()) {
                case "Above" -> {
                    textY = posY - 10;
                    Fonts.getSize(15, Fonts.Type.INTER_BOLD).drawString(matrix, distanceText, textX, textY, distanceColor.getColor());
                }
                case "Follow" -> {
                    textY = posY + size + 4;
                    Fonts.getSize(15, Fonts.Type.INTER_BOLD).drawString(matrix, distanceText, textX, textY, distanceColor.getColor());
                }
                case "Bottom" -> {
                    matrix.pop();
                    textY = posY + size + 4;
                    Fonts.getSize(15, Fonts.Type.INTER_BOLD).drawString(matrix, distanceText, textX, textY, distanceColor.getColor());
                    matrix.push();
                    matrix.translate(anchorX, anchorY, 0.0F);
                    matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(yaw));
                    matrix.translate(-anchorX, -anchorY, 0.0F);
                }
            }
        } else {
            float textX = anchorX - textWidth / 2f;
            float textY = posY + size + 4;
            Fonts.getSize(15, Fonts.Type.INTER_BOLD).drawString(matrix, distanceText, textX, textY, distanceColor.getColor());
        }
    }

    private void renderLocationIcon(MatrixStack matrix) {
        float yOffset = mc.player.getHeight() / 2f;

        double targetY;
        if (ignoreY) {
            targetY = MathHelper.lerp(mc.getRenderTickCounter().getTickDelta(false),
                    mc.player.prevY + yOffset,
                    mc.player.getY() + yOffset);
        } else {
            targetY = targetPos.getY() + 0.5;
        }

        Vec3d targetWorldPos = new Vec3d(
                targetPos.getX() + 0.5,
                targetY,
                targetPos.getZ() + 0.5
        );

        Vec3d screenPos = ProjectionUtil.worldSpaceToScreenSpace(targetWorldPos);

        if (screenPos.z > 0) {
            float screenWidth = mc.getWindow().getScaledWidth();
            float screenHeight = mc.getWindow().getScaledHeight();
            float margin = 100f;
            if (screenPos.x >= -margin && screenPos.x <= screenWidth + margin &&
                    screenPos.y >= -margin && screenPos.y <= screenHeight + margin) {

                float size = markerSize.getValue();
                float x = (float) screenPos.x;
                float y = (float) screenPos.y;

                RenderSystem.enableBlend();
                RenderSystem.disableCull();
                RenderSystem.disableDepthTest();
                RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_CONSTANT_ALPHA);
                RenderSystem.setShaderTexture(0, Identifier.of("textures/loc.png"));
                RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

                BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

                int color = ColorUtil.getClientColor();

                matrix.push();
                matrix.translate(x, y, 0.0F);
                matrix.translate(-x, -y, 0.0F);

                Matrix4f matrix4f = matrix.peek().getPositionMatrix();

                buffer.vertex(matrix4f, x - (size / 2f), y + size, 0)
                        .texture(0f, 1f)
                        .color(ColorUtil.multAlpha(ColorUtil.multDark(color, 0.4F), 0.5F));
                buffer.vertex(matrix4f, x + size / 2f, y + size, 0)
                        .texture(1f, 1f)
                        .color(ColorUtil.multAlpha(ColorUtil.multDark(color, 0.4F), 0.5F));
                buffer.vertex(matrix4f, x + size / 2f, y, 0)
                        .texture(1f, 0)
                        .color(color);
                buffer.vertex(matrix4f, x - (size / 2f), y, 0)
                        .texture(0, 0)
                        .color(color);

                BufferRenderer.drawWithGlobalProgram(buffer.end());

                RenderSystem.enableDepthTest();
                RenderSystem.enableCull();
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableBlend();

                if (showDistance.isValue() && distancePosition.isSelected("Location Icon")) {
                    float distance = getDistanceToTarget();
                    String distanceText = String.format("%.1fm", distance);

                    float textWidth = mc.textRenderer.getWidth(distanceText);
                    float textX = x - textWidth / 2f;
                    float textY = y + size + 4;

                    Fonts.getSize(15, Fonts.Type.INTER_BOLD).drawString(matrix, distanceText, textX, textY, distanceColor.getColor());
                }

                matrix.pop();
            }
        }
    }

    private float getRotationToTarget() {
        float tickDelta = mc.getRenderTickCounter().getTickDelta(false);

        double playerX = MathHelper.lerp(tickDelta, mc.player.prevX, mc.player.getX());
        double playerZ = MathHelper.lerp(tickDelta, mc.player.prevZ, mc.player.getZ());

        double x = targetPos.getX() - playerX;
        double z = targetPos.getZ() - playerZ;

        return (float) -(Math.atan2(x, z) * (180 / Math.PI));
    }

    private float getInterpolatedYaw() {
        float tickDelta = mc.getRenderTickCounter().getTickDelta(false);
        return MathHelper.lerp(tickDelta, mc.player.prevYaw, mc.player.getYaw());
    }

    private float getDistanceToTarget() {
        float tickDelta = mc.getRenderTickCounter().getTickDelta(false);

        double playerX = MathHelper.lerp(tickDelta, mc.player.prevX, mc.player.getX());
        double playerZ = MathHelper.lerp(tickDelta, mc.player.prevZ, mc.player.getZ());

        double dx = targetPos.getX() - playerX;
        double dz = targetPos.getZ() - playerZ;

        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    public Identifier getArrowTexture() {
        return switch (this.arrowType.getSelected()) {
            case "Fill" -> Identifier.of("textures/arrows/arrow_fill.png");
            case "Outline" -> Identifier.of("textures/arrows/arrow_outline.png");
            default -> null;
        };
    }
}