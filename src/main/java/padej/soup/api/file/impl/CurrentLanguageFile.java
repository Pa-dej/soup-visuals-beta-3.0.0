package padej.soup.api.file.impl;

import lombok.Getter;
import lombok.Setter;
import padej.soup.api.file.ClientFile;
import padej.soup.api.file.exception.FileLoadException;
import padej.soup.api.file.exception.FileSaveException;

import java.io.*;

@Setter
@Getter
public class CurrentLanguageFile extends ClientFile {
    private String currentLanguage;

    public CurrentLanguageFile() {
        super("currentLang");
        this.currentLanguage = "en_us";
    }

    @Override
    public void saveToFile(File path) throws FileSaveException {
        saveToFile(path, getName());
    }

    @Override
    public void loadFromFile(File path) throws FileLoadException {
        loadFromFile(path, getName());
    }

    @Override
    public void saveToFile(File path, String fileName) throws FileSaveException {
        if (currentLanguage == null || currentLanguage.trim().isEmpty()) {
            currentLanguage = "en_us";
        }

        File file = new File(path, fileName);
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(currentLanguage.trim());
        } catch (IOException e) {
            throw new FileSaveException("Failed to save current language to file", e);
        }
        super.saveToFile(path, fileName);
    }

    @Override
    public void loadFromFile(File path, String fileName) throws FileLoadException {
        File file = new File(path, fileName);
        if (!file.exists()) {
            currentLanguage = "en_us";
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            if (line != null && !line.trim().isEmpty()) {
                currentLanguage = line.trim();
            } else {
                currentLanguage = "en_us";
            }
        } catch (IOException e) {
            throw new FileLoadException("Failed to load current language from file", e);
        }
        super.loadFromFile(path, fileName);
    }

    public boolean hasCurrentLanguage() {
        return currentLanguage != null && !currentLanguage.trim().isEmpty();
    }
}
