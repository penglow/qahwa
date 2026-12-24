import java.lang.reflect.*;
import java.net.URI;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

// How many class id ranges does an interface need, and how full is one shared dispatch table?
// Uses reflection on the running JDK's classes as a stand-in for a large class hierarchy.
class HierarchyShape {
    static Map<Class<?>, List<Class<?>>> children = new HashMap<>();
    static List<Class<?>> order = new ArrayList<>();

    static void visit(Class<?> c) {
        if (!Modifier.isAbstract(c.getModifiers())) order.add(c);
        for (Class<?> k : children.getOrDefault(c, List.of())) visit(k);
    }

    static void supers(Class<?> c, Set<Class<?>> out) {
        for (; c != null; c = c.getSuperclass()) for (Class<?> i : c.getInterfaces()) if (out.add(i)) supers(i, out);
    }

    static Set<Class<?>> supers(Class<?> c) {
        Set<Class<?>> out = new HashSet<>();
        supers(c, out);
        return out;
    }

    static String selector(Method m) {
        return m.getName() + Arrays.toString(m.getParameterTypes()) + m.getReturnType().getName();
    }

    static void collect(Class<?> c, Map<String, Method> out) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) for (Method m : k.getDeclaredMethods())
            if (!Modifier.isStatic(m.getModifiers()) && !Modifier.isPrivate(m.getModifiers()) && !Modifier.isAbstract(m.getModifiers()))
                out.putIfAbsent(selector(m), m);
        for (Class<?> i : supers(c)) for (Method m : i.getDeclaredMethods())
            if (m.isDefault()) out.putIfAbsent(selector(m), m);
    }

    public static void main(String[] args) throws Exception {
        for (Set<String> packages : List.of(Set.of("java/util", "java/util/function"),
                Set.of("java/lang", "java/util", "java/util/function", "java/util/stream", "java/math", "java/io"))) {
            children.clear();
            order.clear();
            Set<Class<?>> all = new LinkedHashSet<>();
            Path base = FileSystems.getFileSystem(URI.create("jrt:/")).getPath("/modules/java.base");
            for (String p : packages.stream().sorted().toList()) try (Stream<Path> files = Files.list(base.resolve(p))) {
                for (Path f : files.sorted().toList()) if (f.toString().endsWith(".class") && !f.toString().endsWith("-info.class")) {
                    String n = base.relativize(f).toString().replace('/', '.');
                    for (Class<?> c = Class.forName(n.substring(0, n.length() - 6), false, null); c != null; c = c.getSuperclass()) all.add(c);
                }
            }
            for (Class<?> c : all) if (!c.isInterface() && c.getSuperclass() != null) children.computeIfAbsent(c.getSuperclass(), k -> new ArrayList<>()).add(c);
            // Brothers that implement the same interfaces become neighbours.
            for (List<Class<?>> l : children.values()) l.sort(Comparator.comparing(
                (Class<?> c) -> supers(c).stream().map(Class::getName).sorted().collect(Collectors.joining(","))).thenComparing(Class::getName));
            visit(Object.class);

            Map<Class<?>, BitSet> implementers = new HashMap<>();
            Map<String, TreeMap<Integer, Method>> rows = new TreeMap<>();
            long vtableSlots = 0;
            for (int id = 0; id < order.size(); id++) {
                for (Class<?> i : supers(order.get(id))) implementers.computeIfAbsent(i, k -> new BitSet()).set(id);
                Map<String, Method> methods = new HashMap<>();
                collect(order.get(id), methods);
                vtableSlots += methods.size();
                for (var e : methods.entrySet()) rows.computeIfAbsent(e.getKey(), k -> new TreeMap<>()).put(id, e.getValue());
            }
            TreeMap<Integer, Integer> histogram = new TreeMap<>();
            int narrow = 0;
            for (BitSet b : implementers.values()) {
                int ranges = 0;
                for (int i = b.nextSetBit(0); i >= 0; i = b.nextSetBit(b.nextClearBit(i))) ranges++;
                histogram.merge(ranges, 1, Integer::sum);
                if (ranges > 3 && b.length() - b.nextSetBit(0) <= 64) narrow++;
            }
            rows.values().removeIf(r -> new HashSet<>(r.values()).size() == 1); // one target: a direct call
            List<TreeMap<Integer, Method>> byWidth = new ArrayList<>(rows.values());
            byWidth.sort(Comparator.comparing(r -> -r.size()));
            BitSet used = new BitSet();
            long start = System.nanoTime();
            int entries = 0;
            for (var r : byWidth) {
                int first = r.firstKey(), at = used.nextClearBit(0);
                next: for (; ; at = used.nextClearBit(at + 1)) {
                    for (int id : r.keySet()) if (used.get(at + id - first)) continue next;
                    break;
                }
                for (int id : r.keySet()) used.set(at + id - first);
                entries += r.size();
            }
            if (used.cardinality() != entries) throw new AssertionError("overlapping rows");
            long us = (System.nanoTime() - start) / 1000;
            System.out.printf("%s%n  %d concrete classes, %d implemented interfaces%n", new TreeSet<>(packages), order.size(), implementers.size());
            System.out.printf("  id ranges per interface -> interfaces: %s; more than 3 ranges but within 64 ids: %d%n", histogram, narrow);
            System.out.printf("  %d selectors with 2+ targets, %d entries, table length %d (%.1f%% full), cold packing %d us; separate full vtables would need %d slots%n",
                rows.size(), entries, used.length(), 100.0 * entries / used.length(), us, vtableSlots);
        }
    }
}
