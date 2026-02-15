package padej.soup.base.util.color;

import it.unimi.dsi.fastutil.chars.Char2IntArrayMap;
import lombok.Getter;
import lombok.experimental.UtilityClass;
import padej.soup.implement.features.modules.client.Theme;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector4i;

import java.awt.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;

@Getter
@UtilityClass
public class ColorUtil {
    private final long CACHE_EXPIRATION_TIME = 60 * 1000;
    private final ConcurrentHashMap<ColorKey, CacheEntry> colorCache = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cacheCleaner = Executors.newScheduledThreadPool(1);
    private final DelayQueue<CacheEntry> cleanupQueue = new DelayQueue<>();
    public static final Pattern FORMATTING_CODE_PATTERN = Pattern.compile("(?i)§[0-9a-f-or]");
    public Char2IntArrayMap colorCodes = new Char2IntArrayMap() {{
        put('0', 0x000000);
        put('1', 0x0000AA);
        put('2', 0x00AA00);
        put('3', 0x00AAAA);
        put('4', 0xAA0000);
        put('5', 0xAA00AA);
        put('6', 0xFFAA00);
        put('7', 0xAAAAAA);
        put('8', 0x555555);
        put('9', 0x5555FF);
        put('A', 0x55FF55);
        put('B', 0x55FFFF);
        put('C', 0xFF5555);
        put('D', 0xFF55FF);
        put('E', 0xFFFF55);
        put('F', 0xFFFFFF);
    }};

    static {
        cacheCleaner.scheduleWithFixedDelay(() -> {
            CacheEntry entry = cleanupQueue.poll();
            while (entry != null) {
                if (entry.isExpired()) {
                    colorCache.remove(entry.key());
                }
                entry = cleanupQueue.poll();
            }
        }, 0, 1, TimeUnit.SECONDS);
    }

    public final int RED = getColor(255, 0, 0);
    public final int GREEN = getColor(0, 255, 0);
    public final int BLUE = getColor(0, 0, 255);
    public final int YELLOW = getColor(255, 255, 0);
    public final int WHITE = getColor(255);
    public final int BLACK = getColor(0);
    public final int HALF_BLACK = getColor(0, 0.5F);
    public final int LIGHT_RED = getColor(255, 85, 85);

    public int red(int c) {
        return (c >> 16) & 0xFF;
    }

    public int green(int c) {
        return (c >> 8) & 0xFF;
    }

    public int blue(int c) {
        return c & 0xFF;
    }

    public int alpha(int c) {
        return (c >> 24) & 0xFF;
    }

    public float redf(int c) {
        return red(c) / 255.0f;
    }

    public float greenf(int c) {
        return green(c) / 255.0f;
    }

    public float bluef(int c) {
        return blue(c) / 255.0f;
    }

    public float alphaf(int c) {
        return alpha(c) / 255.0f;
    }

    public int[] getRGBA(int c) {
        return new int[]{red(c), green(c), blue(c), alpha(c)};
    }

    public int[] getRGB(int c) {
        return new int[]{red(c), green(c), blue(c)};
    }

    public float[] getRGBAf(int c) {
        return new float[]{redf(c), greenf(c), bluef(c), alphaf(c)};
    }

    public float[] getRGBf(int c) {
        return new float[]{redf(c), greenf(c), bluef(c)};
    }

    public int getColor(float red, float green, float blue, float alpha) {
        return getColor(Math.round(red * 255), Math.round(green * 255), Math.round(blue * 255), Math.round(alpha * 255));
    }

    public int getColor(int red, int green, int blue, float alpha) {
        return getColor(red, green, blue, Math.round(alpha * 255));
    }

    public int getColor(float red, float green, float blue) {
        return getColor(red, green, blue, 1.0F);
    }

    public int getColor(int brightness, int alpha) {
        return getColor(brightness, brightness, brightness, alpha);
    }

    public int getColor(int brightness, float alpha) {
        return getColor(brightness, Math.round(alpha * 255));
    }

    public int getColor(int brightness) {
        return getColor(brightness, brightness, brightness);
    }

    public int replAlpha(int color, int alpha) {
        return getColor(red(color), green(color), blue(color), alpha);
    }

    public int replAlpha(int color, float alpha) {
        return getColor(red(color), green(color), blue(color), alpha);
    }

    public int multAlpha(int color, float percent01) {
        return getColor(red(color), green(color), blue(color), Math.round(alpha(color) * percent01));
    }

    public int multColor(int colorStart, int colorEnd, float progress) {
        return getColor(Math.round(red(colorStart) * (redf(colorEnd) * progress)), Math.round(green(colorStart) * (greenf(colorEnd) * progress)),
                Math.round(blue(colorStart) * (bluef(colorEnd) * progress)), Math.round(alpha(colorStart) * (alphaf(colorEnd) * progress)));
    }

