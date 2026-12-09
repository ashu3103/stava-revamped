package util;

import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Map;

import com.moandjiezana.toml.Toml;
import com.moandjiezana.toml.TomlWriter;

public class TomlParserWrapper {
    /**
     * Reads and parses a TOML file.
     * 
     * @param configPath path to toml file
     * @return the parsed {@link Toml} object
     * @throws NoSuchFileException - if the path is not an existing regular file
     * @throws RuntimeException - if the file cannot be parsed 
     */
    public Toml parseTomlFile(String configPath) throws NoSuchFileException, RuntimeException {
        /* check if the path is valid */
        Path path = Path.of(configPath);

        if (!Files.isRegularFile(path)) {
            System.out.println(configPath + " is not a regular file");
            throw new NoSuchFileException(configPath, null, "not a regular file");
        }

        /* parse the toml file stream */
        try {
            return new Toml().read(path.toFile());
        } catch (RuntimeException e) {
            System.err.println("Toml file: " + configPath + " is invalid");
            throw e;
        }
    }

    static Toml mapToToml(Map<String, Object> m) {
        TomlWriter writer = new TomlWriter();
        String out = writer.write(m);
        return new Toml().read(out);
    }
}
