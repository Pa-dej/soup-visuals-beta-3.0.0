package padej.soup.implement.features.modules.other;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.ColorSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.MultiColorSetting;
import padej.soup.api.feature.module.setting.implement.MultiSelectSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.other.Instance;

public class Trinket extends Module {

    public static Trinket getInstance() {
        return Instance.get(Trinket.class);
    }

    @Getter
    private final ValueSetting gravity = new ValueSetting("setting.trinket.gravity.name", "setting.trinket.gravity.desc")
            .setValue(0.5f).range(0.0f, 2.0f);

    @Getter
    private final ValueSetting weight = new ValueSetting("setting.trinket.weight.name", "setting.trinket.weight.desc")
            .setValue(1.0f).range(0.0f, 1.5f);

    @Getter
    private final ValueSetting friction = new ValueSetting("setting.trinket.friction.name", "setting.trinket.friction.desc")
            .setValue(0.98f).range(0.8f, 1.0f);

    @Getter
    private final ValueSetting bounce = new ValueSetting("setting.trinket.bounce.name", "setting.trinket.bounce.desc")
            .setValue(0.7f).range(0.0f, 1.0f);

    @Getter
    private final ValueSetting groundFriction = new ValueSetting("setting.trinket.groundfriction.name", "setting.trinket.groundfriction.desc")
            .setValue(0.9f).range(0.7f, 1.0f);

    @Getter
    private final BooleanSetting enableTrail = new BooleanSetting("setting.trinket.enabletrail.name", "setting.trinket.enabletrail.desc")
            .setValue(true);

    @Getter
    private final SelectSetting trailColorMode = new SelectSetting("setting.trinket.trailcolormode.name", "setting.trinket.trailcolormode.desc")
            .value("Sync", "Custom").selected("Sync")
            .visible(enableTrail::isValue);

    @Getter
    private final ColorSetting trailColor = new ColorSetting("setting.trinket.trailcolor.name", "setting.trinket.trailcolor.desc")
            .value(0xFFFFFFFF)
            .visible(() -> enableTrail.isValue() && trailColorMode.isSelected("Custom"));

    @Getter
    private final ValueSetting minSpeed = new ValueSetting("setting.trinket.minspeed.name", "setting.trinket.minspeed.desc")
            .setValue(0.5f).range(0.1f, 5.0f)
            .visible(enableTrail::isValue);

    @Getter
    private final ValueSetting trailLength = new ValueSetting("setting.trinket.traillength.name", "setting.trinket.traillength.desc")
            .setValue(15).range(5, 30)
            .visible(enableTrail::isValue);

    @Getter
    private final ValueSetting trailSizeModifier = new ValueSetting("setting.trinket.trailsizemodifier.name", "setting.trinket.trailsizemodifier.desc")
            .setValue(1.0f).range(0.5f, 2.0f)
            .visible(enableTrail::isValue);

    @Getter
    private final SelectSetting iconType = new SelectSetting("setting.trinket.icontype.name", "setting.trinket.icontype.desc")
            .value("Atom", "Ball", "Banana", "Cat", "Donut", "Flame", "Flower", "Gem", "Ghost", "MCTiers")
            .selected("Atom");

    @Getter
    private final SelectSetting iconColorMode = new SelectSetting("setting.trinket.iconcolormode.name", "setting.trinket.iconcolormode.desc")
            .value("Sync", "Custom").selected("Sync");

    @Getter
    private final ColorSetting iconColor = new ColorSetting("setting.trinket.iconcolor.name", "setting.trinket.iconcolor.desc")
            .value(0xFFFFFFFF)
            .visible(() -> iconColorMode.isSelected("Custom"));

    @Getter
    private final ValueSetting iconSize = new ValueSetting("setting.trinket.iconsize.name", "setting.trinket.iconsize.desc")
            .setValue(16).range(8, 32);

    @Getter
    private final SelectSetting soundType = new SelectSetting("setting.trinket.soundtype.name", "setting.trinket.soundtype.desc")
            .value("Default", "8Bit", "Glass", "DrumBass", "AimBooster", "Plastic", "Blip", "Pop")
            .selected("Default");

    @Getter
    private final ValueSetting soundVolume = new ValueSetting("setting.trinket.soundvolume.name", "setting.trinket.soundvolume.desc")
            .setValue(1.0f).range(0.0f, 2.0f);

    @Getter
    private final BooleanSetting enableParticles = new BooleanSetting("setting.trinket.enableparticles.name", "setting.trinket.enableparticles.desc")
            .setValue(true);

    @Getter
    private final MultiSelectSetting particleMode = new MultiSelectSetting("setting.trinket.particlemode.name", "setting.trinket.particlemode.desc")
            .value("Stars", "Hearts", "Bloom", "Glyph", "Things", "Blink", "Coron", "Dollar", "Flame", "Geometric", "Snowflake", "Logo", "Virus", "SoupAPI Old", "Sword", "Cube", "Pyramid", "Network2D")
            .selected("Bloom", "Stars");