    public int multRed(int colorStart, int colorEnd, float progress) {
        return getColor(Math.round(red(colorStart) * (redf(colorEnd) * progress)), Math.round(green(colorStart) * (greenf(colorEnd) * progress)),
                Math.round(blue(colorStart) * (bluef(colorEnd) * progress)), Math.round(alpha(colorStart) * (alphaf(colorEnd) * progress)));
    }

    public int multDark(int color, float percent01) {
        return getColor(
                Math.round(red(color) * percent01),
                Math.round(green(color) * percent01),
                Math.round(blue(color) * percent01),
                alpha(color)
        );
    }

    public int multBright(int color, float percent01) {
        return getColor(
                Math.min(255, Math.round(red(color) / percent01)),
                Math.min(255, Math.round(green(color) / percent01)),
                Math.min(255, Math.round(blue(color) / percent01)),
                alpha(color)
        );
    }

    public int overCol(int color1, int color2, float percent01) {
        final float percent = MathHelper.clamp(percent01, 0F, 1F);
        return getColor(
                MathHelper.lerp(percent, red(color1), red(color2)),
                MathHelper.lerp(percent, green(color1), green(color2)),
                MathHelper.lerp(percent, blue(color1), blue(color2)),
                MathHelper.lerp(percent, alpha(color1), alpha(color2))
        );
    }

    public Vector4i multRedAndAlpha(Vector4i color, float red, float alpha) {
        return new Vector4i(multRedAndAlpha(color.x, red, alpha), multRedAndAlpha(color.y, red, alpha), multRedAndAlpha(color.w, red, alpha), multRedAndAlpha(color.z, red, alpha));
    }

    public int multRedAndAlpha(int color, float red, float alpha) {
        return getColor(red(color), Math.min(255, Math.round(green(color) / red)), Math.min(255, Math.round(blue(color) / red)), Math.round(alpha(color) * alpha));
    }

    public int multRed(int color, float percent01) {
        return getColor(red(color), Math.min(255, Math.round(green(color) / percent01)), Math.min(255, Math.round(blue(color) / percent01)), alpha(color));
    }

    public int multGreen(int color, float percent01) {
        return getColor(Math.min(255, Math.round(green(color) / percent01)), green(color), Math.min(255, Math.round(blue(color) / percent01)), alpha(color));
    }

    public int gradientToRed(int originalColor, float damageIntensity) {
        damageIntensity = MathHelper.clamp(damageIntensity, 0.0f, 1.0f);

        int originalRed = red(originalColor);
        int originalGreen = green(originalColor);
        int originalBlue = blue(originalColor);
        int originalAlpha = alpha(originalColor);

        int targetRed = 255;
        int targetGreen = 0;
        int targetBlue = 0;

        int newRed = Math.round(MathHelper.lerp(damageIntensity, originalRed, targetRed));
        int newGreen = Math.round(MathHelper.lerp(damageIntensity, originalGreen, targetGreen));
        int newBlue = Math.round(MathHelper.lerp(damageIntensity, originalBlue, targetBlue));

        return getColor(newRed, newGreen, newBlue, originalAlpha);
    }

    public int[] genGradientForText(int color1, int color2, int length) {
        int[] gradient = new int[length];
        for (int i = 0; i < length; i++) {
            float pc = (float) i / (length - 1);
            gradient[i] = overCol(color1, color2, pc);
        }
        return gradient;
    }

    public int rainbow(int speed, int index, float saturation, float brightness, float opacity) {
        int angle = (int) ((System.currentTimeMillis() / speed + index) % 360);
        float hue = angle / 360f;
        int color = Color.HSBtoRGB(hue, saturation, brightness);
        return getColor(red(color), green(color), blue(color), Math.round(opacity * 255));
    }

    public int fade(int speed, int index, int first, int second) {
        int angle = (int) ((System.currentTimeMillis() / speed + index) % 360);
        angle = angle >= 180 ? 360 - angle : angle;
        return overCol(first, second, angle / 180f);
    }

    public int fade(int index) {
        Color clientColor = new Color(getClientColor());
        return fade(8, index, clientColor.brighter().getRGB(), clientColor.darker().getRGB());
    }

    public int fade(int index, int indexMultiplier) {
        Color clientColor = new Color(getClientColor());
        return fade(8, index * indexMultiplier, clientColor.brighter().getRGB(), clientColor.darker().getRGB());
    }

    public int invertFade(int index) {
        Color clientColor = new Color(getClientColor());
        return fade(8, index, clientColor.darker().getRGB(), clientColor.brighter().getRGB());
    }

