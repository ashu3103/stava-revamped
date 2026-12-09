package util;

import java.util.List;
import java.util.Map;

import com.moandjiezana.toml.Toml;

interface TomlVisitor  {
    default void visitMap(Map<?, ?> value, Toml toml) {}
    default void visitArray(List<?> value, Toml toml) {}
    default void visitString(String value, Toml toml) {}
    default void visitLong(Long value, Toml toml) {}
    default void visitDouble(Double value, Toml toml) {}
    default void visitBoolean(Boolean value, Toml toml) {}
    default void visitNull(Toml toml) {}
}

public class TomlWalker {
    Toml toml;

    TomlWalker (Toml toml) {
        this.toml = toml;
    }

    public void walk(Object value, TomlVisitor visitor) {    
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> typedMap = 
                (Map<String, Object>) map;
            walkMap(typedMap, visitor);
        } else if (value instanceof List<?> list) {
            walkArray(list, visitor);
        }  else if (value instanceof String v) {
            visitor.visitString(v, toml);
        } else if (value instanceof Double v) {
            visitor.visitDouble(v, toml);
        } else if (value instanceof Boolean v) {
            visitor.visitBoolean(v, toml);
        } else if (value instanceof Long v) {
            visitor.visitLong(v, toml);
        } else {
            visitor.visitNull(toml);
        }
    }

    private void walkMap(Map<String, Object> map, TomlVisitor visitor) {
        visitor.visitMap(map, toml);
        map.forEach((key, value) -> {
            walk(value, visitor);
        });
    }

    private void walkArray(List<?> list, TomlVisitor visitor) {
        visitor.visitArray(list, toml);
        for (Object ele : list) {
            walk(ele, visitor);
        }
    }
}