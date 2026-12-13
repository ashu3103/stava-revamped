package util;

import java.util.Map;

import com.moandjiezana.toml.Toml;

/**
 * Resolves parameter placeholders in string values of a TOML document.
 *
 * <p>Uses {@link TomlWalker} to traverse the TOML hierarchy and a
 * {@link PlaceholderVisitor} to identify and resolve placeholders in
 * string-valued leaf nodes. A placeholder is represented by a key enclosed
 * in curly braces (e.g., {@code {database.host}}) and is replaced with the
 * string representation of the corresponding primitive value in the TOML
 * document.
 */
public class TomlParamBinder {
    /**
     * Traverses the TOML document and resolves placeholders in its string
     * values.
     *
     * <p>Creates a {@link TomlWalker} to visit the document's nodes and
     * delegates placeholder resolution to a {@link PlaceholderVisitor}.
     *
     * @param toml the TOML document whose string values may contain placeholders
     */
    public void bindParameter(Toml toml) {
        TomlWalker walker = new TomlWalker(toml);
        PlaceholderVisitor visitor = new PlaceholderVisitor();

        walker.walk("", toml.toMap(), visitor);
    }
}

/**
 * A {@link TomlVisitor} implementation that resolves placeholders in
 * string-valued TOML nodes.
 *
 * <p>Identifies placeholders enclosed in curly braces and replaces them
 * with the corresponding primitive values from the TOML document.
 * Placeholder keys use dotted notation to reference nested TOML values.
 *
 * <p>Resolution is performed only when the referenced key exists and
 * identifies a supported primitive value. Unresolvable or malformed
 * placeholders are left unprocessed.
 */
class PlaceholderVisitor implements TomlVisitor {
    /**
     * Resolves placeholders found in a string-valued TOML node
     * 
     * @param k the dotted key identifying the current TOML node
     * @param value the string value to inspect for placeholders
     * @param toml the TOML document used to resolve placeholder references
     */
    @Override
    public void visitString(String k, String value, Toml toml) {
        int openBraceIndex;
        int closeBraceIndex = -1;
        
        /* Look for the placeholder replacement field */
        while (value.contains("{")) {
            openBraceIndex = value.indexOf("{");
            for (int i = openBraceIndex + 1; i < value.length(); i++) {
                if (value.charAt(i) == '{') {
                    return;
                } else if (value.charAt(i) == '}')  {
                    closeBraceIndex = i;
                    break;
                }
            }

            try {
                /* Get the configuration key enclosed in the placeholder */
                String key = value.substring(openBraceIndex + 1, closeBraceIndex);
                if (toml.containsPrimitive(key)) {
                    Map<String, Object> tomlMap = toml.toMap();
                    /* Get the value of that key found within replacement fields */
                    String replaceValue = TomlParserWrapper.getPrimitiveString(tomlMap, key);
                    if (replaceValue == null) return;
                    value = value.replace("{" + key + "}", replaceValue);
                    /* Update the Toml configuration */
                    if (!TomlParserWrapper.setPrimitiveString(tomlMap, k, value)) return;
                    toml = TomlParserWrapper.mapToToml(tomlMap);
                } else {
                    return;
                }
                closeBraceIndex = -1;
            } catch (IndexOutOfBoundsException e) {
                System.out.println("Invalid placeholder value for value: " + value);
                return;
            }
        }
    }
}