    public int multiColorFade(int index) {
        int[] colors = getClientColors();
        if (colors.length == 0) return getColor(255, 255, 255);
        if (colors.length == 1) return colors[0];

        float speedMultiplier = Theme.getInstance().getFadeSpeed();
        long currentTime = System.currentTimeMillis();

        if (colors.length == 2) {
            double adjustedSpeed = 8.0 / speedMultiplier;
            int angle = (int) ((currentTime / adjustedSpeed + index) % 360);
            angle = angle >= 180 ? 360 - angle : angle;
            return overCol(colors[0], colors[1], angle / 180f);
        } else {
            double adjustedSpeed = 10.0 / speedMultiplier;
            float timeProgress = (float) ((currentTime / adjustedSpeed + index * 100) % (colors.length * 360L)) / 360.0f;

            int index1 = (int) Math.floor(timeProgress) % colors.length;
            int index2 = (index1 + 1) % colors.length;
            float lerp = timeProgress - (int) Math.floor(timeProgress);

            return overCol(colors[index1], colors[index2], lerp);
        }
    }

    public Vector4i roundClientColor(float alpha) {
        return new Vector4i(ColorUtil.multAlpha(ColorUtil.multiColorFade(270), alpha), ColorUtil.multAlpha(ColorUtil.multiColorFade(0), alpha),
                ColorUtil.multAlpha(ColorUtil.multiColorFade(180), alpha), ColorUtil.multAlpha(ColorUtil.multiColorFade(90), alpha));
    }

    public int getColor(int red, int green, int blue, int alpha) {
        ColorKey key = new ColorKey(red, green, blue, alpha);
        CacheEntry cacheEntry = colorCache.computeIfAbsent(key, k -> {
            CacheEntry newEntry = new CacheEntry(k, computeColor(red, green, blue, alpha), CACHE_EXPIRATION_TIME);
            cleanupQueue.offer(newEntry);
            return newEntry;
        });
        return cacheEntry.color();
    }

    public int getColor(int red, int green, int blue) {
        return getColor(red, green, blue, 255);
    }

    private int computeColor(int red, int green, int blue, int alpha) {
        return ((MathHelper.clamp(alpha, 0, 255) << 24) |
                (MathHelper.clamp(red, 0, 255) << 16) |
                (MathHelper.clamp(green, 0, 255) << 8) |
                MathHelper.clamp(blue, 0, 255));
    }

    private String generateKey(int red, int green, int blue, int alpha) {
        return red + "," + green + "," + blue + "," + alpha;
    }

    public String formatting(int color) {
        return "⏏" + color + "⏏";
    }

    private record ColorKey(int red, int green, int blue, int alpha) {
    }

    public static int lighter(int hex) {
        return lighter(hex, 1);
    }

