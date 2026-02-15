package padej.soup.implement.features.modules.client;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.ColorSetting;
import padej.soup.api.feature.module.setting.implement.MultiColorSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.color.ColorPalette;
import padej.soup.base.util.color.CustomPalette;
import padej.soup.base.util.color.DarkPalette;
import padej.soup.base.util.color.LightPalette;
import padej.soup.base.util.color.SoftDarkPalette;
import padej.soup.base.util.color.SoftLightPalette;
import padej.soup.base.util.other.Instance;
import padej.soup.implement.events.player.TickEvent;

import javax.swing.*;
import java.awt.*;

@FieldDefaults(level = AccessLevel.PRIVATE)
public class Theme extends Module {
    public static Theme getInstance() {
        return Instance.get(Theme.class);
    }

    @Getter
    ColorPalette currentPalette = new DarkPalette();

    private int savedMainGuiColor = 0xFF1A1A20;
    private int savedGuiRectColor = 0xFF1E1E24;
    private int savedGuiRectColor2 = 0xFF22222A;
    private int savedRectColor = 0xFF1C1C22;
    private int savedRectDarkerColor = 0xFF181820;
    private int savedTextColor = 0xFFD4D4D8;
    private int savedDescriptionColor = 0xFF878894;

    boolean lastSystemDarkMode = false;
    long lastThemeCheckTime = 0;
    static final long THEME_CHECK_INTERVAL = 5000;

    private String lastThemeMode = "Dark";

    public final SelectSetting themeMode = new SelectSetting("setting.theme.thememode.name", "setting.theme.thememode.desc")
            .value("System", "Dark", "Light", "Custom")
            .selected("Dark")
            .onChange(mode -> applyTheme());

    public final BooleanSetting softMode = new BooleanSetting("setting.theme.soft.name", "setting.theme.soft.desc")
            .setValue(false)
            .visible(() -> !themeMode.isSelected("Custom"))
            .onChange(enabled -> applyTheme());

    public final SelectSetting colorMode = new SelectSetting("setting.theme.colormode.name", "setting.theme.colormode.desc")
            .value("Solo", "Duo", "Triple", "Quartet")
            .selected("Solo");

    public final MultiColorSetting colorSetting = new MultiColorSetting("setting.theme.clientcolor.name", "setting.theme.clientcolor.desc")
            .colors("Color 1", "Color 2", "Color 3", "Color 4")
            .defaultColors(0xFF_e91e63, 0xFF_3574f0, 0xFF_9b59b6, 0xFF_f9c12b);

    public final ValueSetting fadeSpeed = new ValueSetting("setting.theme.fadespeed.name", "setting.theme.fadespeed.desc")
            .setValue(1.0f)
            .range(0.1f, 5.0f)
            .visible(() -> !colorMode.isSelected("Solo"));

    public final ColorSetting mainGuiColor = new ColorSetting("setting.theme.mainguicolor.name", "setting.theme.mainguicolor.desc")
            .setColor(0xFF1A1A20)
            .visible(() -> themeMode.isSelected("Custom"));

    public final ColorSetting guiRectColor = new ColorSetting("setting.theme.guirectcolor.name", "setting.theme.guirectcolor.desc")
            .setColor(0xFF1E1E24)
            .visible(() -> themeMode.isSelected("Custom"));

    public final ColorSetting guiRectColor2 = new ColorSetting("setting.theme.guirectcolor2.name", "setting.theme.guirectcolor2.desc")
            .setColor(0xFF22222A)
            .visible(() -> themeMode.isSelected("Custom"));

    public final ColorSetting rectColor = new ColorSetting("setting.theme.rectcolor.name", "setting.theme.rectcolor.desc")
            .setColor(0xFF1C1C22)
            .visible(() -> themeMode.isSelected("Custom"));

    public final ColorSetting rectDarkerColor = new ColorSetting("setting.theme.rectdarkercolor.name", "setting.theme.rectdarkercolor.desc")
            .setColor(0xFF181820)
            .visible(() -> themeMode.isSelected("Custom"));

    public final ColorSetting textColor = new ColorSetting("setting.theme.textcolor.name", "setting.theme.textcolor.desc")
            .setColor(0xFFD4D4D8)
            .visible(() -> themeMode.isSelected("Custom"));

    public final ColorSetting descriptionColor = new ColorSetting("setting.theme.descriptioncolor.name", "setting.theme.descriptioncolor.desc")
            .setColor(0xFF878894)
            .visible(() -> themeMode.isSelected("Custom"));

    public Theme() {
        super("module.theme.name", ModuleCategory.CLIENT, false);
        GroupSetting appearanceGroup = new GroupSetting("group.theme.appearance.name", "group.theme.appearance.desc", false)
                .settings(themeMode, softMode);
        GroupSetting clientColorsGroup = new GroupSetting("group.theme.clientcolors.name", "group.theme.clientcolors.desc", false)
                .settings(colorMode, colorSetting, fadeSpeed);
        GroupSetting customThemeGroup = new GroupSetting("group.theme.customtheme.name", "group.theme.customtheme.desc", false)
                .settings(mainGuiColor, guiRectColor, guiRectColor2, rectColor, rectDarkerColor, textColor, descriptionColor)
                .visible(() -> themeMode.isSelected("Custom"));
        setup(appearanceGroup, clientColorsGroup, customThemeGroup);
        lastSystemDarkMode = isSystemDarkMode();
        applyTheme();
    }

