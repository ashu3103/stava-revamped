package util;

import java.io.File;
import java.io.IOException;

import com.moandjiezana.toml.Toml;
import com.moandjiezana.toml.TomlWriter;

public class TomlDumper {
    /**
     * Dump a {@link toml} object into a file
     * 
     * @param toml Toml object
     * @throws IOException - if any file operation while writing toml fails
     */
    public void dumpTomlObject(Toml toml) throws IOException, RuntimeException {
        /* generate file name */
        File file = new File(System.getProperty("user.dir") + "/toml-dump-0.0.1.dmp"); // TODO(ashu310): change the file path
        System.out.println(file.getName());

        /* convert toml to a map object */
        Object tomlObj = toml.toMap();
        TomlWriter writer = new TomlWriter();

        /* write the map object to the file */
        try {
            writer.write(tomlObj, file);
        } catch (IOException e) {
            System.out.println("io error while writing the toml to the file: " + file.getName());
            throw e;
        }
    }
}