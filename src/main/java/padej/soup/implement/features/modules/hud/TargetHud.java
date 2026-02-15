package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.base.util.other.Instance;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TargetHud extends Module {

    public static TargetHud getInstance() {
        return Instance.get(TargetHud.class);
    }

    public SelectSetting style = new SelectSetting("setting.targethud.style.name", "setting.targethud.style.desc")
            .value("Default", "Round").selected("Default");
    public SelectSetting displayMode = new SelectSetting("setting.targethud.displaymode.name", "setting.targethud.displaymode.desc")
            .value("2D", "3D").selected("2D");
    public ValueSetting liveTime = new ValueSetting("setting.targethud.livetime.name", "setting.targethud.livetime.desc")
            .setValue(1).range(0, 5);

    public ValueSetting scale = new ValueSetting("setting.targethud.scale.name", "setting.targethud.scale.desc")
            .setValue(1.0f).range(0.5f, 2.0f);
    public ValueSetting backAlpha = new ValueSetting("setting.targethud.backalpha.name", "setting.targethud.backalpha.desc")
            .setValue(0.5f).range(0.0f, 1.0f);
    public SelectSetting animationType = new SelectSetting("setting.targethud.animationtype.name", "setting.targethud.animationtype.desc")
            .value("Decelerate", "Linear", "EaseInOut").selected("Decelerate");
    public SelectSetting animationMode = new SelectSetting("setting.targethud.animationmode.name", "setting.targethud.animationmode.desc")
            .value("Scale", "Fade", "Both").selected("Both");
    public ValueSetting animationSpeed = new ValueSetting("setting.targethud.animationspeed.name", "setting.targethud.animationspeed.desc")
            .setValue(200).range(50, 500);

    public SelectSetting anchor = new SelectSetting("setting.targethud.anchor3d.name", "setting.targethud.anchor3d.desc")
            .value("HEAD", "BODY", "FEET").selected("HEAD");
    public ValueSetting xOffset = new ValueSetting("setting.targethud.xoffset3d.name", "setting.targethud.xoffset3d.desc")
            .setValue(0).range(-100, 100);

    public BooleanSetting particles = new BooleanSetting("setting.targethud.particles.name", "setting.targethud.particles.desc")
            .setValue(true);
    public SelectSetting particleSpawnLoc = new SelectSetting("setting.targethud.particlespawnloc.name", "setting.targethud.particlespawnloc.desc")
            .value("Face", "HP Bar").selected("Face");
    public MultiSelectSetting particleMode = new MultiSelectSetting("setting.targethud.particlemode.name", "setting.targethud.particlemode.desc")
            .value("Stars", "Hearts", "Bloom", "Glyph", "Things", "Blink", "Coron", "Dollar", "Flame", "Geometric", "Snowflake", "Logo", "Virus", "SoupAPI Old", "Sword", "Cube", "Pyramid", "Network2D");
    public ValueSetting particleCount = new ValueSetting("setting.targethud.particlecount.name", "setting.targethud.particlecount.desc")
            .setValue(7).range(1, 20);
    public ValueSetting particleSize = new ValueSetting("setting.targethud.particlesize.name", "setting.targethud.particlesize.desc")
            .setValue(6).range(4, 10);
    public ValueSetting particleSpeed = new ValueSetting("setting.targethud.particlespeed.name", "setting.targethud.particlespeed.desc")
            .setValue(3.0f).range(1.0f, 10.0f);
    public ValueSetting particleMaxRadius = new ValueSetting("setting.targethud.particlemaxradius.name", "setting.targethud.particlemaxradius.desc")
            .setValue(50.0f).range(20.0f, 100.0f);
    public ValueSetting particleLifetime = new ValueSetting("setting.targethud.particlelifetime.name", "setting.targethud.particlelifetime.desc")
            .setValue(2.0f).range(0.5f, 5.0f);

    public SelectSetting particleColorMode = new SelectSetting("setting.targethud.particlecolormode.name", "setting.targethud.particlecolormode.desc")
            .value("Sync", "Custom").selected("Sync");
    public SelectSetting particleColorCount = new SelectSetting("setting.targethud.particlecolorcount.name", "setting.targethud.particlecolorcount.desc")
            .value("Solo", "Duo", "Triple", "Quartet").selected("Solo")
            .visible(() -> particleColorMode.isSelected("Custom"));
    public MultiColorSetting particleColors = new MultiColorSetting("setting.targethud.particlecolors.name", "setting.targethud.particlecolors.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b)
            .visible(() -> particleColorMode.isSelected("Custom"));
    public SelectSetting particleColorAnimation = new SelectSetting("setting.targethud.particlecoloranimation.name", "setting.targethud.particlecoloranimation.desc")
            .value("Wave", "Vertex").selected("Wave")
            .visible(() -> particleColorMode.isSelected("Custom"));

    public ValueSetting linkDistance = new ValueSetting("setting.targethud.linkdistance.name", "setting.targethud.linkdistance.desc")
            .setValue(50.0f).range(10.0f, 150.0f);
    public ValueSetting maxLinks = new ValueSetting("setting.targethud.maxlinks.name", "setting.targethud.maxlinks.desc")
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

    public TargetHud() {
        super("module.targethud.name", ModuleCategory.HUD);
        GroupSetting appearanceGroup = new GroupSetting("group.targethud.appearance.name", "group.targethud.appearance.desc", false)
                .settings(style, displayMode);
        GroupSetting displayGroup = new GroupSetting("group.targethud.display.name", "group.targethud.display.desc", false)
                .settings(scale, backAlpha, animationType, animationMode, animationSpeed);
        GroupSetting positionGroup = new GroupSetting("group.targethud.position3d.name", "group.targethud.position3d.desc", false)
                .settings(anchor, xOffset)
                .visible(() -> displayMode.getSelected().equals("3D"));
        GroupSetting particleColorGroup = new GroupSetting("group.targethud.particlecolor.name", "group.targethud.particlecolor.desc", false)
                .settings(particleColorMode, particleColorCount, particleColors, particleColorAnimation)
                .visible(() -> particles.isValue());
        GroupSetting networkGroup = new GroupSetting("group.targethud.network.name", "group.targethud.network.desc", false)
                .settings(linkDistance, maxLinks)
                .visible(() -> particles.isValue() && particleMode.getSelected().contains("Network2D"));
        GroupSetting particlesGroup = new GroupSetting("group.targethud.particles.name", "group.targethud.particles.desc", false)
                .settings(particles, particleSpawnLoc, particleMode, particleCount, particleSize, particleSpeed, particleLifetime)
                .visible(() -> particles.isValue());
        setup(appearanceGroup, liveTime, displayGroup, positionGroup, particlesGroup, particleColorGroup, networkGroup);
    }

}
