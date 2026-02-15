package padej.soup.api.repository.config;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Config {
    private String name;
    private String description;
    private String fileName;
    private long lastModified;

    public Config(String name, String description, String fileName) {
        this.name = name;
        this.description = description;
        this.fileName = fileName;
        this.lastModified = System.currentTimeMillis();
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Config config = (Config) obj;
        return name.equals(config.name) && fileName.equals(config.fileName);
    }

    @Override
    public int hashCode() {
        return name.hashCode() + fileName.hashCode();
    }
}