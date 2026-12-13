package util;

import java.io.File;
import java.io.IOException;

import com.moandjiezana.toml.Toml;
import com.moandjiezana.toml.TomlWriter;

/**
 * Utility class for serializing {@link Toml} objects into TOML files.
 *
 * <p>Uses {@link TomlWriter} to convert the map representation of a
 * {@link Toml} object into its TOML file representation.
 */
public class TomlDumper {
    
    /**
     * Serializes a {@link Toml} object and writes the resulting TOML
     * content to the specified file.
     *
     * <p>The output file path is resolved relative to the project's
     * working directory ({@code user.dir}).
     *
     * @param toml         the {@link Toml} object to serialize
     * @param rel_filepath the relative path of the output TOML file
     * @throws IOException if an I/O error occurs while writing the file
     */
    public void dumpTomlObject(Toml toml, String rel_filepath) throws IOException, RuntimeException {
        /* generate file name */
        File file = new File(System.getProperty("user.dir") + rel_filepath);

        /* convert toml to a map object */
        Object tomlObj = toml.toMap();
        TomlWriter writer = new TomlWriter();

        /* write the map object to the file */
        try {
            writer.write(tomlObj, file);
        } catch (IOException e) {
            throw new IOException("io error while writing the toml to the file: " + file.getName());
        }
    }
}