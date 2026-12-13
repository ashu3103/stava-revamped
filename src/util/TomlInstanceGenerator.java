package util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.moandjiezana.toml.Toml;

/**
 * Defines the schema for a TOML configuration parameter.
 *
 * <p>A specification associates a dotted key with its expected Java type,
 * whether the parameter is required, and its default value when optional.
 * It also provides utilities for retrieving and validating parameter values
 * from TOML configurations.
 *
 * @param <T> the expected Java type of the parameter
 */
class Spec<T> {
    final String   key;
    final Class<T> type;
    final boolean  required;
    final T        defaultValue;

    /**
     * Creates a parameter specification.
     *
     * @param key the dotted key identifying the parameter in the TOML hierarchy
     * @param type the expected Java type of the parameter
     * @param required whether the parameter must be present in the configuration
     * @param defaultValue the default value to use when the parameter is absent
     */
    Spec(String key, Class<T> type, boolean required, T defaultValue) {
        this.key = key;
        this.type = type;
        this.required = required;
        this.defaultValue = defaultValue;
    }

    /**
     * Creates a specification for a mandatory parameter.
     *
     * @param key the dotted key identifying the parameter
     * @param type the expected Java type of the parameter
     * @param <T> the expected Java type of the parameter
     * @return a specification representing a required parameter
     */
    static <T> Spec<T> required(String key, Class<T> type) {
        return new Spec<>(key, type, true, null);
    }

    /**
     * Creates a specification for an optional parameter with a default value.
     *
     * @param key the dotted key identifying the parameter
     * @param type the expected Java type of the parameter
     * @param defaultValue the value to use when the parameter is absent
     * @param <T> the expected Java type of the parameter
     * @return a specification representing an optional parameter
     */
    static <T> Spec<T> optional(String key, Class<T> type, T defaultValue) {
        return new Spec<>(key, type, false, defaultValue);
    }

    /**
     * Retrieves the parameter value from a TOML document using its
     * expected type.
     *
     * <p>Delegates value retrieval to the corresponding type-specific
     * accessor provided by {@link Toml}.
     *
     * @param toml the TOML document containing the parameter
     * @return the retrieved parameter value, or {@code null} if the key
     *         is absent
     * @throws IllegalArgumentException if the specified type is unsupported
     */
    Object read(Toml toml) {
        Class<?> t = this.type;
        if (t == String.class)  return toml.getString(this.key);
        if (t == Long.class)    return toml.getLong(this.key);
        if (t == Boolean.class) return toml.getBoolean(this.key);
        if (t == Double.class)  return toml.getDouble(this.key);
        if (t == List.class)    return toml.getList(this.key);
        throw new IllegalArgumentException("Unsupported type: " + t);
    }

    /**
     * Validates and converts a raw parameter value to its expected Java type.
     *
     * <p>Allows compatible numeric conversions where applicable. For example,
     * integral values represented by {@link Integer}, {@link Short}, or
     * {@link Byte} are converted to {@link Long}, while any {@link Number}
     * can be converted to {@link Double}. List values are copied to prevent
     * modifications to the original list.
     *
     * @param raw the value to validate and convert
     * @return the value converted to the expected type
     * @throws IllegalArgumentException if the value is {@code null},
     *         incompatible with the expected type, or the specified type
     *         is unsupported
     */
    Object cast(Object raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Null value for key: " + this.key);
        }
        Class<?> t = this.type;

        if (t == String.class) {
            if (raw instanceof String) return raw;
        } else if (t == Long.class) {
            // accept any integral number, reject 1.5 / "5" / true
            if (raw instanceof Long) return raw;
            if (raw instanceof Integer || raw instanceof Short || raw instanceof Byte) {
                return ((Number) raw).longValue();
            }
        } else if (t == Double.class) {
            // accept any number, since 5 is a reasonable value for a double key
            if (raw instanceof Number) return ((Number) raw).doubleValue();
        } else if (t == Boolean.class) {
            if (raw instanceof Boolean) return raw;
        } else if (t == List.class) {
            if (raw instanceof List) return new ArrayList<>((List<?>) raw);  // defensive copy
        } else {
            throw new IllegalArgumentException("Unsupported type: " + t);
        }

        throw new IllegalArgumentException(
            "Key " + this.key + " expects " + t.getSimpleName()
            + " but got " + raw.getClass().getSimpleName());
    }
}

/**
 * Generates TOML configuration instances from a base configuration.
 *
 * <p>Expands configuration parameters defined under the {@code matrix}
 * section using Cartesian-product combinations. Parameters defined under
 * {@code link} sections are combined element-wise and subsequently merged
 * with the generated matrix combinations.
 *
 * <p>Each resulting configuration is constructed according to the parameter
 * specifications defined in {@link #SPECS}. Required parameters must be
 * provided, while optional parameters use their specified default values
 * when absent.
 */
public class TomlInstanceGenerator {
    static List<Map<String, Object>> matrixCartesianResult = new ArrayList<>();
    static List<Map<String, Object>> linkElementWiseResult = new ArrayList<>();

