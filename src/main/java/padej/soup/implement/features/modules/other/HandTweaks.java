package padej.soup.implement.features.modules.other;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.compat.ModCompatibility;
import padej.soup.base.util.other.Instance;
import padej.soup.implement.events.item.HandAnimationEvent;
import padej.soup.implement.events.item.HandOffsetEvent;
import padej.soup.implement.events.item.HandScaleEvent;
import padej.soup.implement.events.item.SwingDurationEvent;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.CrossbowItem;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Getter
public class HandTweaks extends Module {

    public static HandTweaks getInstance() {
        return Instance.get(HandTweaks.class);
    }

    BooleanSetting enableSwing = new BooleanSetting("setting.handtweaks.enableswing.name", "setting.handtweaks.enableswing.desc")
            .setValue(false)
            .visible(() -> !ModCompatibility.isHoldMyItemsLoaded());
    SelectSetting swingType = new SelectSetting("setting.handtweaks.swingtype.name", "setting.handtweaks.swingtype.desc")
            .value("Vanilla", "Swipe", "Down", "Smooth", "Power", "Feast", "Custom")
            .selected("Vanilla")
            .visible(() -> enableSwing.isValue() && !ModCompatibility.isHoldMyItemsLoaded());
    ValueSetting swingSpeed = new ValueSetting("setting.handtweaks.swingspeed.name", "setting.handtweaks.swingspeed.desc")
            .setValue(1.0f).range(0.5f, 2.0f)
            .visible(() -> enableSwing.isValue() || ModCompatibility.isHoldMyItemsLoaded());

