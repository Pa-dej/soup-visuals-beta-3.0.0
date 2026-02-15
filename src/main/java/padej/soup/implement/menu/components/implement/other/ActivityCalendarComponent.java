package padej.soup.implement.menu.components.implement.other;

import lombok.Setter;
import lombok.experimental.Accessors;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import padej.soup.api.system.activity.ActivityData;
import padej.soup.api.system.activity.ActivityManager;
import padej.soup.api.system.font.Fonts;
import padej.soup.api.system.localization.LocalizationManager;
import padej.soup.api.system.shape.ShapeProperties;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.implement.menu.components.AbstractComponent;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Setter
@Accessors(chain = true)
public class ActivityCalendarComponent extends AbstractComponent {
    private final ActivityManager activityManager;
    private final float CELL_SIZE = 4f;
    private final float CELL_SPACING = 1.15f;
    private int weeksToShow;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter TOOLTIP_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final float[] INTENSITY_LEVELS = {0.0f, 0.25f, 0.40f, 0.60f, 0.85f};

    private long cachedMaxActivity = -1;
    private LocalDate cachedStatsDate = null;

    private Map<String, ActivityData> cachedCalendarData = null;
    private LocalDate cachedCalendarDate = null;
    private LocalDate cachedStartDate = null;
    private LocalDate cachedEndDate = null;

    private String[] cachedDateStrings = null;
    private LocalDate[] cachedDates = null;

    public String hoveredDate = null;
    public ActivityData hoveredActivity = null;

    public ActivityCalendarComponent(ActivityManager activityManager) {
        this.activityManager = activityManager;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MatrixStack matrix = context.getMatrices();

        renderCalendarGrid(context, mouseX, mouseY);

        String totalTime = activityManager.getFormattedTotalPlayTime();
        Fonts.getSize(12).drawString(matrix, LocalizationManager.getInstance().get("ui.total_playtime").replace("%s", totalTime), x + 4, y + 55, ColorUtil.getDescription());
    }

    private void renderCalendarGrid(DrawContext context, int mouseX, int mouseY) {
        MatrixStack matrix = context.getMatrices();
        LocalDate today = LocalDate.now();

        weeksToShow = 52;

        LocalDate startDate = today.minusWeeks(weeksToShow - 1);
        while (startDate.getDayOfWeek() != DayOfWeek.SUNDAY) {
            startDate = startDate.minusDays(1);
        }

        if (cachedStatsDate == null || !cachedStatsDate.equals(today)
            || cachedCalendarDate == null || !cachedCalendarDate.equals(today)
            || cachedStartDate == null || !cachedStartDate.equals(startDate)) {

            cachedMaxActivity = calculateYearlyMaxActivity(today);
            cachedStatsDate = today;

            cachedCalendarData = new HashMap<>();
            cachedCalendarDate = today;
            cachedStartDate = startDate;
            cachedEndDate = today;

            int totalDays = weeksToShow * 7;
            cachedDates = new LocalDate[totalDays];
            cachedDateStrings = new String[totalDays];

            LocalDate date = startDate;
            int index = 0;
            while (!date.isAfter(today) && index < totalDays) {
                cachedDates[index] = date;
                cachedDateStrings[index] = date.format(DATE_FORMATTER);

                ActivityData activity = activityManager.getActivityForDate(cachedDateStrings[index]);
                cachedCalendarData.put(cachedDateStrings[index], activity);

                date = date.plusDays(1);
                index++;
            }
        }

        float calendarX = x + 15;
        float calendarY = y + 15;

        String[] dayLabelKeys = {"", "calendar.day.mon", "", "calendar.day.wed", "", "calendar.day.fri", ""};
        for (int day = 0; day < 7; day++) {
            if (!dayLabelKeys[day].isEmpty()) {
                String dayLabel = LocalizationManager.getInstance().get(dayLabelKeys[day]);
                Fonts.getSize(8).drawString(matrix, dayLabel,
                    calendarX - 12, calendarY + (day * (CELL_SIZE + CELL_SPACING)) + 2, ColorUtil.getDescription());
            }
        }

        renderMonthLabels(matrix, startDate, calendarX, calendarY - 10);

        hoveredDate = null;
        hoveredActivity = null;

        float cellSpacingTotal = CELL_SIZE + CELL_SPACING;
        boolean hasActiveSession = activityManager.getSessionStartTime() > 0;
        int baseRectColor = ColorUtil.getRectDarker(1.0f);
        int accentColor = ColorUtil.getClientColor();

        int validDays = cachedDates != null ? cachedDates.length : 0;

        for (int i = 0; i < validDays; i++) {
            LocalDate currentDate = cachedDates[i];
            if (currentDate == null || currentDate.isAfter(today)) {
                break;
            }

            int week = i / 7;
            int day = i % 7;

            float cellX = calendarX + (week * cellSpacingTotal);
            float cellY = calendarY + (day * cellSpacingTotal);

            String dateString = cachedDateStrings[i];

            ActivityData activity = cachedCalendarData.getOrDefault(dateString, new ActivityData(dateString));

            if (currentDate.equals(today) && hasActiveSession) {
                activity = getCurrentDayActivityWithSession(dateString, activity);
            }

            boolean isHovered = MathUtil.isHovered(mouseX, mouseY, cellX, cellY, CELL_SIZE, CELL_SIZE);
            if (isHovered) {
                hoveredDate = dateString;
                hoveredActivity = activity;
            }

            int color = getIntensityColorOptimized(activity, isHovered, baseRectColor, accentColor);

            rectangle.render(ShapeProperties.create(matrix, cellX, cellY, CELL_SIZE, CELL_SIZE)
                .round(1f).color(color).build());
        }

        renderLegend(context, calendarX + 103.5f, calendarY + (7 * (CELL_SIZE + CELL_SPACING)) + 5);
    }

