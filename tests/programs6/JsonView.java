import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JsonView {
    sealed interface Json permits JNull, JBool, JNum, JStr, JArr, JObj {
    }

    record JNull() implements Json {
    }

    record JBool(boolean value) implements Json {
    }

    record JNum(double value) implements Json {
    }

    record JStr(String value) implements Json {
        JStr {
            if (value == null) {
                throw new IllegalArgumentException("string cannot be null");
            }
        }
    }

    record JArr(List<Json> items) implements Json {
        JArr {
            items = List.copyOf(items);
        }
    }

    record Field(String key, Json value) {
        Field {
            if (key == null || key.isBlank()) {
                throw new IllegalArgumentException("bad key");
            }
        }
    }

    record JObj(List<Field> fields) implements Json {
        JObj {
            fields = List.copyOf(fields);
        }

        Json get(String key) {
            for (Field field : fields) {
                if (field.key().equals(key)) {
                    return field.value();
                }
            }
            return null;
        }
    }

    static Json obj(Field... fields) {
        return new JObj(List.of(fields));
    }

    static Json arr(Json... items) {
        return new JArr(List.of(items));
    }

    static String compact(Json json) {
        return switch (json) {
            case JNull n -> "null";
            case JBool(var value) -> Boolean.toString(value);
            case JNum(var value) -> {
                if (value == Math.rint(value)) {
                    yield Long.toString((long) value);
                }
                yield String.format("%.2f", value);
            }
            case JStr(var value) -> "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
            case JArr(var items) -> {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < items.size(); i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    sb.append(compact(items.get(i)));
                }
                yield sb.append(']').toString();
            }
            case JObj(var fields) -> {
                StringBuilder sb = new StringBuilder("{");
                for (int i = 0; i < fields.size(); i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    sb.append('"').append(fields.get(i).key()).append("\": ");
                    sb.append(compact(fields.get(i).value()));
                }
                yield sb.append('}').toString();
            }
        };
    }

    static void pretty(Json json, int indent, StringBuilder out) {
        String pad = "  ".repeat(indent);
        switch (json) {
            case JArr(var items) when items.isEmpty() -> out.append("[]");
            case JArr(var items) -> {
                out.append("[\n");
                for (int i = 0; i < items.size(); i++) {
                    out.append("  ".repeat(indent + 1));
                    pretty(items.get(i), indent + 1, out);
                    out.append(i + 1 < items.size() ? ",\n" : "\n");
                }
                out.append(pad).append(']');
            }
            case JObj(var fields) when fields.isEmpty() -> out.append("{}");
            case JObj(var fields) -> {
                out.append("{\n");
                for (int i = 0; i < fields.size(); i++) {
                    Field field = fields.get(i);
                    out.append("  ".repeat(indent + 1)).append('"').append(field.key()).append("\": ");
                    pretty(field.value(), indent + 1, out);
                    out.append(i + 1 < fields.size() ? ",\n" : "\n");
                }
                out.append(pad).append('}');
            }
            default -> out.append(compact(json));
        }
    }

    static String typeOf(Json json) {
        return switch (json) {
            case null -> "missing";
            case JNull n -> "null";
            case JBool b -> "bool";
            case JNum n -> "number";
            case JStr s -> "string";
            case JArr a -> "array";
            case JObj o -> "object";
        };
    }

    static int countNodes(Json json) {
        return switch (json) {
            case JNull n -> 1;
            case JBool b -> 1;
            case JNum n -> 1;
            case JStr s -> 1;
            case JArr(var items) -> 1 + items.stream().mapToInt(JsonView::countNodes).sum();
            case JObj(var fields) -> 1 + fields.stream().mapToInt(f -> countNodes(f.value())).sum();
        };
    }

    static List<String> keysOf(Json json) {
        if (json instanceof JObj(var fields)) {
            List<String> keys = new ArrayList<>();
            for (Field field : fields) {
                keys.add(field.key());
            }
            return keys;
        }
        return List.of();
    }

    static Json walk(Json root, String path) {
        Json current = root;
        for (String part : path.split("\\.")) {
            if (current == null) {
                return null;
            }
            if (current instanceof JObj object) {
                current = object.get(part);
            } else if (current instanceof JArr array && part.matches("[0-9]+")) {
                int index = Integer.parseInt(part);
                current = index < array.items().size() ? array.items().get(index) : null;
            } else {
                return null;
            }
        }
        return current;
    }

    public static void main(String[] args) {
        Json doc = obj(
                new Field("name", new JStr("harbor ledger")),
                new Field("active", new JBool(true)),
                new Field("version", new JNum(3)),
                new Field("ratio", new JNum(0.75)),
                new Field("tags", arr(new JStr("alpha"), new JStr("beta"), new JStr("gamma"))),
                new Field("owner", obj(
                        new Field("id", new JNum(42)),
                        new Field("roles", arr(new JStr("editor"), new JStr("viewer"))),
                        new Field("deleted", new JNull()))),
                new Field("empty", obj()),
                new Field("points", arr(
                        obj(new Field("x", new JNum(1)), new Field("y", new JNum(2))),
                        obj(new Field("x", new JNum(3)), new Field("y", new JNum(4))))));

        System.out.println("json types: Json, JObj, Field");
        StringBuilder builder = new StringBuilder();
        pretty(doc, 0, builder);
        System.out.println(builder);
        System.out.println("compact: " + compact(doc));
        System.out.println("nodes: " + countNodes(doc) + ", root keys: " + keysOf(doc));
        System.out.println("type of root: " + typeOf(doc) + ", missing: " + typeOf(walk(doc, "owner.nope")));
        System.out.println("owner keys: " + keysOf(doc instanceof JObj o ? o.get("owner") : null));

        List<String> paths = List.of(
                "name",
                "owner.roles.1",
                "points.1.y",
                "tags.2",
                "owner.deleted",
                "missing.path",
                "tags.9");
        for (String path : paths) {
            Json found = walk(doc, path);
            System.out.printf("%-16s %-8s %s%n", path, typeOf(found), found == null ? "-" : compact(found));
        }

        Map<String, Integer> typeCounts = new LinkedHashMap<>();
        countTypes(doc, typeCounts);
        System.out.println("type histogram: " + typeCounts);
        System.out.println("roles join: " + String.join("/", List.of("editor", "viewer")));
        System.out.println("pretty size: " + builder.length() + " chars (" + builder.toString().lines().count() + " lines)");
    }

    static void countTypes(Json json, Map<String, Integer> counts) {
        String type = typeOf(json);
        counts.merge(type, 1, Integer::sum);
        switch (json) {
            case JArr(var items) -> items.forEach(item -> countTypes(item, counts));
            case JObj(var fields) -> fields.forEach(field -> countTypes(field.value(), counts));
            default -> {
            }
        }
    }
}
