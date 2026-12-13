package util;

import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Map;

import com.moandjiezana.toml.Toml;
import com.moandjiezana.toml.TomlWriter;

/**
 * Utility class for parsing a configuration file to {@link Toml} object.
 * 
 * <p> Validates the path of the file provided (like whether the path exists) and parse it using 
 * the toml package API {@link #Toml.read(File file)} (which internally validates the contents to be
 * a valid Toml)
 */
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
            throw new NoSuchFileException(configPath, null, "not a regular file");
        }

        /* parse the toml file stream */
        try {
            return new Toml().read(path.toFile());
        } catch (RuntimeException e) {
            throw new IllegalStateException("Toml file: " + configPath + " is invalid");
        }
    }

    /**
     * Converts a map into a {@link Toml} object.
     *
     * <p>Serializes the map into a TOML-formatted string using {@link TomlWriter},
     * then parses the resulting string using the TOML reader API. This approach
     * serves as a workaround for the absence of a direct map-to-{@link Toml}
     * conversion API in the library.
     *
     * @param map the map containing the TOML data to convert
     * @return the corresponding {@link Toml} object
     * @throws IllegalStateException if the map cannot be serialized into valid TOML
     */
    static Toml mapToToml(Map<String, Object> m) {
        TomlWriter writer = new TomlWriter();
        String out = writer.write(m);
        return new Toml().read(out);
    }

    /**
     * Retrieves the string representation of a primitive leaf value identified
     * by a dotted key.
     *
     * <p>Traverses the TOML map hierarchy using the components of the dotted key.
     * Supports leaf values of type {@link String}, {@link Long}, and
     * {@link Double}. Numeric values are converted to their string
     * representations. Returns {@code null} if the path does not exist, an
     * intermediate node is not a map, or the leaf has an unsupported type.
     *
     * @param root the root map of the TOML hierarchy
     * @param dottedKey the dot-separated path identifying the leaf node
     * @return the string representation of the leaf value, or {@code null}
     *         if the path is invalid or the value has an unsupported type
     */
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

    /**
     * Updates the value of an existing string-valued leaf node identified by
     * a dotted key.
     *
     * <p>Traverses the TOML map hierarchy using the components of the dotted key
     * and replaces the leaf value if the path resolves to an existing
     * {@link String} value. Intermediate nodes must be maps. The method does not
     * create missing paths or modify leaves of other types.
     *
     * @param root the root map of the TOML hierarchy
     * @param dottedKey the dot-separated path identifying the leaf node
     * @param value the new string value to assign
     * @return {@code true} if the existing leaf was found and updated;
     *         {@code false} if the path is invalid or the leaf is not a string
     */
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
        if (existing == null || !(existing instanceof String)) {
            return false;   // missing, or not a primitive
        }

        parent.put(last, value);
        return true;
    }
}
