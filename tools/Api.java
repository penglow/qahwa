import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/**
 * Compares the library's signatures with the JDK's and writes docs/api.md. See tools/api.
 * The input is what `qahwac api` prints; this program writes the same lines for the classes of the JDK.
 */
class Api {
    static String shown(Type t) {
        return switch (t) {
            case Class<?> c when c.isArray() -> shown(c.getComponentType()) + "[]";
            case Class<?> c -> c.getName();
            case GenericArrayType a -> shown(a.getGenericComponentType()) + "[]";
            case ParameterizedType p -> shown(p.getRawType()) + "<" + all(p.getActualTypeArguments(), ", ") + ">";
            case WildcardType w when w.getLowerBounds().length > 0 -> "? super " + shown(w.getLowerBounds()[0]);
            case WildcardType w when w.getUpperBounds()[0] == Object.class -> "?";
            case WildcardType w -> "? extends " + shown(w.getUpperBounds()[0]);
            case TypeVariable<?> v -> (v.getGenericDeclaration() instanceof Class ? "C" : "M") + List.of(v.getGenericDeclaration().getTypeParameters()).indexOf(v);
            default -> throw new IllegalArgumentException(t.toString());
        };
    }

    static String all(Type[] types, String between) {
        return Stream.of(types).map(Api::shown).collect(Collectors.joining(between));
    }

    static String bounds(TypeVariable<?>[] vars) {
        if (vars.length == 0) return "";
        return Stream.of(vars).map(v -> all(v.getBounds(), " & ")).collect(Collectors.joining(", ", "<", ">"));
    }

    static String words(int m) {
        return (Modifier.isProtected(m) ? "protected " : "") + (Modifier.isStatic(m) ? "static " : "") + (Modifier.isAbstract(m) ? "abstract " : "") + (Modifier.isFinal(m) ? "final " : "");
    }

    static boolean seen(int m) {
        return Modifier.isPublic(m) || Modifier.isProtected(m);
    }

    static String of(Executable x, String name, Type result) {
        return words(x.getModifiers()) + name + bounds(x.getTypeParameters()) + "(" + all(x.getGenericParameterTypes(), ", ") + ")" + (x.isVarArgs() ? "..." : "") + " : " + shown(result);
    }

    static String of(Field f) throws IllegalAccessException {
        String value = "";
        if (Modifier.isStatic(f.getModifiers()) && Modifier.isFinal(f.getModifiers()) && f.getType().isPrimitive()) {
            value = " = " + switch (f.get(null)) {
                case Float x -> Integer.toHexString(Float.floatToRawIntBits(x));
                case Double x -> Long.toHexString(Double.doubleToRawLongBits(x));
                case Character x -> "" + (int) x;
                case Object x -> x;
            };
        }
        return words(f.getModifiers()) + f.getName() + " : " + shown(f.getGenericType()) + value;
    }

    static String header(Class<?> c) {
        var above = new ArrayList<Type>();
        if (c.getGenericSuperclass() != null) above.add(c.getGenericSuperclass());
        above.addAll(List.of(c.getGenericInterfaces()));
        String kind = c.isInterface() ? "abstract interface " : "class ";
        return words(c.getModifiers() & ~(c.isInterface() ? Modifier.ABSTRACT : 0)) + kind + c.getName() + bounds(c.getTypeParameters()) + " : " + all(above.toArray(Type[]::new), ", ");
    }

    /** The members of a class by their line, also those of superclasses that nobody else sees. */
    static Map<String, Member> members(Class<?> c) throws IllegalAccessException {
        var all = new LinkedHashMap<String, Member>();
        for (var f : c.getDeclaredFields()) if (seen(f.getModifiers())) all.put(of(f), f);
        for (var k : c.getDeclaredConstructors()) if (seen(k.getModifiers())) all.put(of(k, "<init>", void.class), k);
        var replaced = new HashSet<String>();
        for (Class<?> d = c; d != null && (d == c || !Modifier.isPublic(d.getModifiers())); d = d.getSuperclass()) {
            for (var m : d.getDeclaredMethods()) {
                boolean first = d == c || !replaced.contains(m.getName() + Arrays.toString(m.getParameterTypes()));
                if (seen(m.getModifiers()) && !m.isSynthetic() && first) all.put(of(m, m.getName(), m.getGenericReturnType()), m);
            }
            for (var m : d.getDeclaredMethods()) {
                if (!m.isSynthetic()) replaced.add(m.getName() + Arrays.toString(m.getParameterTypes()));
            }
        }
        return all;
    }

    static Set<String> supers(String header) {
        String all = header.substring(header.indexOf(" : ") + 3);
        // Not at the commas between type arguments.
        return new TreeSet<>(List.of(all.split(", (?![^<]*>)")));
    }

