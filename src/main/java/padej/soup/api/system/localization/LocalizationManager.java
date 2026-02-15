package padej.soup.api.system.localization;

import lombok.Getter;
import padej.soup.base.util.logger.LoggerUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class LocalizationManager {

    private static LocalizationManager instance;

    public static LocalizationManager getInstance() {
        if (instance == null) {
            instance = new LocalizationManager();
        }
        return instance;
    }

    @Getter
    private String currentLanguage = "en_us";
    private final Map<String, Map<String, String>> languages = new HashMap<>();

    private final Set<String> accessedKeys = new HashSet<>();
    private final Set<String> missingKeys = new HashSet<>();

    private LocalizationManager() {
        loadLanguage("en_us");
        loadLanguage("ru_ru");
    }

    private void loadLanguage(String languageCode) {
        Map<String, String> translations = new HashMap<>();
        String path = "/lang/" + languageCode + ".ini";

        try (InputStream inputStream = getClass().getResourceAsStream(path)) {
            if (inputStream != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                    parseIni(reader, translations);
                    languages.put(languageCode, translations);
                    LoggerUtil.info("Loaded language: " + languageCode + " (" + translations.size() + " entries)");
                }
            } else {
                LoggerUtil.info("Language file not found: " + path);
            }
        } catch (IOException e) {
            LoggerUtil.error("Failed to load language: " + languageCode);
            LoggerUtil.error("Failed to load language: " + e.getLocalizedMessage());
        }
    }

    private void parseIni(BufferedReader reader, Map<String, String> translations) throws IOException {
        String line;

        while ((line = reader.readLine()) != null) {
            line = line.trim();

            if (line.isEmpty() || line.startsWith("#") || line.startsWith(";")) {
                continue;
            }

            if (line.contains("=")) {
                int equalIndex = line.indexOf('=');
                String key = line.substring(0, equalIndex).trim();
                String value = line.substring(equalIndex + 1).trim();

                translations.put(key, value);
            }
        }
    }

    public void setLanguage(String languageCode) {
        String normalizedCode = languageCode.toLowerCase();
        if (languages.containsKey(normalizedCode)) {
            if (!this.currentLanguage.equals(normalizedCode)) {
                this.currentLanguage = normalizedCode;
                LoggerUtil.info("Language changed to: " + normalizedCode);
            } else {
                this.currentLanguage = normalizedCode;
            }
        } else {
            LoggerUtil.warn("Language not found: " + normalizedCode);
        }
    }

    public String get(String key) {
        accessedKeys.add(key);

        Map<String, String> currentLang = languages.get(currentLanguage);
        if (currentLang != null && currentLang.containsKey(key)) {
            return currentLang.get(key);
        }

        Map<String, String> fallback = languages.get("en_us");
        if (fallback != null && fallback.containsKey(key)) {
            return fallback.get(key);
        }

        if (!missingKeys.contains(key)) {
            StringBuilder missingLangs = new StringBuilder();
            for (String lang : languages.keySet()) {
                Map<String, String> langMap = languages.get(lang);
                if (langMap != null && !langMap.containsKey(key)) {
                    if (missingLangs.length() > 0) {
                        missingLangs.append(", ");
                    }
                    missingLangs.append(lang);
                }
            }

            LoggerUtil.warn("No translation for: " + key + " | langs: " + missingLangs);
            missingKeys.add(key);
        }
        return key;
    }

    public String getFormatted(String key, Object... args) {
        String text = get(key);
        return String.format(text, args);
    }

    public boolean hasTranslation(String key) {
        Map<String, String> currentLang = languages.get(currentLanguage);
        return currentLang != null && currentLang.containsKey(key);
    }

    public void reload() {
        languages.clear();
        accessedKeys.clear();
        missingKeys.clear();
        loadLanguage("en_us");
        loadLanguage("ru_ru");
        LoggerUtil.info("All languages reloaded");
    }

    public void checkUnusedKeys() {
        Map<String, String> enLang = languages.get("en_us");
        if (enLang == null) return;

        Set<String> unusedKeys = new HashSet<>();
        for (String key : enLang.keySet()) {
            if (!accessedKeys.contains(key)) {
                unusedKeys.add(key);
            }
        }

        if (!unusedKeys.isEmpty()) {
            LoggerUtil.warn("Found " + unusedKeys.size() + " unused translation keys:");
            for (String key : unusedKeys) {
                LoggerUtil.warn("  Unused key: " + key);
            }
        } else {
            LoggerUtil.info("No unused translation keys found");
        }
    }

    public void printStatistics() {
        Map<String, String> enLang = languages.get("en_us");
        if (enLang == null) return;

        int totalKeys = enLang.size();
        int accessedCount = accessedKeys.size();
        int missingCount = missingKeys.size();
        int unusedCount = totalKeys - accessedCount;

        LoggerUtil.info("=== Translation Statistics ===");
        LoggerUtil.info("Total keys in en_us: " + totalKeys);
        LoggerUtil.info("Accessed keys: " + accessedCount);
        LoggerUtil.info("Missing keys: " + missingCount);
        LoggerUtil.info("Unused keys: " + unusedCount);
        LoggerUtil.info("==============================");
    }
}
