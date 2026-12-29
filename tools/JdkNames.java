import java.io.*;
import java.lang.module.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/**
 * Names of the JDK as lists, after one byte that goes into every hash. A list is: the length of its key, the key, the number of names (two bytes, low one
 * first), and for each name a hash of 16 bits, sorted. The keys: a package of java.base, whose names are its
 * public classes; `module`, whose names are the modules; `package`, whose names are the packages of all other
 * modules; `+` and such a package of `java.`, whose names are its public classes that java.base has too, such as
 * `List` of `java.awt`; and each class of our library, whose names are the public and protected
 * members that it has in the JDK.
 * The first byte is chosen so that no package seems to have a class of our library that it does not have.
 */
class JdkNames {
    static int salt;

    static int hash(String name) {
        int h = 0x811C9DC5 ^ salt;
        for (byte b : name.getBytes()) h = (h ^ b & 0xFF) * 0x01000193;
        return (h ^ h >>> 16) & 0xFFFF;
    }

    static void list(OutputStream out, String key, Collection<String> names) throws IOException {
        int[] hashes = names.stream().mapToInt(JdkNames::hash).distinct().sorted().toArray();
        out.write(key.length());
        out.write(key.getBytes());
        for (int h : IntStream.concat(IntStream.of(hashes.length), IntStream.of(hashes)).toArray()) {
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
        var lists = new ArrayList<Set<String>>();
        for (var e : ModuleFinder.ofSystem().find("java.base").orElseThrow().descriptor().exports()) if (!e.isQualified()) lists.add(classes("java.base", e.source()));
        while (lists.stream().anyMatch(l -> {
            var hashes = l.stream().map(JdkNames::hash).collect(Collectors.toSet());
            return ours.stream().anyMatch(o -> !l.contains(o) && hashes.contains(hash(o)));
        })) salt++;
        var out = new ByteArrayOutputStream();
        out.write(salt);
        var modules = new TreeSet<String>();
        var others = new TreeSet<String>();
        var base = new TreeSet<String>();
        for (var m : ModuleFinder.ofSystem().findAll()) {
            var d = m.descriptor();
            modules.add(d.name());
            for (var e : d.exports()) if (!d.name().equals("java.base") && !e.isQualified()) others.add(e.source());
        }
        for (var e : new TreeSet<>(ModuleFinder.ofSystem().find("java.base").orElseThrow().descriptor().exports())) {
            if (e.isQualified()) continue;
            var names = classes("java.base", e.source());
            base.addAll(names);
            list(out, e.source(), names);
        }
        list(out, "module", modules);
        list(out, "package", others);
        for (var name : modules) {
            for (var e : new TreeSet<>(ModuleFinder.ofSystem().find(name).orElseThrow().descriptor().exports())) {
                if (e.isQualified() || !e.source().startsWith("java.") || name.equals("java.base")) continue;
                var both = classes(name, e.source());
                both.retainAll(base);
                if (!both.isEmpty()) list(out, "+" + e.source(), both);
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
            list(out, name, names);
        }
        Files.write(Path.of(args[0]), out.toByteArray());
        System.out.println(out.size() + " bytes");
    }
}