    private void renderLegend(DrawContext context, float legendX, float legendY) {
        MatrixStack matrix = context.getMatrices();

        String lessText = LocalizationManager.getInstance().get("ui.less");
        String moreText = LocalizationManager.getInstance().get("ui.more");

        float lessTextWidth = Fonts.getSize(8).getStringWidth(lessText);
        float moreTextWidth = Fonts.getSize(8).getStringWidth(moreText);
        float squaresWidth = 5 * CELL_SIZE + 4 * 1f;
        float totalWidth = lessTextWidth + 5 + squaresWidth + 5 + moreTextWidth;

        float startX = legendX + (((weeksToShow * (CELL_SIZE + CELL_SPACING)) - totalWidth) / 2);

        Fonts.getSize(8).drawString(matrix, lessText, startX, legendY, ColorUtil.getDescription());

        float squareStartX = startX + lessTextWidth + 5;
        for (int i = 0; i <= 4; i++) {
            float cellX = squareStartX + (i * (CELL_SIZE + 1f));

            int baseRectColor = ColorUtil.getRectDarker(1.0f);
            int accentColor = ColorUtil.getClientColor();

            int color;
            if (i == 0) {
                color = baseRectColor;
            } else {
                float intensity = INTENSITY_LEVELS[i];
                color = ColorUtil.overCol(baseRectColor, accentColor, intensity);
            }

            rectangle.render(ShapeProperties.create(matrix, cellX, legendY - 2, CELL_SIZE, CELL_SIZE)
                .round(1f).color(color).build());
        }

        float moreX = squareStartX + squaresWidth + 5;
        Fonts.getSize(8).drawString(matrix, moreText, moreX, legendY, ColorUtil.getDescription());
    }

    public void renderTooltip(DrawContext context, int mouseX, int mouseY) {
        MatrixStack matrix = context.getMatrices();

        String dateText = formatDateForTooltip(hoveredDate);
        String timeText = formatPlayTimeForTooltip(hoveredActivity.getTotalPlayTime());

        int textWidth = (int) Math.max(Fonts.getSize(12).getStringWidth(dateText), Fonts.getSize(11).getStringWidth(timeText));
        int tooltipWidth = textWidth + 12;
        int tooltipHeight = 26;

        int tooltipX = mouseX + 10;
        int tooltipY = mouseY - tooltipHeight - 10;

        if (tooltipX + tooltipWidth > window.getScaledWidth()) {
            tooltipX = mouseX - tooltipWidth - 10;
        }
        if (tooltipY < 0) {
            tooltipY = mouseY + 20;
        }

        rectangle.render(ShapeProperties.create(matrix, tooltipX, tooltipY, tooltipWidth, tooltipHeight)
            .round(4f).color(ColorUtil.getGuiRectColor(0.9f)).thickness(2)
            .outlineColor(ColorUtil.getOutline()).build());

        int dateCenterX = tooltipX + (tooltipWidth - (int)Fonts.getSize(12).getStringWidth(dateText)) / 2;
        int timeCenterX = tooltipX + (tooltipWidth - (int)Fonts.getSize(11).getStringWidth(timeText)) / 2;

        Fonts.getSize(12, Fonts.Type.INTER_BOLD).drawString(matrix, dateText, dateCenterX, tooltipY + 6, ColorUtil.getDescription());
        Fonts.getSize(11).drawString(matrix, timeText, timeCenterX, tooltipY + 18, ColorUtil.getText());
    }

