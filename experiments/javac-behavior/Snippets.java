import java.io.*;
import java.lang.reflect.Method;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import javax.tools.*;

/**
 * Compiles every snippet of a file with javac in one JVM and prints the raw diagnostics.
 *
 *   java Snippets.java students.txt [name-filter] [-run] [-src] [-tally]
 *
 * A snippet starts with "=== name | extra javac options"; "--- Other.java" starts another file
 * inside it. With ECJ_JAR set, ecj's verdict is printed too. -run runs fixtures with a main.
 */
class Snippets {
    public static void main(String[] a) throws Exception {
        List<String> args = new ArrayList<>(List.of(a));
        boolean run = args.remove("-run"), src = args.remove("-src"), tally = args.remove("-tally");
        String filter = args.size() > 1 ? args.get(1) : "";
        String text = Files.readString(Path.of(args.get(0)));
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        Method ecj = null;
        if (System.getenv("ECJ_JAR") != null) {
            var cl = new URLClassLoader(new URL[] {Path.of(System.getenv("ECJ_JAR")).toUri().toURL()});
            ecj = cl.loadClass("org.eclipse.jdt.core.compiler.batch.BatchCompiler").getMethod("compile", String[].class,
                    PrintWriter.class, PrintWriter.class, cl.loadClass("org.eclipse.jdt.core.compiler.CompilationProgress"));
        }
        Map<String, Integer> first = new TreeMap<>(), all = new TreeMap<>();
        int n = 0, accepted = 0, rejected = 0, other = 0, ecjDifferences = 0;
        for (String block : text.split("(?m)^=== ")) {
            if (block.isBlank() || block.startsWith("#")) continue;
            int nl = block.indexOf('\n');
            String[] head = block.substring(0, nl).split("\\|");
            String name = head[0].trim();
            if (!name.contains(filter)) continue;
            n++;
            Path dir = Path.of("snippet-" + n).toAbsolutePath();
            Files.createDirectories(dir.resolve("out"));
            List<String> files = new ArrayList<>();
            String body = block.substring(nl + 1);
            String[] parts = ("--- T.java\n" + body).split("(?m)^--- ");
            for (String p : parts) {
                if (p.isBlank()) continue;
                int e = p.indexOf('\n');
                String content = p.substring(e + 1);
                if (content.isBlank() && parts.length > 2) continue;
                Path f = dir.resolve(p.substring(0, e).trim());
                Files.writeString(f, content);
                files.add(f.toString());
            }
            List<String> cmd = new ArrayList<>(List.of("-XDrawDiagnostics", "-proc:none", "-d", dir.resolve("out").toString()));
            if (head.length > 1) cmd.addAll(List.of(head[1].trim().split("\\s+")));
            cmd.addAll(files);
            var buf = new ByteArrayOutputStream();
            int rc;
            try { rc = javac.run(null, buf, buf, cmd.toArray(String[]::new)); } catch (Throwable t) { rc = 99; buf.writeBytes(t.toString().getBytes()); }
            String out = buf.toString();
            if (rc == 0) accepted++;
            else if (rc == 1) rejected++;
            else other++;
            Matcher m = Pattern.compile("(?m)^(?:[^\\n]*?\\.java:\\d+:\\d+: |- )(compiler\\.err\\.[\\w.-]+)").matcher(out);
            boolean f = true;
            while (m.find()) {
                if (f) first.merge(m.group(1), 1, Integer::sum);
                all.merge(m.group(1), 1, Integer::sum);
                f = false;
            }
            if (tally) continue;
            System.out.println("## " + name + (head.length > 1 ? "   [" + head[1].trim() + "]" : ""));
            if (src) System.out.println(body.strip());
            System.out.println("javac: " + (rc == 0 ? "accepts" : "exit " + rc));
            if (!out.isBlank()) System.out.print(out);
            if (ecj != null) {
                var w = new StringWriter();
                List<String> ec = new ArrayList<>(List.of("-25", "-nowarn", "-proc:none", "-d", dir.resolve("ecj").toString()));
                ec.addAll(files);
                Object ok;
                try { ok = ecj.invoke(null, ec.toArray(String[]::new), new PrintWriter(w), new PrintWriter(w), null); } catch (Throwable t) { ok = t.getCause(); }
                if (!(ok instanceof Boolean)) throw new IllegalStateException("ECJ invocation failed: " + ok);
                if ((rc == 0) != Boolean.TRUE.equals(ok)) ecjDifferences++;
                StringBuilder msgs = new StringBuilder();
                Matcher em = Pattern.compile("ERROR in .*\\(at line (\\d+)\\)\\n(?:.*\\n)*?\\s*\\^+\\s*\\n(.*)").matcher(w.toString());
                while (em.find()) msgs.append("  line ").append(em.group(1)).append(": ").append(em.group(2)).append('\n');
                System.out.println("ecj: " + (Boolean.TRUE.equals(ok) ? "accepts" : "rejects\n" + clip(msgs.toString())));
            }
            if (run && body.contains("public static void main(")) for (String d : ecj == null ? new String[] {"out"} : new String[] {"out", "ecj"}) {
                if (!Files.exists(dir.resolve(d).resolve("T.class"))) continue;
                Path output = dir.resolve("run.txt");
                Process p = new ProcessBuilder("java", "-Xmx64m", "-XX:-UsePerfData", "-Djava.io.tmpdir=.",
                        "-cp", dir.resolve(d).toString(), "T").directory(dir.toFile())
                        .redirectErrorStream(true).redirectOutput(output.toFile()).start();
                if (!p.waitFor(3, TimeUnit.SECONDS)) {
                    p.destroyForcibly().waitFor();
                    throw new IllegalStateException("runtime timeout: " + name);
                }
                System.out.println("run (" + d + "): exit " + p.exitValue());
                System.out.print(Files.readString(output));
            }
            System.out.println();
        }
        System.out.printf("# %d snippets: %d accepted, %d rejected, %d other javac exits%n",
                n, accepted, rejected, other);
        if (ecj != null) System.out.println("# " + ecjDifferences + " javac/ECJ acceptance disagreements");
        if (tally) {
            System.out.println("| key | first error in | total |\n|---|---|---|");
            all.entrySet().stream().sorted((p, q) -> first.getOrDefault(q.getKey(), 0) * 1000 + q.getValue() - first.getOrDefault(p.getKey(), 0) * 1000 - p.getValue())
               .forEach(e -> System.out.println("| `" + e.getKey().substring(13) + "` | " + first.getOrDefault(e.getKey(), 0) + " | " + e.getValue() + " |"));
        }
        if (other != 0) System.exit(1);
    }

    static String clip(String s) {
        StringBuilder b = new StringBuilder();
        int k = 0;
        for (String l : s.split("\n")) {
            if (l.isBlank() || l.matches("\\d+ (error|warning)s?|- compiler.note.*")) continue;
            if (k++ == 14) { b.append("  ...\n"); break; }
            b.append("  ").append(l.strip(), 0, Math.min(l.strip().length(), 330)).append('\n');
        }
        return b.toString().stripTrailing();
    }
}
