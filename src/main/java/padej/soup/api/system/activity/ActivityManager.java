package padej.soup.api.system.activity;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import lombok.Getter;
import padej.soup.core.Main;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ActivityManager {
    private static final String CALENDAR_FILE = "calendar.json";
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    @Getter
    private Map<String, ActivityData> activities = new HashMap<>();

    @Getter
    private long sessionStartTime = 0;
    private boolean isInGame = false;
    private ScheduledExecutorService autoSaveExecutor;
    private volatile boolean shouldStop = false;

    public void startSession() {
        if (!isInGame) {
            sessionStartTime = System.currentTimeMillis();
            isInGame = true;
            startAutoSave();
        }
    }

    public void endSession() {
        if (isInGame && sessionStartTime > 0) {
            long endTime = System.currentTimeMillis();
            String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);

            ActivityData dayData = activities.computeIfAbsent(today, ActivityData::new);
            dayData.addSession(sessionStartTime, endTime);

            saveToFile();
            isInGame = false;
            sessionStartTime = 0;
            stopAutoSave();
        }
    }

    public ActivityData getActivityForDate(String date) {
        return activities.getOrDefault(date, new ActivityData(date));
    }

    public void saveToFile() {
        try {
            File filesDir = Main.getInstance().getClientInfoProvider().filesDir();
            if (!filesDir.exists()) {
                filesDir.mkdirs();
            }

            File file = new File(filesDir, CALENDAR_FILE);
            try (FileWriter writer = new FileWriter(file)) {
                gson.toJson(activities, writer);
            }
        } catch (IOException e) {
            System.err.println("Failed to save activity data: " + e.getMessage());
        }
    }

    public void loadFromFile() {
        try {
            File filesDir = Main.getInstance().getClientInfoProvider().filesDir();
            File file = new File(filesDir, CALENDAR_FILE);

            if (!file.exists()) {
                File oldFile = new File("config", CALENDAR_FILE);
                if (oldFile.exists()) {
                    file = oldFile;
                } else {
                    return;
                }
            }

            try (FileReader reader = new FileReader(file)) {
                Type type = new TypeToken<Map<String, ActivityData>>() {
                }.getType();
                Map<String, ActivityData> loaded = gson.fromJson(reader, type);
                if (loaded != null) {
                    activities = loaded;
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to load activity data: " + e.getMessage());
        }
    }

    public long getTotalPlayTime() {
        return activities.values().stream()
                .mapToLong(ActivityData::getTotalPlayTime)
                .sum();
    }

    public String getFormattedTotalPlayTime() {
        long totalMs = getTotalPlayTime();
        long hours = totalMs / (1000 * 60 * 60);
        long minutes = (totalMs % (1000 * 60 * 60)) / (1000 * 60);
        return String.format("%dh %dm", hours, minutes);
    }

    private void startAutoSave() {
        if (autoSaveExecutor == null || autoSaveExecutor.isShutdown()) {
            autoSaveExecutor = Executors.newScheduledThreadPool(1);
            shouldStop = false;

            autoSaveExecutor.scheduleAtFixedRate(() -> {
                if (!shouldStop && isInGame) {
                    if (sessionStartTime > 0) {
                        long currentTime = System.currentTimeMillis();
                        String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);

                        ActivityData dayData = activities.computeIfAbsent(today, ActivityData::new);
                        dayData.addSession(sessionStartTime, currentTime);

                        saveToFile();

                        sessionStartTime = currentTime;
                    }
                }
            }, 15, 15, TimeUnit.SECONDS);
        }
    }

    private void stopAutoSave() {
        shouldStop = true;
        if (autoSaveExecutor != null && !autoSaveExecutor.isShutdown()) {
            autoSaveExecutor.shutdown();
            try {
                if (!autoSaveExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                    autoSaveExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                autoSaveExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}