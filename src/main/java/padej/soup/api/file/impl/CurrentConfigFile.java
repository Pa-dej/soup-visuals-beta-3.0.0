package padej.soup.api.file.impl;

import lombok.Getter;
import lombok.Setter;
import padej.soup.api.file.ClientFile;
import padej.soup.api.file.exception.FileLoadException;
import padej.soup.api.file.exception.FileSaveException;

import java.io.*;

@Setter
@Getter
public class CurrentConfigFile extends ClientFile {
    private String currentConfigName;

    public CurrentConfigFile() {
        super("currentCfg");
        this.currentConfigName = null;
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
        if (currentConfigName == null || currentConfigName.trim().isEmpty()) {
            return;
        }

        File file = new File(path, fileName);
        File tempFile = new File(path, fileName + ".tmp");

        try {
            try (FileWriter writer = new FileWriter(tempFile)) {
                writer.write(currentConfigName.trim());
            }

            if (file.exists()) {
                file.delete();
            }

            if (!tempFile.renameTo(file)) {
                throw new FileSaveException("Failed to rename temp file");
            }
        } catch (IOException e) {
            throw new FileSaveException("Failed to save current config name to file", e);
        } finally {
            if (tempFile.exists()) {
                tempFile.delete();
            }
        }
        super.saveToFile(path, fileName);
    }

    @Override
    public void loadFromFile(File path, String fileName) throws FileLoadException {
        File file = new File(path, fileName);
        if (!file.exists()) {
            currentConfigName = null;
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            if (line != null && !line.trim().isEmpty()) {
                currentConfigName = line.trim();
            } else {
                currentConfigName = null;
            }
        } catch (IOException e) {
            throw new FileLoadException("Failed to load current config name from file", e);
        }
        super.loadFromFile(path, fileName);
    }

    public boolean hasCurrentConfig() {
        return currentConfigName != null && !currentConfigName.trim().isEmpty();
    }
}