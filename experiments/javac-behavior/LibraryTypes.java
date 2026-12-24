import java.lang.reflect.*;
import java.net.URI;
import java.nio.file.*;
import java.util.*;

/** What java.base's public signatures (read by reflection) need from the checker's limits. */
class LibraryTypes {
    static int types, supers, superInSupertype, bounds, superInBound, superNested, maxDepth, maxNodes, maxChain;
    static String deepest = "", biggest = "";

    static int depth(Type t) {
        return switch (t) {
            case ParameterizedType p -> 1 + Arrays.stream(p.getActualTypeArguments()).mapToInt(LibraryTypes::depth).max().orElse(0);
            case GenericArrayType a -> depth(a.getGenericComponentType());
            case WildcardType w -> Math.max(depths(w.getUpperBounds()), depths(w.getLowerBounds()));
            default -> 0;
        };
    }
    static int depths(Type[] ts) { return Arrays.stream(ts).mapToInt(LibraryTypes::depth).max().orElse(0); }
    static int nodes(Type t) {
        return switch (t) {
            case ParameterizedType p -> 1 + Arrays.stream(p.getActualTypeArguments()).mapToInt(LibraryTypes::nodes).sum();
            case GenericArrayType a -> 1 + nodes(a.getGenericComponentType());
            case WildcardType w -> 1 + Arrays.stream(w.getLowerBounds()).mapToInt(LibraryTypes::nodes).sum() + Arrays.stream(w.getUpperBounds()).mapToInt(LibraryTypes::nodes).sum();
            default -> 1;
        };
    }
    static void see(Type t, Object where) {
        if (depth(t) > maxDepth) { maxDepth = depth(t); deepest = where + ": " + t; }
        if (nodes(t) > maxNodes) { maxNodes = nodes(t); biggest = where + ": " + t; }
    }
    static void bounds(TypeVariable<?>[] vs, Object where) {
        for (var v : vs) for (Type b : v.getBounds()) {
            bounds++;
            see(b, where);
            if (!b.getTypeName().contains("? super")) continue;
            superInBound++;
            // Fine when it is a direct argument of the bound, as in Comparable<? super T>.
            for (Type a : ((ParameterizedType) b).getActualTypeArguments())
                if (a.getTypeName().indexOf("? super", 1) > 0) { superNested++; System.out.println("nested ? super in a bound: " + where + ": " + b); }
        }
    }
    public static void main(String[] args) throws Exception {
        Path root = FileSystems.getFileSystem(URI.create("jrt:/")).getPath("/modules/java.base/java");
        List<Path> files;
        try (var s = Files.walk(root)) { files = s.filter(p -> p.toString().endsWith(".class")).toList(); }
        for (Path p : files) {
            Class<?> c = Class.forName(p.toString().substring("/modules/java.base/".length()).replace(".class", "").replace('/', '.'), false, null);
            if (!Modifier.isPublic(c.getModifiers()) && !Modifier.isProtected(c.getModifiers())) continue;
            types++;
            int chain = 0;
            for (Class<?> k = c; k != null; k = k.getSuperclass()) chain++;
            maxChain = Math.max(maxChain, chain);
            List<Type> up = new ArrayList<>(List.of(c.getGenericInterfaces()));
            if (c.getGenericSuperclass() != null) up.add(c.getGenericSuperclass());
            for (Type t : up) {
                supers++;
                see(t, c);
                if (t.getTypeName().contains("? super")) { superInSupertype++; System.out.println("? super in a supertype: " + c + ": " + t); }
            }
            bounds(c.getTypeParameters(), c);
            for (Method m : c.getDeclaredMethods()) {
                if (!Modifier.isPublic(m.getModifiers()) || m.isSynthetic()) continue;
                bounds(m.getTypeParameters(), m.getName());
                see(m.getGenericReturnType(), m.getName());
                for (Type t : m.getGenericParameterTypes()) see(t, m.getName());
            }
        }
        System.out.println(types + " public or protected types, " + supers + " declared supertypes, " + superInSupertype + " with ? super");
        System.out.println(bounds + " type-parameter bounds, " + superInBound + " with ? super, " + superNested + " nested deeper than one argument");
        System.out.println("deepest type " + maxDepth + ": " + deepest);
        System.out.println("largest type " + maxNodes + " nodes: " + biggest);
        System.out.println("longest superclass chain " + maxChain);
    }
}
