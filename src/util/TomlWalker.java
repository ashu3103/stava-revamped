package util;

import java.util.List;
import java.util.Map;

import com.moandjiezana.toml.Toml;

interface TomlVisitor  {
    default void visitMap(String key, Map<?, ?> value, Toml toml) {}
    default void visitArray(String key, List<?> value, Toml toml) {}
    default void visitString(String key, String value, Toml toml) {}
    default void visitLong(String key, Long value, Toml toml) {}
    default void visitDouble(String key, Double value, Toml toml) {}
    default void visitBoolean(String key, Boolean value, Toml toml) {}
    default void visitNull(String key, Toml toml) {}
}

public class TomlWalker {
    Toml toml;

    TomlWalker (Toml toml) {
        this.toml = toml;
    }

    public void walk(String k, Object value, TomlVisitor visitor) {    
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> typedMap = 
                (Map<String, Object>) map;
            walkMap(k, typedMap, visitor);
        } else if (value instanceof List<?> list) {
            walkArray(k, list, visitor);
        }  else if (value instanceof String v) {
            visitor.visitString(k, v, toml);
        } else if (value instanceof Double v) {
            visitor.visitDouble(k, v, toml);
        } else if (value instanceof Boolean v) {
            visitor.visitBoolean(k, v, toml);
        } else if (value instanceof Long v) {
            visitor.visitLong(k, v, toml);
        } else {
            visitor.visitNull(k, toml);
        }
    }

    private void walkMap(String k, Map<String, Object> map, TomlVisitor visitor) {
        visitor.visitMap(k, map, toml);
        map.forEach((key, value) -> {
            if (k.equals("")) 
                walk(key, value, visitor);
            else
                walk(k + "." + key, value, visitor);
        });
    }

    private void walkArray(String k, List<?> list, TomlVisitor visitor) {
        visitor.visitArray(k, list, toml);
        for (int i = 0; i < list.size(); i++) {
            walk(k + "[" + i + "]", list.get(i), visitor);
        }
    }
}