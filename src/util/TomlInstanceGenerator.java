package util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.moandjiezana.toml.Toml;

class Spec<T> {
    final String   key;
    final Class<T> type;
    final boolean  required;
    final T        defaultValue;

    Spec(String key, Class<T> type, boolean required, T defaultValue) {
        this.key = key;
        this.type = type;
        this.required = required;
        this.defaultValue = defaultValue;
    }

    static <T> Spec<T> required(String key, Class<T> type) {
        return new Spec<>(key, type, true, null);
    }

    static <T> Spec<T> optional(String key, Class<T> type, T defaultValue) {
        return new Spec<>(key, type, true, defaultValue);
    }

    Object read(Toml toml) {
        Class<?> t = this.type;
        if (t == String.class)  return toml.getString(this.key);
        if (t == Long.class)    return toml.getLong(this.key);
        if (t == Boolean.class) return toml.getBoolean(this.key);
        if (t == Double.class)  return toml.getDouble(this.key);
        if (t == List.class)    return toml.getList(this.key);
        throw new IllegalArgumentException("Unsupported type: " + t);
    }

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
     * Reads the base toml and creates configuration instances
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