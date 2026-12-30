import java.io.*;
import java.lang.module.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/**
 * Names of the JDK as lists, after one byte that goes into every hash. A list is: the length of its key, the key, the number of names (two bytes, low one
 * first), and for each name a hash of 16 bits, the most frequent hashes first and then the smaller value first. Frequency is how many lists have the
 * hash. The keys: a package of java.base, whose names are its public classes; `module`, whose names are the modules; `package`, whose names are the
 * packages of all other modules; `+` and such a package of `java.`, whose names are its public classes that java.base has too, such as `List` of
 * `java.awt`; and each class of our library, whose names are the public and protected members that it has in the JDK.
 * The first byte is chosen so that no package seems to have a class of our library that it does not have.
 */
class JdkNames {
    static int salt;
    record Item(String key, Collection<String> names) {}

    static int hash(String name) {
        int h = 0x811C9DC5 ^ salt;
        for (byte b : name.getBytes()) h = (h ^ b & 0xFF) * 0x01000193;
        return (h ^ h >>> 16) & 0xFFFF;
    }

    static void list(OutputStream out, String key, Collection<String> names, Map<Integer, Integer> freq) throws IOException {
        var hashes = names.stream().mapToInt(JdkNames::hash).distinct().boxed()
            .sorted(Comparator.comparingInt((Integer h) -> -freq.get(h)).thenComparingInt(h -> h)).toList();
        out.write(key.length());
        out.write(key.getBytes());
        out.write(hashes.size());
        out.write(hashes.size() >> 8);
        for (int h : hashes) {
            out.write(h);
            out.write(h >> 8);
        }
    }

    static TreeSet<String> classes(String module, String packageName) throws Exception {
        var names = new TreeSet<String>();
        try (var files = Files.list(FileSystems.getFileSystem(java.net.URI.create("jrt:/")).getPath("modules/" + module, packageName.replace('.', '/')))) {
            for (var f : files.toList()) {
                var name = f.getFileName().toString().replace(".class", "");
                if (!f.toString().endsWith(".class") || name.contains("$") || name.contains("-")) continue;
                if (Modifier.isPublic(Class.forName(packageName + "." + name, false, ClassLoader.getSystemClassLoader()).getModifiers())) names.add(name);
            }
        }
        return names;
    }

    public static void main(String[] args) throws Exception {
        var ours = new TreeSet<String>();
        for (int i = 1; i < args.length; i++) ours.add(args[i].replaceAll(".*/|\\.java", ""));
        var exports = new TreeSet<>(ModuleFinder.ofSystem().find("java.base").orElseThrow().descriptor().exports());
        var packages = new ArrayList<Item>();
        for (var e : exports) if (!e.isQualified()) packages.add(new Item(e.source(), classes("java.base", e.source())));
        var lists = new ArrayList<Collection<String>>();
        for (var p : packages) lists.add(p.names());
        while (lists.stream().anyMatch(l -> {
            var hashes = l.stream().map(JdkNames::hash).collect(Collectors.toSet());
            return ours.stream().anyMatch(o -> !l.contains(o) && hashes.contains(hash(o)));
        })) salt++;
        var entries = new ArrayList<Item>(packages);
        var modules = new TreeSet<String>();
        var others = new TreeSet<String>();
        var base = new TreeSet<String>();
        for (var m : ModuleFinder.ofSystem().findAll()) {
            var d = m.descriptor();
            modules.add(d.name());
            for (var e : d.exports()) if (!d.name().equals("java.base") && !e.isQualified()) others.add(e.source());
        }
        for (var p : packages) base.addAll(p.names());
        entries.add(new Item("module", modules));
        entries.add(new Item("package", others));
        for (var name : modules) {
            for (var e : new TreeSet<>(ModuleFinder.ofSystem().find(name).orElseThrow().descriptor().exports())) {
                if (e.isQualified() || !e.source().startsWith("java.") || name.equals("java.base")) continue;
                var both = classes(name, e.source());
                both.retainAll(base);
                if (!both.isEmpty()) entries.add(new Item("+" + e.source(), both));
            }
        }
        for (int i = 1; i < args.length; i++) {
            var name = args[i].replace(".java", "").replace('/', '.');
            Class<?> c;
            try {
                c = Class.forName(name);
            } catch (ClassNotFoundException e) {
                continue; // a helper of our library
            }
            var names = new TreeSet<String>();
            for (var m : c.getDeclaredMethods()) if (!m.isSynthetic() && (m.getModifiers() & (Modifier.PUBLIC | Modifier.PROTECTED)) != 0) names.add(m.getName());
            for (var m : c.getMethods()) if (!m.isSynthetic()) names.add(m.getName());
            for (var f : c.getDeclaredFields()) if ((f.getModifiers() & (Modifier.PUBLIC | Modifier.PROTECTED)) != 0) names.add(f.getName());
            for (var k : c.getDeclaredClasses()) names.add(k.getSimpleName());
            entries.add(new Item(name, names));
        }
        var freq = new HashMap<Integer, Integer>();
        for (var item : entries) {
            var seen = new HashSet<Integer>();
            for (var name : item.names()) {
                int h = hash(name);
                if (seen.add(h)) freq.merge(h, 1, Integer::sum);
            }
        }
        var out = new ByteArrayOutputStream();
        out.write(salt);
        for (var item : entries) list(out, item.key(), item.names(), freq);
        Files.write(Path.of(args[0]), out.toByteArray());
        System.out.println(out.size() + " bytes");
    }
}