    /** As a programmer reads it: no `public`, no packages, no exceptions. */
    static String readable(Member m) {
        String text = m instanceof Executable x ? x.toGenericString() : ((Field) m).toGenericString();
        text = text.replaceAll(" throws .*", "").replaceAll("\\b(public|abstract|default|native|synchronized|transient) ", "");
        String owner = m.getDeclaringClass().getName();
        text = text.replace(owner + "." + m.getName() + "(", m.getName() + "(").replace(owner + "." + m.getName(), m.getName());
        return text.replaceAll("\\b([a-z]+\\.)+(?=[A-Z])", "").replace(",", ", ").replaceAll(",  +", ", ");
    }

    static int wrong = 0;

    static void differs(String where, String what) {
        System.out.println(where + ": " + what);
        wrong++;
    }

    public static void main(String[] args) throws Exception {
        var ours = new LinkedHashMap<String, List<String>>();
        List<String> last = null;
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            if (line.startsWith("  ")) last.add(line.substring(2));
            else ours.put(line, last = new ArrayList<>());
        }
        var out = new StringBuilder();
        int there = 0;
        var parts = new TreeMap<String, String>();
        for (var entry : ours.entrySet()) {
            String line = entry.getKey();
            Class<?> c = Class.forName(line.replaceFirst(" : .*", "").replaceFirst("<.*", "").replaceFirst(".* ", ""));
            String real = header(c);
            if (!line.replaceFirst(" : .*", "").equals(real.replaceFirst(" : .*", ""))) differs(line, "the JDK has " + real);
            var more = supers(line);
            more.removeAll(supers(real));
            more.remove("");
            if (!more.isEmpty()) differs(line, "not in the JDK: " + more);
            var left = members(c);
            var lines = new ArrayList<String>();
            var later = new HashSet<String>();
            for (String m : entry.getValue()) {
                // The methods of the JDK's lambdas, which stack traces name.
                if (m.contains("lambda$")) continue;
                if (m.startsWith("later ")) {
                    // Its result may be a type that is not there yet either, written as Object, and it cannot be abstract.
                    var start = m.substring(6).replaceAll(" : .*", " : ");
                    if (left.keySet().stream().noneMatch(k -> k.replaceFirst("^abstract ", "").startsWith(start))) differs(c.getName(), "not in the JDK: " + m);
                    continue;
                }
                Member real2 = left.remove(m);
                // The streams' code is in their interfaces, so that no class has to declare every method again.
                if (real2 == null && c.isInterface() && c.getPackageName().equals("java.util.stream")) real2 = left.remove("abstract " + m);
                // An enum in the JDK, which gets this method from Enum.
                if (real2 == null && c.isEnum() && m.equals("toString() : java.lang.String")) continue;
                if (real2 == null) {
                    differs(c.getName(), "not in the JDK: " + m);
                    continue;
                }
                lines.add(readable(real2));
            }
            there += lines.size();
            Collections.sort(lines);
            String name = c.getCanonicalName().substring(c.getPackageName().length() + 1);
            var text = new StringBuilder("### " + name + "\n\n");
            if (!lines.isEmpty()) text.append("```java\n" + String.join("\n", lines) + "\n```\n\n");
            var names = new TreeMap<String, Integer>();
            for (var m : left.values()) names.merge(m instanceof Constructor ? "constructors" : m.getName(), 1, Integer::sum);
            if (!names.isEmpty()) {
                text.append("Not there yet: " + names.entrySet().stream().map(e -> "`" + e.getKey() + "`" + (e.getValue() > 1 ? " (" + e.getValue() + ")" : "")).collect(Collectors.joining(", ")) + "\n\n");
            }
            parts.put(c.getPackageName() + "." + name, text.toString());
        }
        out.append("# What Qahwa has of Java's library\n\nWritten by `tools/api`, which also checks that every class and member here has exactly the JDK 25's signature. A number in brackets counts methods with the same name. " + parts.size() + " classes, " + there + " members.\n\n");
        String in = "";
        for (var part : parts.entrySet()) {
            String p = part.getKey().replaceFirst("\\.[A-Z].*", "");
            if (!p.equals(in)) out.append("## " + p + "\n\n");
            in = p;
            out.append(part.getValue());
        }
        Path file = Path.of(args[1]);
        String text = out.toString().stripTrailing() + "\n";
        if (args.length > 2) {
            if (!Files.exists(file) || !Files.readString(file).equals(text)) differs(file.toString(), "is old; run tools/api");
        } else {
            Files.writeString(file, text);
        }
        System.out.println(parts.size() + " classes, " + there + " members, " + wrong + " different from the JDK");
        System.exit(wrong > 0 ? 1 : 0);
    }
}