    static final List<Spec<?>> SPECS = List.of(
        // [jdk]
        Spec.required("jdk.version", Long.class),
        Spec.required("jdk.install-path", String.class),

        // [tamiflex]
        Spec.required("tamiflex.poa-jar-path", String.class),
        Spec.required("tamiflex.poa-out-path", String.class),

        // [soot]
        Spec.required("soot.soot-jar-path", String.class),

        // [soot.args]
        Spec.optional("soot.args.whole-program", Boolean.class, false),
        Spec.optional("soot.args.application", Boolean.class, true),
        Spec.optional("soot.args.allow-phantom-refs", Boolean.class, false),
        Spec.optional("soot.args.keep-bytecode-offset", Boolean.class, false),
        Spec.optional("soot.args.keep-offset", Boolean.class, false),
        Spec.optional("soot.args.keep-line-number", Boolean.class, false),
        Spec.optional("soot.args.prepend-classpath", Boolean.class, false),
        Spec.optional("soot.args.classpath", List.class, List.of()),
        Spec.optional("soot.args.main-class", String.class, ""),
        Spec.optional("soot.args.process-dir", List.class, List.of()),
        Spec.optional("soot.args.include", List.class, List.of()),
        Spec.optional("soot.args.output-format", String.class, "jimple"),
        Spec.optional("soot.args.output-dir", String.class, "out"),
        Spec.optional("soot.args.phase", List.class, List.of()),
        Spec.optional("soot.args.extra", List.class, List.of()),

        // [benchmark]
        Spec.required("benchmark.name", String.class),
        Spec.required("benchmark.bench-jar-path", String.class),
        Spec.required("benchmark.suite", String.class),
        Spec.optional("benchmark.iteration", Long.class, 1L),
        Spec.optional("benchmark.size", String.class, "default")
    );

    /**
     * Generates configuration instances from the supplied base TOML document.
     *
     * <p>Processes the {@code matrix} section to generate Cartesian-product
     * combinations, then processes each {@code link} section to generate
     * element-wise combinations. The resulting combinations are consolidated
     * and used to construct individual TOML configuration instances.
     *
     * @param toml the base TOML configuration containing the matrix,
     *             link sections, and common parameters
     * @return a list of generated TOML configuration instances
     * @throws RuntimeException if configuration generation fails
     */
    public List<Toml> generateInstances(Toml toml) throws RuntimeException {
        List<Toml> tomls = new ArrayList<>();

        /* find the matrix */
        Toml matrixValues = toml.getTable("matrix");
        List<String> matrixKeySet = new ArrayList<>();
        getRecursiveKeys(matrixValues.toMap(), matrixKeySet, "");
        cartesianProductCombination(matrixKeySet, matrixValues, 0, new LinkedHashMap<>());

        /* find the links  */
        for (Map.Entry<String, Object> entry : toml.entrySet()) {
            matrixCartesianResult.clear();
            linkElementWiseResult.clear();
            String key = entry.getKey();

            if (key.startsWith("link")) {
                Toml values = toml.getTable(key);
                List<String> keySet = new ArrayList<>();
                getRecursiveKeys(values.toMap(), keySet, "");
                elementWiseCombinationOfLink(keySet, values);
                /* consolidate link with matrix */
                matrixCartesianResult = consolidateLinkIntoMatrix(matrixCartesianResult, linkElementWiseResult);
                linkElementWiseResult.clear();
            } else if (key.equals("predicate")) {
                // TODO(ashu3103): impl
            } else {
                // ignore
            }
        }

        System.out.println(matrixCartesianResult);

        /* create instances */
        for (Map<String, Object> tup : matrixCartesianResult) {
            Toml tomlInstance = generateInstance(tup, toml);
            tomls.add(tomlInstance);
        }

        return tomls;
    }

    /**
     * Constructs a TOML configuration instance from a parameter combination.
     *
     * <p>Iterates over the parameter specifications in {@link #SPECS} and
     * determines the value of each parameter using the following precedence:
     *
     * <ol>
     *   <li>Use the value from the supplied combination, if present.</li>
     *   <li>Otherwise, retrieve the value from the base TOML configuration,
     *       if present.</li>
     *   <li>Otherwise, use the default value for an optional parameter.</li>
     * </ol>
     *
     * <p>If a required parameter is missing, an exception is thrown.
     * The resulting parameter values are assembled into a nested map and
     * converted into a {@link Toml} object.
     *
     * @param tuple the parameter combination used to construct the instance
     * @param toml the base TOML configuration providing common parameter values
     * @return the generated TOML configuration instance
     * @throws IllegalArgumentException if a parameter value has an
     *         incompatible type
     * @throws IllegalStateException if a required parameter is missing
     */
    private Toml generateInstance(Map<String, Object> tuple, Toml toml) {
        Map<String, Object> newTomlMap = new LinkedHashMap<>();

        for (Spec<?> spec : SPECS) {
            Object value;
            if (tuple.containsKey(spec.key)) {
                value = spec.cast(tuple.get(spec.key));
            } else if (toml.contains(spec.key)) {
                value = spec.read(toml);
            } else if (spec.required) {
                throw new IllegalStateException("Missing key: " + spec.key + " in configuration");
            } else {
                value = spec.defaultValue;
            }

            if (value != null) {
                putPath(newTomlMap, spec.key, value);
            }
        }

        return TomlParserWrapper.mapToToml(newTomlMap);
    }

