package util;

import java.util.Map;

import com.moandjiezana.toml.Toml;

public class TomlParamBinder {
    public void bindParameter(Toml toml) {
        TomlWalker walker = new TomlWalker(toml);
        PlaceholderVisitor visitor = new PlaceholderVisitor();

        walker.walk("", toml.toMap(), visitor);
    }
}

class PlaceholderVisitor implements TomlVisitor {
    @Override
    public void visitString(String k, String value, Toml toml) {
        int openBraceIndex;
        int closeBraceIndex = -1;
        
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
                String key = value.substring(openBraceIndex + 1, closeBraceIndex);
                if (toml.containsPrimitive(key)) {
                    Map<String, Object> tomlMap = toml.toMap();
                    String replaceValue = TomlParserWrapper.getPrimitiveString(tomlMap, key);
                    if (replaceValue == null) return;
                    value = value.replace("{" + key + "}", replaceValue);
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