    public static int lighter(int hex, int steps) {
        int a = (hex >> 24) & 0xFF;
        int r = (hex >> 16) & 0xFF;
        int g = (hex >> 8) & 0xFF;
        int b = hex & 0xFF;

        for (int i = 0; i < steps; i++) {
            r += (255 - r) / 10;
            g += (255 - g) / 10;
            b += (255 - b) / 10;
        }

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int darker(int hex) {
        return darker(hex, 1);
    }

    public static int darker(int hex, int steps) {
        int a = (hex >> 24) & 0xFF;
        int r = (hex >> 16) & 0xFF;
        int g = (hex >> 8) & 0xFF;
        int b = hex & 0xFF;

        for (int i = 0; i < steps; i++) {
            r -= r / 10;
            g -= g / 10;
            b -= b / 10;
        }

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private record CacheEntry(ColorKey key, int color, long expirationTime) implements Delayed {
        private CacheEntry(ColorKey key, int color, long expirationTime) {
            this.key = key;
            this.color = color;
            this.expirationTime = System.currentTimeMillis() + expirationTime;
        }

        @Override
        public long getDelay(TimeUnit unit) {
            long delay = expirationTime - System.currentTimeMillis();
            return unit.convert(delay, TimeUnit.MILLISECONDS);
        }

        @Override
        public int compareTo(@NotNull Delayed other) {
            if (other instanceof CacheEntry) {
                return Long.compare(this.expirationTime, ((CacheEntry) other).expirationTime);
            }
            return 0;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() > expirationTime;
        }

    }

    public String removeFormatting(String text) {
        return text == null || text.isEmpty() ? null : FORMATTING_CODE_PATTERN.matcher(text).replaceAll("");
    }

    private ColorPalette getPalette() {
        Theme theme = Theme.getInstance();
        if (theme.themeMode.isSelected("Custom")) {
            return new ColorPalette() {
                @Override
                public int mainGuiColor() {
                    return theme.mainGuiColor.getColor();
                }

                @Override
                public int guiRectColor() {
                    return theme.guiRectColor.getColor();
                }

                @Override
                public int guiRectColor2() {
                    return theme.guiRectColor2.getColor();
                }

                @Override
                public int rectColor() {
                    return theme.rectColor.getColor();
                }

                @Override
                public int rectDarkerColor() {
                    return theme.rectDarkerColor.getColor();
                }

                @Override
                public int textColor() {
                    return theme.textColor.getColor();
                }

                @Override
                public int descriptionColor() {
                    return theme.descriptionColor.getColor();
                }

                @Override
                public int outlineColor() {
                    return new Color(0x3A3A42).getRGB();
                }

                @Override
                public int friendColor() {
                    return new Color(0x4ADE80).getRGB();
                }

                @Override
                public String getName() {
                    return "Custom";
                }

                @Override
                public boolean isDark() {
                    int color = mainGuiColor();
                    int brightness = (red(color) + green(color) + blue(color)) / 3;
                    return brightness < 128;
                }
            };
        }
        return theme.getCurrentPalette();
    }

    public int getMainGuiColor() {
        return getPalette().mainGuiColor();
    }

    public int getGuiRectColor(float alpha) {
        return multAlpha(getPalette().guiRectColor(), alpha);
    }

    public int getGuiRectColor2(float alpha) {
        return multAlpha(getPalette().guiRectColor2(), alpha);
    }

    public int getRect(float alpha) {
        return multAlpha(getPalette().rectColor(), alpha);
    }

    public int getRectDarker(float alpha) {
        return multAlpha(getPalette().rectDarkerColor(), alpha);
    }

    public int getText(float alpha) {
        return multAlpha(getText(), alpha);
    }

    public int getText() {
        return getPalette().textColor();
    }

    public int getDescription() {
        return getPalette().descriptionColor();
    }

    public int getDescription(float alpha) {
        return multAlpha(getDescription(), alpha);
    }

    public int getClientColorByIndex(int index) {
        return Theme.getInstance().colorSetting.getColor(index).getColor();
    }

    public int getClientColor() {
        int[] colors = getClientColors();
        if (colors.length == 0) return getColor(255, 255, 255);
        if (colors.length == 1) return colors[0];

        return multiColorFade(0);
    }

    public int getClientColorFade(int offset) {
        int[] colors = getClientColors();
        if (colors.length == 0) return getColor(255, 255, 255);
        if (colors.length == 1) return colors[0];

        return multiColorFade(offset);
    }

    public int getClientColor(float alpha) {
        return multAlpha(getClientColor(), alpha);
    }

    public int getClientColorFade(int offset, float alpha) {
        return multAlpha(getClientColorFade(offset), alpha);
    }

    public int[] getClientColors() {
        return Theme.getInstance().getClientColors();
    }

    public int getFriendColor() {
        return getPalette().friendColor();
    }

    public int getOutline(float alpha, float bright) {
        return multBright(multAlpha(getOutline(), alpha), bright);
    }

    public int getOutline(float alpha) {
        return multAlpha(getOutline(), alpha);
    }

    public int getOutline() {
        return getPalette().outlineColor();
    }

    public boolean isDarkBackground() {
        int backgroundColor = getRect(1.0F);
        int r = red(backgroundColor);
        int g = green(backgroundColor);
        int b = blue(backgroundColor);
        double luminance = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0;
        return luminance < 0.5;
    }

    public int[] getBadgeColors(String role) {
        return switch (role.toUpperCase()) {
            case "YOUTUBE" -> new int[]{
                parseColor("#de0000"),
                    parseColor("#ffffff")
            };
            case "DEVELOPER" -> new int[]{
                parseColor("#ff0000"),
                    parseColor("#7a0000")
            };
            case "TESTER" -> new int[]{
                parseColor("#2ecc71"),
                    parseColor("#1abc9c")
            };
            case "PASTER" -> new int[]{
                parseColor("#fcff5e"),
                    parseColor("#fbff00")
            };
            case "CROW" -> new int[]{
                parseColor("#72eeff"),
                    parseColor("#27b3ff")
            };
            default -> new int[]{
                    parseColor("#525050"),
                    parseColor("#a39e9e")
            };
        };
    }

    private int parseColor(String hex) {
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }
        return getColor(
            Integer.parseInt(hex.substring(0, 2), 16),
            Integer.parseInt(hex.substring(2, 4), 16),
            Integer.parseInt(hex.substring(4, 6), 16),
            255
        );
    }
}