    /**
     * Combines matrix configurations with element-wise link configurations
     * using a Cartesian product.
     *
     * <p>Each matrix entry is merged with every link entry to produce a new
     * configuration combination. In case of duplicate keys, values from
     * the link entry take precedence.
     *
     * @param matrix the existing matrix combinations
     * @param link the element-wise link combinations
     * @return the merged configuration combinations
     */
    private List<Map<String, Object>> consolidateLinkIntoMatrix(
            List<Map<String, Object>> matrix,
            List<Map<String, Object>> link) {

        return matrix.stream()
            .flatMap(m1 -> link.stream().map(m2 -> {
                Map<String, Object> merged = new LinkedHashMap<>(m1);
                merged.putAll(m2);
                return merged;
            })).toList();
    }

    /**
     * Generates element-wise combinations of the values associated with
     * the supplied keys.
     *
     * <p>Values at the same index across different keys are grouped into
     * a single configuration combination. The number of combinations is
     * determined by the shortest list among the specified keys; any
     * remaining elements in longer lists are ignored.
     *
     * @param keys the dotted keys identifying the parameter lists
     * @param matrix the TOML table containing the parameter values
     */
    private void elementWiseCombinationOfLink(
            List<String> keys,
            Toml matrix) {

        int minSize = keys.stream()
            .mapToInt(key -> matrix.getList(key).size())
            .min()
            .orElse(0);

        for (int i = 0; i < minSize; i++) {
            Map<String, Object> current = new LinkedHashMap<>();

            for (String key : keys) {
                current.put(key, matrix.getList(key).get(i));
            }

            linkElementWiseResult.add(current);
        }
    }

    /**
     * Generates all possible combinations of parameter values using
     * a recursive Cartesian-product algorithm.
     *
     * <p>At each recursion level, selects one value from the list associated
     * with the current key. Once all keys have been processed, the resulting
     * combination is added to {@code matrixCartesianResult}.
     *
     * @param keys the dotted keys identifying the parameter lists
     * @param matrix the TOML table containing the parameter values
     * @param index the index of the key currently being processed
     * @param current the partially constructed parameter combination
     */
    private void cartesianProductCombination(
        List<String> keys,
        Toml matrix,
        int index,
        Map<String, Object> current
    ) {

        /* Base condition */
        if (index == keys.size()) {
            matrixCartesianResult.add(new LinkedHashMap<>(current));
            return;
        }

        String key = keys.get(index);
        List<Object> values = matrix.getList(key);

        for (Object ele : values) {
            current.put(key, ele);
            cartesianProductCombination(keys, matrix, index + 1, current);
        }

        current.remove(key);
    }

    /**
     * Recursively extracts the dotted paths of all list-valued leaves
     * from a nested TOML map.
     *
     * <p>Nested maps are traversed recursively, while lists are treated
     * as parameter collections and their corresponding dotted paths are
     * added to the supplied key list. Values of unsupported types cause
     * an exception to be thrown.
     *
     * @param map the TOML map to traverse
     * @param keys the list to which discovered dotted paths are appended
     * @param prefix the dotted path accumulated from parent keys
     * @throws NullPointerException if a map entry has a {@code null} value
     * @throws IllegalArgumentException if a leaf value is neither a map
     *         nor a list
     */
    private void getRecursiveKeys(Map<String, Object> map, List<String> keys, String prefix) {
        for (Map.Entry<String, Object> e : map.entrySet()) {
            String path = prefix.isEmpty() ? e.getKey() : prefix + "." + e.getKey();
            Object value = e.getValue();

            if (value == null) {
                throw new NullPointerException(
                    "Value unavailable at " + path
                );
            } else if (value instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> child = (Map<String, Object>) value;
                getRecursiveKeys(child, keys, path);
            } else if (value instanceof List) {
                keys.add(path);
            } else {
                throw new IllegalArgumentException(
                    "Unsupported type at " + path + ": " + value.getClass().getSimpleName());
            }
        }
    }

    /**
     * Inserts a value into a nested map using a dotted key as its path.
     *
     * <p>Creates intermediate maps whenever the corresponding path
     * components do not already resolve to maps. If an existing
     * intermediate value is not a map, it is replaced with a new map.
     *
     * @param root the root map into which the value is inserted
     * @param dottedKey the dot-separated path identifying the insertion location
     * @param value the value to insert at the specified path
     */
    @SuppressWarnings("unchecked")
    private static void putPath(Map<String, Object> root, String dottedKey, Object value) {
        String[] parts = dottedKey.split("\\.");
        Map<String, Object> cur = root;
        for (int i = 0; i < parts.length - 1; i++) {
            Object next = cur.get(parts[i]);
            if (!(next instanceof Map)) {          // missing or not a table: replace with a table
                next = new LinkedHashMap<String, Object>();
                cur.put(parts[i], next);
            }
            cur = (Map<String, Object>) next;
        }
        cur.put(parts[parts.length - 1], value);
    }
}