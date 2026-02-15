package padej.soup.api.file;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import padej.soup.api.file.exception.FileLoadException;
import padej.soup.api.file.exception.FileSaveException;
import padej.soup.api.file.impl.ModuleFile;
import padej.soup.base.util.logger.LoggerUtil;

import java.io.File;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FileController {
    List<ClientFile> clientFiles;
    File directory, moduleConfigDirectory;
    ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    public FileController(List<ClientFile> clientFiles, File directory, File moduleConfigDirectory) {
        this.clientFiles = clientFiles;
        this.directory = directory;
        this.moduleConfigDirectory = moduleConfigDirectory;
    }

    public void startAutoSave() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                saveFiles();
            } catch (FileSaveException e) {
                LoggerUtil.error("Failed to auto-save files: {}", e.getMessage());
            }
        }, 1, 1, TimeUnit.MINUTES);
    }

    public void stopAutoSave() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(1, TimeUnit.MINUTES)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
        }
    }

    public void saveFiles() throws FileSaveException {
        if (clientFiles.isEmpty()) {
            return;
        }

        for (ClientFile clientFile : clientFiles) {
            try {
                clientFile.saveToFile(directory);
            } catch (FileSaveException e) {
                throw new FileSaveException("Failed to save file: " + clientFile.getName(), e);
            }
        }
    }

    public void loadFiles() throws FileLoadException {
        if (clientFiles.isEmpty()) {
            LoggerUtil.warn("No files to load from directory: {}", directory.getPath());
            return;
        }

        for (ClientFile clientFile : clientFiles) {
            try {
                clientFile.loadFromFile(directory);
            } catch (FileLoadException e) {
                throw new FileLoadException("Failed to load file: " + clientFile.getName(), e);
            }
        }
    }

    public void saveFile(String fileName) throws FileSaveException {
        for (ClientFile clientFile : clientFiles) {
            if (clientFile instanceof ModuleFile) {
                try {
                    clientFile.saveToFile(moduleConfigDirectory, fileName);
                } catch (FileSaveException e) {
                    throw new FileSaveException("Failed to save file: " + fileName, e);
                }
            }
        }
    }

    public void loadFile(String fileName) throws FileLoadException {
        for (ClientFile clientFile : clientFiles) {
            if (clientFile instanceof ModuleFile) {
                try {
                    clientFile.loadFromFile(moduleConfigDirectory, fileName);
                } catch (FileLoadException e) {
                    throw new FileLoadException("Failed to load file: " + fileName, e);
                }
            }
        }
    }
}