    private int getIntensityColorOptimized(ActivityData activity, boolean hovered, int baseRectColor, int accentColor) {
        int level = getRelativeIntensityLevel(activity);

        int baseColor;
        if (level == 0) {
            baseColor = baseRectColor;
        } else {
            float intensity = INTENSITY_LEVELS[Math.max(0, Math.min(4, level))];
            baseColor = ColorUtil.overCol(baseRectColor, accentColor, intensity);
        }

        if (hovered) {
            baseColor = ColorUtil.lighter(baseColor, 2);
        }

        return baseColor;
    }

    private int getIntensityColor(ActivityData activity, boolean hovered) {
        return getIntensityColorOptimized(activity, hovered, ColorUtil.getRectDarker(1.0f), ColorUtil.getClientColor());
    }

    private int getRelativeIntensityLevel(ActivityData activity) {
        if (activity.getTotalPlayTime() == 0) return 0;
        if (cachedMaxActivity == 0) return 0;

        long currentScore = activity.getTotalPlayTime() / (1000 * 60) + (activity.getSessionsCount() * 5L);

        double intensity = (double) currentScore / cachedMaxActivity;

        if (intensity <= 0.0) return 0;
        if (intensity <= 0.25) return 1;
        if (intensity <= 0.5) return 2;
        if (intensity <= 0.75) return 3;
        return 4;
    }

    private long calculateYearlyMaxActivity(LocalDate today) {
        long maxActivity = 0;
        LocalDate startDate = today.minusYears(1);

        for (LocalDate date = startDate; !date.isAfter(today); date = date.plusDays(1)) {
            String dateString = date.format(DATE_FORMATTER);
            ActivityData dayActivity = activityManager.getActivityForDate(dateString);
            if (dayActivity.getTotalPlayTime() > 0) {
                long dayScore = dayActivity.getTotalPlayTime() / (1000 * 60) + (dayActivity.getSessionsCount() * 5L);
                maxActivity = Math.max(maxActivity, dayScore);
            }
        }

        return maxActivity;
    }

    private String formatDateForTooltip(String dateString) {
        LocalDate date = LocalDate.parse(dateString);
        return date.format(TOOLTIP_DATE_FORMATTER);
    }

    private String formatPlayTimeForTooltip(long playTimeMs) {
        if (playTimeMs == 0) {
            return LocalizationManager.getInstance().get("calendar.no_activity");
        }

        long hours = playTimeMs / (1000 * 60 * 60);
        long minutes = (playTimeMs % (1000 * 60 * 60)) / (1000 * 60);

        if (hours > 0) {
            return String.format(LocalizationManager.getInstance().get("calendar.hours_minutes_played"), hours, minutes);
        } else {
            return String.format(LocalizationManager.getInstance().get("calendar.minutes_played"), minutes);
        }
    }

    private void renderMonthLabels(MatrixStack matrix, LocalDate startDate, float calendarX, float monthLabelY) {
        LocalDate currentMonth = null;

        for (int week = 0; week < weeksToShow; week++) {
            LocalDate weekStart = startDate.plusWeeks(week);

            if (currentMonth == null || !weekStart.getMonth().equals(currentMonth.getMonth()) || weekStart.getYear() != currentMonth.getYear()) {
                currentMonth = weekStart;
                String monthKey = "calendar.month." + weekStart.getMonth().name().substring(0, 3).toLowerCase();
                String monthName = LocalizationManager.getInstance().get(monthKey);

                Fonts.getSize(8).drawString(matrix, monthName,
                    calendarX + (week * (CELL_SIZE + CELL_SPACING)), monthLabelY + 5, ColorUtil.getDescription());
            }
        }
    }

    private ActivityData getCurrentDayActivityWithSession(String dateString, ActivityData activity) {
        long sessionStart = activityManager.getSessionStartTime();
        if (sessionStart > 0) {
            long currentTime = System.currentTimeMillis();
            long currentSessionTime = currentTime - sessionStart;

            ActivityData currentActivity = new ActivityData(dateString);
            currentActivity.setTotalPlayTime(activity.getTotalPlayTime() + currentSessionTime);
            currentActivity.setSessionsCount(activity.getSessionsCount() + 1);
            currentActivity.setLoginTime(activity.getLoginTime() != 0 ? activity.getLoginTime() : sessionStart);
            currentActivity.setLogoutTime(currentTime);

            return currentActivity;
        }

        return activity;
    }
}