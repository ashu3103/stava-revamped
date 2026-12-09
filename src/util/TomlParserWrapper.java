package util;

import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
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

    @SuppressWarnings("unchecked")
    static String getPrimitiveString(Map<String, Object> root, String dottedKey) {
        Object cur = root;
        for (String part : dottedKey.split("\\.")) {
            if (!(cur instanceof Map)) return null;
            cur = ((Map<String, Object>) cur).get(part);
            if (cur == null) return null;
        }

        if (cur instanceof String value) return value;
        else if (cur instanceof Long value) return value.toString();
        else if (cur instanceof Double value) return value.toString();

        return null;
    }

    @SuppressWarnings("unchecked")
    static boolean setPrimitiveString(Map<String, Object> root, String dottedKey, String value) {
        String[] parts = dottedKey.split("\\.");
        Map<String, Object> parent = root;

        for (int i = 0; i < parts.length - 1; i++) {
            Object next = parent.get(parts[i]);
            if (!(next instanceof Map)) return false;
            parent = (Map<String, Object>) next;
        }

        String last = parts[parts.length - 1];
        Object existing = parent.get(last);
        if (existing == null || existing instanceof Map || existing instanceof List) {
            return false;   // missing, or not a primitive
        }

        parent.put(last, value);
        return true;
    }
}