    public float getFadeSpeed() {
        return fadeSpeed.getValue();
    }

    public int[] getClientColors() {
        return switch (colorMode.getSelected()) {
            case "Solo" -> new int[]{colorSetting.getColor1().getColor()};
            case "Duo" -> new int[]{colorSetting.getColor1().getColor(), colorSetting.getColor2().getColor()};
            case "Triple" -> new int[]{colorSetting.getColor1().getColor(), colorSetting.getColor2().getColor(), colorSetting.getColor3().getColor()};
            case "Quartet" -> colorSetting.getColorValues();
            default -> new int[]{colorSetting.getColor1().getColor()};
        };
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (!themeMode.isSelected("System")) {
            return;
        }

        long currentTime = System.currentTimeMillis();
        if (currentTime - lastThemeCheckTime < THEME_CHECK_INTERVAL) {
            return;
        }

        lastThemeCheckTime = currentTime;

        boolean currentSystemDarkMode = isSystemDarkMode();
        if (currentSystemDarkMode != lastSystemDarkMode) {
            lastSystemDarkMode = currentSystemDarkMode;
            applyTheme();
        }
    }

    private boolean isSystemDarkMode() {
        String osName = System.getProperty("os.name").toLowerCase();

        if (osName.contains("win")) {
            try {
                Process process = Runtime.getRuntime().exec(
                    "reg query \"HKEY_CURRENT_USER\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize\" /v AppsUseLightTheme"
                );
                java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(process.getInputStream())
                );
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.contains("AppsUseLightTheme")) {
                        return line.contains("0x0");
                    }
                }
            } catch (Exception ignored) {}
        }

        if (osName.contains("mac")) {
            try {
                Process process = Runtime.getRuntime().exec(
                    new String[]{"defaults", "read", "-g", "AppleInterfaceStyle"}
                );
                java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(process.getInputStream())
                );
                String result = reader.readLine();
                return result != null && result.trim().equalsIgnoreCase("Dark");
            } catch (Exception ignored) {}
        }

        try {
            Color bgColor = UIManager.getColor("Panel.background");
            if (bgColor != null) {
                int brightness = (bgColor.getRed() + bgColor.getGreen() + bgColor.getBlue()) / 3;
                return brightness < 128;
            }
        } catch (Exception ignored) {}

        return false;
    }

    public void applyTheme() {
        String mode = themeMode.getSelected();
        boolean isSoft = softMode.isValue();

        if (lastThemeMode.equals("Custom") && !mode.equals("Custom")) {
            savedMainGuiColor = mainGuiColor.getColor();
            savedGuiRectColor = guiRectColor.getColor();
            savedGuiRectColor2 = guiRectColor2.getColor();
            savedRectColor = rectColor.getColor();
            savedRectDarkerColor = rectDarkerColor.getColor();
            savedTextColor = textColor.getColor();
            savedDescriptionColor = descriptionColor.getColor();
        }

        switch (mode) {
            case "System" -> {
                boolean isDark = isSystemDarkMode();
                if (isSoft) {
                    applyPalette(isDark ? new SoftDarkPalette() : new SoftLightPalette());
                } else {
                    applyPalette(isDark ? new DarkPalette() : new LightPalette());
                }
            }
            case "Dark" -> applyPalette(isSoft ? new SoftDarkPalette() : new DarkPalette());
            case "Light" -> applyPalette(isSoft ? new SoftLightPalette() : new LightPalette());
            case "Custom" -> {
                mainGuiColor.setColor(savedMainGuiColor);
                guiRectColor.setColor(savedGuiRectColor);
                guiRectColor2.setColor(savedGuiRectColor2);
                rectColor.setColor(savedRectColor);
                rectDarkerColor.setColor(savedRectDarkerColor);
                textColor.setColor(savedTextColor);
                descriptionColor.setColor(savedDescriptionColor);

                currentPalette = new CustomPalette(
                        savedMainGuiColor,
                        savedGuiRectColor,
                        savedGuiRectColor2,
                        savedRectColor,
                        savedRectDarkerColor,
                        savedTextColor,
                        savedDescriptionColor
                );
            }
        }

        lastThemeMode = mode;
    }

    private void applyPalette(ColorPalette palette) {
        currentPalette = palette;

        mainGuiColor.setColor(palette.mainGuiColor());
        guiRectColor.setColor(palette.guiRectColor());
        guiRectColor2.setColor(palette.guiRectColor2());
        rectColor.setColor(palette.rectColor());
        rectDarkerColor.setColor(palette.rectDarkerColor());
        textColor.setColor(palette.textColor());
        descriptionColor.setColor(palette.descriptionColor());
    }
}
