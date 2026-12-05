package main;

import com.moandjiezana.toml.Toml;

import util.TomlDumper;
import util.TomlParserWrapper;

public class Main {
    static public void main(String[] args) {
        System.out.println("Hello World!");
        fetchAndDumpToml();
    }

    static void fetchAndDumpToml() {
        TomlParserWrapper parser = new TomlParserWrapper();
        Toml toml = null;
        try {
            toml = parser.parseTomlFile("/home/ashu3103/Work/stava-revamped/temp.config");
        } catch (Exception e) {
            System.exit(1);
        }

        TomlDumper dumper = new TomlDumper();
        try {
            dumper.dumpTomlObject(toml);
        } catch (Exception e) {
            System.exit(1);
        }
    }
}