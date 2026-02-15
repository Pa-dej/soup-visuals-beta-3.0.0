package padej.soup.implement.files;

import lombok.Getter;
import lombok.Setter;
import padej.soup.api.file.ClientFile;
import padej.soup.api.file.exception.FileLoadException;
import padej.soup.api.file.exception.FileSaveException;
import org.lwjgl.glfw.GLFW;

import java.io.*;

@Setter
@Getter
public class MenuBindFile extends ClientFile {
    private int menuKey;

    public MenuBindFile() {
        super("menuBind");
        this.menuKey = GLFW.GLFW_KEY_0;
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
        File file = new File(path, fileName);
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(String.valueOf(menuKey));
        } catch (IOException e) {
            throw new FileSaveException("Failed to save menu key to file", e);
        }
        super.saveToFile(path, fileName);
    }

    @Override
    public void loadFromFile(File path, String fileName) throws FileLoadException {
        File file = new File(path, fileName);
        if (!file.exists()) {
            menuKey = GLFW.GLFW_KEY_0;
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            if (line != null && !line.trim().isEmpty()) {
                try {
                    menuKey = Integer.parseInt(line.trim());
                } catch (NumberFormatException e) {
                    menuKey = GLFW.GLFW_KEY_0;
                }
            } else {
                menuKey = GLFW.GLFW_KEY_0;
            }
        } catch (IOException e) {
            throw new FileLoadException("Failed to load menu key from file", e);
        }
        super.loadFromFile(path, fileName);
    }

}