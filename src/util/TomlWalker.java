package util;

import java.util.List;
import java.util.Map;

import com.moandjiezana.toml.Toml;

/**
 * Defines a visitor interface for processing values
 * contained in a {@link Toml}.
 *
 * <p>Provides type-specific visit methods for TOML values, including
 * tables (maps), arrays, strings, integers, floating-point numbers,
 * booleans, and null values (any arbitrary type other than the ones mentioned above).
 *
 * <p>All visit methods have default empty implementations, allowing
 * implementing classes to override only the methods relevant to their
 * processing requirements.
 */
interface TomlVisitor  {
    default void visitMap(String key, Map<?, ?> value, Toml toml) {}
    default void visitArray(String key, List<?> value, Toml toml) {}
    default void visitString(String key, String value, Toml toml) {}
    default void visitLong(String key, Long value, Toml toml) {}
    default void visitDouble(String key, Double value, Toml toml) {}
    default void visitBoolean(String key, Boolean value, Toml toml) {}
    default void visitNull(String key, Toml toml) {}
}

/**
 * Utility class for recursively traversing the hierarchical structure
 * of a TOML document.
 *
 * <p>Maps and lists are treated as composite nodes, while primitive
 * values such as strings, integers, floating-point numbers, and booleans
 * are treated as leaf nodes.
 *
 * <p>Uses a {@link TomlVisitor} to dispatch type-specific callbacks
 * whenever a node is visited.
 */
public class TomlWalker {
    Toml toml;

    /**
     * Creates a walker for the specified TOML document.
     *
     * @param toml the {@link Toml} document to traverse
     */
    TomlWalker (Toml toml) {
        this.toml = toml;
    }

     /**
     * Examines the given node and dispatches the corresponding visitor
     * method based on its value type.
     *
     * <p>Map and list nodes are delegated to {@link #walkMap(String, Map, TomlVisitor)}
     * and {@link #walkArray(String, List, TomlVisitor)}, respectively.
     * Primitive values are dispatched directly to their corresponding
     * visitor methods.
     *
     * @param k       the compound key identifying the current node
     * @param value   the value of the current node
     * @param visitor the visitor used to process the node
     */
    void walk(String k, Object value, TomlVisitor visitor) {    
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

    /**
     * Visits a map node and recursively traverses its entries.
     *
     * <p>Each child key is qualified with the current node's key,
     * separated by a dot ({@code .}), to construct a compound key.
     * If the current key is empty, the child key is used directly.
     *
     * @param k       the compound key identifying the current map
     * @param map     the map node to traverse
     * @param visitor the visitor used to process the node and its descendants
     */
    private void walkMap(String k, Map<String, Object> map, TomlVisitor visitor) {
        /* dispatch visit for map node */
        visitor.visitMap(k, map, toml);
        map.forEach((key, value) -> {        /* traverse the map */
            if (k.equals("")) /* root level keys detection */
                walk(key, value, visitor);
            else
                walk(k + "." + key, value, visitor);
        });
    }

    /**
     * Visits a list node and recursively traverses its elements.
     *
     * <p>Each element is identified using the current node's key
     * followed by its zero-based index enclosed in square brackets
     * (e.g., {@code items[0]}).
     *
     * @param k       the compound key identifying the current list
     * @param list    the list node to traverse
     * @param visitor the visitor used to process the node and its descendants
     */
    private void walkArray(String k, List<?> list, TomlVisitor visitor) {
        /* dispatch visit for list node */
        visitor.visitArray(k, list, toml);
        for (int i = 0; i < list.size(); i++) {    /* traverse the map */
            walk(k + "[" + i + "]", list.get(i), visitor);
        }
    }
}