    @Getter
    private final ValueSetting particleCount = new ValueSetting("setting.trinket.particlecount.name", "setting.trinket.particlecount.desc")
            .setValue(7).range(1, 20);

    @Getter
    private final ValueSetting particleSize = new ValueSetting("setting.trinket.particlesize.name", "setting.trinket.particlesize.desc")
            .setValue(6).range(4, 10);

    @Getter
    private final ValueSetting particleSpeed = new ValueSetting("setting.trinket.particlespeed.name", "setting.trinket.particlespeed.desc")
            .setValue(3.0f).range(1.0f, 10.0f);

    @Getter
    private final ValueSetting particleMaxRadius = new ValueSetting("setting.trinket.particlemaxradius.name", "setting.trinket.particlemaxradius.desc")
            .setValue(50.0f).range(20.0f, 100.0f);

    @Getter
    private final ValueSetting particleLifetime = new ValueSetting("setting.trinket.particlelifetime.name", "setting.trinket.particlelifetime.desc")
            .setValue(2.0f).range(0.5f, 5.0f);

    @Getter
    private final SelectSetting particleColorMode = new SelectSetting("setting.trinket.particlecolormode.name", "setting.trinket.particlecolormode.desc")
            .value("Sync", "Custom").selected("Sync");

    @Getter
    private final SelectSetting particleColorCount = new SelectSetting("setting.trinket.particlecolorcount.name", "setting.trinket.particlecolorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> particleColorMode.isSelected("Custom"));

    @Getter
    private final MultiColorSetting particleColors = new MultiColorSetting("setting.trinket.particlecolors.name", "setting.trinket.particlecolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> particleColorMode.isSelected("Custom"));

    @Getter
    private final SelectSetting particleColorAnimation = new SelectSetting("setting.trinket.particlecoloranimation.name", "setting.trinket.particlecoloranimation.desc")
            .value("Wave", "Vertex").selected("Wave")
            .visible(() -> particleColorMode.isSelected("Custom"));

    @Getter
    private final ValueSetting linkDistance = new ValueSetting("setting.trinket.linkdistance.name", "setting.trinket.linkdistance.desc")
            .setValue(50.0f).range(10.0f, 150.0f);

    @Getter
    private final ValueSetting maxLinks = new ValueSetting("setting.trinket.maxlinks.name", "setting.trinket.maxlinks.desc")
            .setValue(3).range(1, 10);

    public int[] getCustomColors() {
        if (!particleColorMode.isSelected("Custom")) {
            return null;
        }

        return switch (particleColorCount.getSelected()) {
            case "Solo" -> new int[]{particleColors.getColor1().getColor()};
            case "Duo" -> new int[]{particleColors.getColor1().getColor(), particleColors.getColor2().getColor()};
            case "Triple" -> new int[]{particleColors.getColor1().getColor(), particleColors.getColor2().getColor(), particleColors.getColor3().getColor()};
            case "Quartet" -> particleColors.getColorValues();
            default -> null;
        };
    }

    public Trinket() {
        super("module.trinket.name", ModuleCategory.OTHER);

        GroupSetting physicsGroup = new GroupSetting("group.trinket.physics.name", "group.trinket.physics.desc", false)
                .settings(gravity, weight, friction, bounce, groundFriction);

        GroupSetting trailGroup = new GroupSetting("group.trinket.trail.name", "group.trinket.trail.desc", false)
                .settings(enableTrail, trailColorMode, trailColor, minSpeed, trailLength, trailSizeModifier);

        GroupSetting appearanceGroup = new GroupSetting("group.trinket.appearance.name", "group.trinket.appearance.desc", false)
                .settings(iconType, iconColorMode, iconColor, iconSize);

        GroupSetting soundGroup = new GroupSetting("group.trinket.sound.name", "group.trinket.sound.desc", false)
                .settings(soundType, soundVolume);

        GroupSetting particleColorGroup = new GroupSetting("group.trinket.particlecolor.name", "group.trinket.particlecolor.desc", false)
                .settings(particleColorMode, particleColorCount, particleColors, particleColorAnimation)
                .visible(() -> enableParticles.isValue());

        GroupSetting networkGroup = new GroupSetting("group.trinket.network.name", "group.trinket.network.desc", false)
                .settings(linkDistance, maxLinks)
                .visible(() -> enableParticles.isValue() && particleMode.getSelected().contains("Network2D"));

        GroupSetting particleGroup = new GroupSetting("group.trinket.particles.name", "group.trinket.particles.desc", false)
                .settings(enableParticles, particleMode, particleCount, particleSize, particleSpeed, particleMaxRadius, particleLifetime)
                .visible(() -> enableParticles.isValue());

        setup(physicsGroup, trailGroup, appearanceGroup, soundGroup, particleGroup, particleColorGroup, networkGroup);
    }
}
