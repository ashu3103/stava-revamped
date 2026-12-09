package util;

import java.util.List;
import java.util.Map;

interface TomlVisitor  {
    default void visitMap(Map<?, ?> value) {}
    default void visitArray(List<?> value) {}
    default void visitString(String value) {}
    default void visitLong(Long value) {}
    default void visitDouble(Double value) {}
    default void visitBoolean(Boolean value) {}
    default void visitNull() {}
}

public class TomlWalker {
    public void walk(Object value, TomlVisitor visitor) {    
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> typedMap = 
                (Map<String, Object>) map;
            walkMap(typedMap, visitor);
        } else if (value instanceof List<?> list) {
            walkArray(list, visitor);
        }  else if (value instanceof String v) {
            visitor.visitString(v);
        } else if (value instanceof Double v) {
            visitor.visitDouble(v);
        } else if (value instanceof Boolean v) {
            visitor.visitBoolean(v);
        } else if (value instanceof Long v) {
            visitor.visitLong(v);
        } else {
            visitor.visitNull();
        }
    }

    private void walkMap(Map<String, Object> map, TomlVisitor visitor) {
        visitor.visitMap(map);
        map.forEach((key, value) -> {
            walk(value, visitor);
        });
    }

    private void walkArray(List<?> list, TomlVisitor visitor) {
        visitor.visitArray(list);
        for (Object ele : list) {
            walk(ele, visitor);
        }
    }
}