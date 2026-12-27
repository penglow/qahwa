import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import java.util.stream.*;
import javax.tools.*;

/** Prints the first error of each file given, as `path line:column: key`, or `path ok`. Nothing is run. */
class Errors {
    static final Pattern ERROR = Pattern.compile("^(?:.+?:(\\d+:\\d+)|-): (compiler\\.err\\.[\\w.-]+)", Pattern.MULTILINE);

    public static void main(String[] paths) throws Exception {
        var compiler = ToolProvider.getSystemJavaCompiler();
        var pool = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
        var out = Stream.of(paths).map(path -> pool.submit(() -> {
            try (var files = compiler.getStandardFileManager(null, null, null)) {
                var text = new StringWriter();
                var options = List.of("-XDrawDiagnostics", "-proc:none", "-Xlint:none", "-XDshould-stop.ifNoError=LOWER");
                String error = "ok";
                try {
                    compiler.getTask(text, files, null, options, null, files.getJavaFileObjects(path)).call();
                    var m = ERROR.matcher(text.toString());
                    var all = new java.util.ArrayList<String>(); while (m.find()) all.add((m.group(1) == null ? "-" : m.group(1)) + ": " + m.group(2).substring(13)); if (!all.isEmpty()) error = String.join(" | ", all);
                } catch (RuntimeException | StackOverflowError e) {
                    error = "crash";
                }
                return path + " " + error;
            }
        })).toList();
        for (var line : out) System.out.println(line.get());
        pool.shutdown();
    }
}