    ValueSetting customTranslateX = new ValueSetting("setting.handtweaks.customtranslatex.name", "setting.handtweaks.customtranslatex.desc")
            .setValue(0.56f).range(-2.0f, 2.0f)
            .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));
    ValueSetting customTranslateY = new ValueSetting("setting.handtweaks.customtranslatey.name", "setting.handtweaks.customtranslatey.desc")
            .setValue(-0.32f).range(-2.0f, 2.0f)
            .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));
    ValueSetting customTranslateZ = new ValueSetting("setting.handtweaks.customtranslatez.name", "setting.handtweaks.customtranslatez.desc")
            .setValue(-0.72f).range(-2.0f, 2.0f)
            .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));

    ValueSetting customRotateX = new ValueSetting("setting.handtweaks.customrotatex.name", "setting.handtweaks.customrotatex.desc")
            .setValue(0.0f).range(-180.0f, 180.0f)
            .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));
    ValueSetting customRotateY = new ValueSetting("setting.handtweaks.customrotatey.name", "setting.handtweaks.customrotatey.desc")
            .setValue(0.0f).range(-180.0f, 180.0f)
            .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));
    ValueSetting customRotateZ = new ValueSetting("setting.handtweaks.customrotatez.name", "setting.handtweaks.customrotatez.desc")
            .setValue(0.0f).range(-180.0f, 180.0f)
            .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));

    ValueSetting customSwingRotateX = new ValueSetting("setting.handtweaks.customswingrotatex.name", "setting.handtweaks.customswingrotatex.desc")
            .setValue(-60.0f).range(-180.0f, 180.0f)
            .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));
    ValueSetting customSwingRotateY = new ValueSetting("setting.handtweaks.customswingrotatey.name", "setting.handtweaks.customswingrotatey.desc")
            .setValue(0.0f).range(-180.0f, 180.0f)
            .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));
    ValueSetting customSwingRotateZ = new ValueSetting("setting.handtweaks.customswingrotatez.name", "setting.handtweaks.customswingrotatez.desc")
            .setValue(0.0f).range(-180.0f, 180.0f)
            .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));

    ValueSetting mainHandX = new ValueSetting("setting.handtweaks.mainhandx.name", "setting.handtweaks.mainhandx.desc")
            .setValue(0.0f).range(-1.0f, 1.0f);
    ValueSetting mainHandY = new ValueSetting("setting.handtweaks.mainhandy.name", "setting.handtweaks.mainhandy.desc")
            .setValue(0.0f).range(-1.0f, 1.0f);
    ValueSetting mainHandZ = new ValueSetting("setting.handtweaks.mainhandz.name", "setting.handtweaks.mainhandz.desc")
            .setValue(0.0f).range(-2.5f, 2.5f);

    ValueSetting mainHandPitch = new ValueSetting("setting.handtweaks.mainhandpitch.name", "setting.handtweaks.mainhandpitch.desc")
            .setValue(0.0f).range(-180.0f, 180.0f);
    ValueSetting mainHandYaw = new ValueSetting("setting.handtweaks.mainhandyaw.name", "setting.handtweaks.mainhandyaw.desc")
            .setValue(0.0f).range(-180.0f, 180.0f);
    ValueSetting mainHandRoll = new ValueSetting("setting.handtweaks.mainhandroll.name", "setting.handtweaks.mainhandroll.desc")
            .setValue(0.0f).range(-180.0f, 180.0f);

    ValueSetting mainHandScale = new ValueSetting("setting.handtweaks.mainhandscale.name", "setting.handtweaks.mainhandscale.desc")
            .setValue(1.0f).range(0.1f, 2.0f);

    ValueSetting offHandX = new ValueSetting("setting.handtweaks.offhandx.name", "setting.handtweaks.offhandx.desc")
            .setValue(0.0f).range(-1.0f, 1.0f);
    ValueSetting offHandY = new ValueSetting("setting.handtweaks.offhandy.name", "setting.handtweaks.offhandy.desc")
            .setValue(0.0f).range(-1.0f, 1.0f);
    ValueSetting offHandZ = new ValueSetting("setting.handtweaks.offhandz.name", "setting.handtweaks.offhandz.desc")
            .setValue(0.0f).range(-2.5f, 2.5f);

    ValueSetting offHandPitch = new ValueSetting("setting.handtweaks.offhandpitch.name", "setting.handtweaks.offhandpitch.desc")
            .setValue(0.0f).range(-180.0f, 180.0f);
    ValueSetting offHandYaw = new ValueSetting("setting.handtweaks.offhandyaw.name", "setting.handtweaks.offhandyaw.desc")
            .setValue(0.0f).range(-180.0f, 180.0f);
    ValueSetting offHandRoll = new ValueSetting("setting.handtweaks.offhandroll.name", "setting.handtweaks.offhandroll.desc")
            .setValue(0.0f).range(-180.0f, 180.0f);

    ValueSetting offHandScale = new ValueSetting("setting.handtweaks.offhandscale.name", "setting.handtweaks.offhandscale.desc")
            .setValue(1.0f).range(0.1f, 2.0f);

    public HandTweaks() {
        super("module.handtweaks.name", ModuleCategory.OTHER);

        GroupSetting swingGroup = new GroupSetting("group.handtweaks.swing.name", "group.handtweaks.swing.desc", false)
                .settings(enableSwing, swingType, swingSpeed);

        GroupSetting customTranslateGroup = new GroupSetting("group.handtweaks.customtranslate.name", "group.handtweaks.customtranslate.desc", false)
                .settings(customTranslateX, customTranslateY, customTranslateZ)
                .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));

        GroupSetting customRotateGroup = new GroupSetting("group.handtweaks.customrotate.name", "group.handtweaks.customrotate.desc", false)
                .settings(customRotateX, customRotateY, customRotateZ)
                .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));

        GroupSetting customSwingRotateGroup = new GroupSetting("group.handtweaks.customswingrotat.name", "group.handtweaks.customswingrotat.desc", false)
                .settings(customSwingRotateX, customSwingRotateY, customSwingRotateZ)
                .visible(() -> enableSwing.isValue() && swingType.getSelected().equals("Custom"));

        GroupSetting mainPositionGroup = new GroupSetting("group.handtweaks.mainposition.name", "group.handtweaks.mainposition.desc", false)
                .settings(mainHandX, mainHandY, mainHandZ);

        GroupSetting mainRotationGroup = new GroupSetting("group.handtweaks.mainrotation.name", "group.handtweaks.mainrotation.desc", false)
                .settings(mainHandPitch, mainHandYaw, mainHandRoll);

        GroupSetting offPositionGroup = new GroupSetting("group.handtweaks.offposition.name", "group.handtweaks.offposition.desc", false)
                .settings(offHandX, offHandY, offHandZ);

        GroupSetting offRotationGroup = new GroupSetting("group.handtweaks.offrotation.name", "group.handtweaks.offrotation.desc", false)
                .settings(offHandPitch, offHandYaw, offHandRoll);

        if (ModCompatibility.isHoldMyItemsLoaded()) {
            setup(swingSpeed);
        } else {
            setup(swingGroup, customTranslateGroup, customRotateGroup, customSwingRotateGroup,
                    mainPositionGroup, mainRotationGroup, mainHandScale,
                    offPositionGroup, offRotationGroup, offHandScale);
        }
    }

    @EventHandler
    public void onSwingDuration(SwingDurationEvent event) {
        if (!isEnabled() || !enableSwing.isValue()) return;
        event.setAnimation(swingSpeed.getValue());
        event.cancel();
    }

    @EventHandler
    public void onHandScale(HandScaleEvent event) {
        if (!isEnabled()) return;

        Hand hand = event.getHand();

        if (hand.equals(Hand.MAIN_HAND)) {
            if (mainHandScale.getValue() != 1.0f) {
                event.setScale(mainHandScale.getValue());
            }
        } else {
            if (offHandScale.getValue() != 1.0f) {
                event.setScale(offHandScale.getValue());
            }
        }
    }

    @EventHandler
    public void onHandAnimation(HandAnimationEvent event) {
        if (!isEnabled() || !enableSwing.isValue()) {
            return;
        }

        if (!event.getHand().equals(Hand.MAIN_HAND) || swingType.getSelected().equals("Vanilla")) {
            return;
        }

        MatrixStack matrix = event.getMatrices();
        float swingProgress = event.getSwingProgress();
        int i = mc.player.getMainArm().equals(Arm.RIGHT) ? 1 : -1;

        float sin1 = MathHelper.sin(swingProgress * swingProgress * (float) Math.PI);
        float sin2 = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
        float sinSmooth = (float) (Math.sin(swingProgress * Math.PI) * 0.5f);

        switch (swingType.getSelected()) {
            case "Swipe" -> {
                matrix.translate(0.56f * i, -0.32f, -0.72f);
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(60 * i));
                matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-60 * i));
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((sin2 * sin1) * -5));
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees((sin2 * sin1) * -120));
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-60));
            }
            case "Down" -> {
                matrix.translate(i * 0.56f, -0.32f, -0.72f);
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(76 * i));
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(sin2 * -5));
                matrix.multiply(RotationAxis.NEGATIVE_X.rotationDegrees(sin2 * -100));
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(sin2 * -155));
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-100));
            }
            case "Smooth" -> {
                matrix.translate(i * 0.56f, -0.42f, -0.72f);
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) i * (45.0f + sin1 * -20.0f)));
                matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) i * sin2 * -20.0f));
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(sin2 * -80.0f));
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) i * -45.0f));
                matrix.translate(0, -0.1, 0);
            }
            case "Power" -> {
                matrix.translate(i * 0.56f, -0.32f, -0.72f);
                matrix.translate((-sinSmooth * sinSmooth * sin1) * i, 0, 0);
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(61 * i));
                matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(sin2));
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((sin2 * sin1) * -5));
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees((sin2 * sin1) * -30));
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-60));
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(sinSmooth * -60));
            }
            case "Feast" -> {
                matrix.translate(i * 0.56f, -0.32f, -0.72f);
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(30 * i));
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(sin2 * 75 * i));
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(sin2 * -45));
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(30 * i));
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-80));
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(35 * i));
            }
            case "Custom" -> {
                matrix.translate(i * customTranslateX.getValue(), customTranslateY.getValue(), customTranslateZ.getValue());

                if (customRotateX.getValue() != 0.0f) {
                    matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(customRotateX.getValue()));
                }
                if (customRotateY.getValue() != 0.0f) {
                    matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(customRotateY.getValue() * i));
                }
                if (customRotateZ.getValue() != 0.0f) {
                    matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(customRotateZ.getValue() * i));
                }

                if (customSwingRotateX.getValue() != 0.0f) {
                    matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(sin2 * customSwingRotateX.getValue()));
                }
                if (customSwingRotateY.getValue() != 0.0f) {
                    matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(sin2 * customSwingRotateY.getValue() * i));
                }
                if (customSwingRotateZ.getValue() != 0.0f) {
                    matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(sin2 * customSwingRotateZ.getValue() * i));
                }
            }
        }

        event.cancel();
    }

    @EventHandler
    public void onHandOffset(HandOffsetEvent event) {
        if (!isEnabled()) return;

        Hand hand = event.getHand();

        if (hand.equals(Hand.MAIN_HAND) && event.getStack().getItem() instanceof CrossbowItem) {
            return;
        }

        MatrixStack matrix = event.getMatrices();

        if (hand.equals(Hand.MAIN_HAND)) {
            matrix.translate(mainHandX.getValue(), mainHandY.getValue(), mainHandZ.getValue());

            if (mainHandPitch.getValue() != 0.0f) {
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(mainHandPitch.getValue()));
            }
            if (mainHandYaw.getValue() != 0.0f) {
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(mainHandYaw.getValue()));
            }
            if (mainHandRoll.getValue() != 0.0f) {
                matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(mainHandRoll.getValue()));
            }
        } else {
            matrix.translate(offHandX.getValue(), offHandY.getValue(), offHandZ.getValue());

            if (offHandPitch.getValue() != 0.0f) {
                matrix.multiply(RotationAxis.POSITIVE_X.rotationDegrees(offHandPitch.getValue()));
            }
            if (offHandYaw.getValue() != 0.0f) {
                matrix.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(offHandYaw.getValue()));
            }
            if (offHandRoll.getValue() != 0.0f) {
                matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(offHandRoll.getValue()));
            }
        }
    }
}
