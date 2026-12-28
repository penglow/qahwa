package qahwa.oracle;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.Writer;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassHierarchyResolver;
import java.lang.classfile.ClassModel;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Opcode;
import java.lang.classfile.constantpool.MemberRefEntry;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.TimeUnit;
import javax.tools.Diagnostic;
import javax.tools.FileObject;
import javax.tools.ForwardingJavaFileManager;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileManager;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;

/**
 * Compiles and runs many small Java programs in one JVM and answers what the real JDK does with each.
 *
 * Request on standard input:  "run ID MAIN FILES STDIN\n", then for each file "NAME BYTES\n" and its bytes,
 * then STDIN bytes of input. MAIN is a class name, or "-" for the first file's name.
 * Answer on standard output, in any order:  "ID KIND STATUS OUT ERR DIAGNOSTICS\n" and those three byte blocks.
 * KIND is ran, rejected (by javac), timeout, output (too much of it) or broken (the harness itself failed).
 * After a timeout the runaway thread cannot be stopped, so the caller should start a new server.
 */
public final class Oracle {
    static final int OUTPUT_LIMIT = 4 << 20;
    static int jobs = 1;
    static long timeout = 10_000;
    static long stack = 0; // 0: the JVM's default, as for a real main thread
    static boolean alwaysIsolate = false;
    static List<String> options = new ArrayList<>(List.of("-g", "-proc:none", "-Xlint:none", "-nowarn", "-implicit:none", "-XDrawDiagnostics"));
    static final PrintStream REAL_ERR = System.err;

    record Program(String id, String main, LinkedHashMap<String, String> files, byte[] input) {}

    record Outcome(String kind, int status, byte[] out, byte[] err, byte[] diagnostics) {}

    public static void main(String[] arguments) throws Exception {
        for (int i = 0; i < arguments.length; i++) {
            switch (arguments[i]) {
                case "--jobs" -> jobs = Integer.parseInt(arguments[++i]);
                case "--timeout" -> timeout = Long.parseLong(arguments[++i]);
                case "--stack" -> stack = Long.parseLong(arguments[++i]);
                case "--isolate" -> alwaysIsolate = true;
                case "--javac" -> options.add(arguments[++i]);
                default -> throw new IllegalArgumentException(arguments[i]);
            }
        }
        DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(new FileInputStream(FileDescriptor.in), 1 << 16));
        OutputStream out = new FileOutputStream(FileDescriptor.out);
        System.setOut(new RoutedPrintStream(false));
        System.setErr(new RoutedPrintStream(true));
        System.setIn(new RoutedInput());

        BlockingQueue<Program> queue = new LinkedBlockingQueue<>(4 * jobs);
        Program end = new Program("", "", null, null);
        List<Thread> workers = new ArrayList<>();
        for (int i = 0; i < jobs; i++) {
            Thread worker = new Thread(() -> {
                Compiler compiler = new Compiler();
                try {
                    for (Program program; (program = queue.take()) != end; ) {
                        Outcome outcome;
                        try {
                            outcome = answer(compiler, program);
                        } catch (Throwable failure) {
                            outcome = new Outcome("broken", -1, new byte[0], text(failure), new byte[0]);
                        }
                        ByteArrayOutputStream reply = new ByteArrayOutputStream();
                        reply.writeBytes((program.id + " " + outcome.kind + " " + outcome.status + " " + outcome.out.length + " "
                                + outcome.err.length + " " + outcome.diagnostics.length + "\n").getBytes(StandardCharsets.UTF_8));
                        reply.writeBytes(outcome.out);
                        reply.writeBytes(outcome.err);
                        reply.writeBytes(outcome.diagnostics);
                        synchronized (out) {
                            reply.writeTo(out);
                        }
                    }
                    queue.put(end);
                } catch (InterruptedException | IOException gone) {
                    Runtime.getRuntime().halt(3);
                }
            }, "worker " + i);
            worker.start();
            workers.add(worker);
        }
        for (String line; (line = line(in)) != null; ) {
            queue.put(request(line, in));
        }
        queue.put(end);
        for (Thread worker : workers) {
            worker.join();
        }
        Runtime.getRuntime().halt(0); // runaway threads must not keep the process alive
    }

    static Program request(String line, DataInputStream in) throws IOException {
        String[] head = line.split(" ");
        LinkedHashMap<String, String> files = new LinkedHashMap<>();
        for (int i = Integer.parseInt(head[3]); i > 0; i--) {
            String[] file = line(in).split(" ");
            files.put(file[0], new String(in.readNBytes(Integer.parseInt(file[1])), StandardCharsets.UTF_8));
        }
        String first = files.firstEntry().getKey();
        String main = head[2].equals("-") ? first.substring(0, first.lastIndexOf('.')) : head[2];
        return new Program(head[1], main, files, in.readNBytes(Integer.parseInt(head[4])));
    }

    static String line(InputStream in) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (int b; (b = in.read()) != '\n'; ) {
            if (b < 0) {
                if (bytes.size() == 0) return null;
                throw new EOFException();
            }
            bytes.write(b);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    static byte[] text(Throwable failure) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        failure.printStackTrace(new PrintStream(bytes, true, StandardCharsets.UTF_8));
        return bytes.toByteArray();
    }

    static Outcome answer(Compiler compiler, Program program) throws Exception {
        Compiler.Result compiled = compiler.compile(program.files);
        byte[] diagnostics = String.join("", compiled.diagnostics).getBytes(StandardCharsets.UTF_8);
        if (!compiled.success) {
            return new Outcome("rejected", 1, new byte[0], new byte[0], diagnostics);
        }
        Map<String, byte[]> classes = new HashMap<>();
        boolean isolate = alwaysIsolate;
        for (Map.Entry<String, byte[]> entry : compiled.classes.entrySet()) {
            byte[] bytes = entry.getValue();
            try {
                Rewriter.Verdict verdict = isolate ? Rewriter.Verdict.ISOLATE : Rewriter.inspect(bytes);
                isolate |= verdict == Rewriter.Verdict.ISOLATE;
                classes.put(entry.getKey(), verdict == Rewriter.Verdict.REWRITE ? Rewriter.rewrite(bytes, compiled.classes) : bytes);
            } catch (IllegalArgumentException unreadable) {
                isolate = true; // Rarely javac writes code with instructions that do not exist. A real JVM has to say what it thinks of it.
            }
        }
        if (isolate) {
            return Isolated.run(compiled.classes, program, diagnostics);
        }
        ProgramThread thread = new ProgramThread(program, classes);
        thread.start();
        Outcome outcome = thread.outcome.poll(timeout, TimeUnit.MILLISECONDS);
        if (outcome == null) {
            thread.frozen = true;
            outcome = new Outcome("timeout", -1, thread.out.take(), thread.err.take(), null);
        }
        return new Outcome(outcome.kind, outcome.status, outcome.out, outcome.err, diagnostics);
    }

    // ---- compiling

    static final class Compiler {
        record Result(boolean success, Map<String, byte[]> classes, List<String> diagnostics) {}

        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        final StandardJavaFileManager standard = compiler.getStandardFileManager(null, Locale.ENGLISH, StandardCharsets.UTF_8);

        Result compile(Map<String, String> files) {
            Map<String, byte[]> classes = new HashMap<>();
            List<String> diagnostics = new ArrayList<>();
            List<JavaFileObject> units = new ArrayList<>();
            files.forEach((name, content) -> units.add(new SimpleJavaFileObject(URI.create("string:///" + name), JavaFileObject.Kind.SOURCE) {
                @Override public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                    return content;
                }
            }));
            JavaFileManager memory = new ForwardingJavaFileManager<>(standard) {
                @Override public JavaFileObject getJavaFileForOutput(Location location, String name, JavaFileObject.Kind kind, FileObject sibling) {
                    return new SimpleJavaFileObject(URI.create("bytes:///" + name.replace('.', '/') + ".class"), kind) {
                        @Override public OutputStream openOutputStream() {
                            return new ByteArrayOutputStream() {
                                @Override public void close() {
                                    classes.put(name, toByteArray());
                                }
                            };
                        }
                    };
                }

                @Override public Iterable<JavaFileObject> list(Location location, String packageName, Set<JavaFileObject.Kind> kinds, boolean recurse)
                        throws IOException {
                    // A program must not see this harness or anything else on the class path.
                    if (location == StandardLocation.CLASS_PATH || location == StandardLocation.SOURCE_PATH) return List.of();
                    return super.list(location, packageName, kinds, recurse);
                }
            };
            boolean success = compiler.getTask(Writer.nullWriter(), memory,
                    diagnostic -> diagnostics.add(describe(diagnostic)), options, null, units).call();
            return new Result(success, classes, diagnostics);
        }

        /** "File.java:line:column: key" and, after a tab, the sentence that javac prints. */
        static String describe(Diagnostic<? extends JavaFileObject> diagnostic) {
            JavaFileObject file = diagnostic.getSource();
            String where = file == null ? "-" : file.getName().substring(1) + ":" + diagnostic.getLineNumber() + ":" + diagnostic.getColumnNumber();
            return where + ": " + diagnostic.getCode() + "\t" + diagnostic.getMessage(Locale.ENGLISH).replace('\n', ' ') + "\n";
        }
    }

    // ---- making System.exit and stack traces behave

    static final class Rewriter {
        enum Verdict {PLAIN, REWRITE, ISOLATE}

        static final ClassDesc HOOKS = ClassDesc.of("qahwa.oracle.Hooks");
        static final ClassDesc THROWABLE = ClassDesc.of("java.lang.Throwable");

        /** These change or read state that the whole JVM shares, so the program gets a JVM of its own. */
        static final Set<String> SHARED = Set.of(
                "java/lang/System.setOut", "java/lang/System.setErr", "java/lang/System.setIn", "java/lang/System.setProperty",
                "java/lang/System.setProperties", "java/lang/System.clearProperty", "java/lang/System.getProperties",
                "java/lang/String.intern", "java/util/Locale.setDefault", "java/util/TimeZone.setDefault",
                "java/lang/ClassLoader.getSystemClassLoader", "java/util/Collection.parallelStream");
        static final Set<String> SHARED_CLASSES = Set.of(
                "java/lang/Runtime", "java/lang/Thread", "java/lang/ThreadGroup", "java/lang/ProcessBuilder", "java/lang/ProcessHandle",
                "java/util/Timer", "java/util/logging/Logger", "java/lang/StackWalker");

        static Verdict inspect(byte[] bytes) {
            Verdict verdict = Verdict.PLAIN;
            ClassModel model = ClassFile.of().parse(bytes);
            for (var entry : model.constantPool()) {
                if (!(entry instanceof MemberRefEntry member)) continue;
                String owner = member.owner().asInternalName();
                String name = member.name().stringValue();
                if (SHARED_CLASSES.contains(owner) || owner.startsWith("java/util/concurrent/") || SHARED.contains(owner + "." + name)
                        || name.equals("parallel") && owner.startsWith("java/util/stream/")) {
                    return Verdict.ISOLATE;
                }
                if (name.equals("exit") && owner.equals("java/lang/System") || name.equals("printStackTrace") || name.equals("getStackTrace")) {
                    verdict = Verdict.REWRITE;
                }
            }
            return verdict;
        }

        static byte[] rewrite(byte[] bytes, Map<String, byte[]> all) {
            CodeTransform calls = (builder, element) -> {
                if (element instanceof InvokeInstruction call) {
                    String name = call.name().stringValue();
                    String type = call.type().stringValue();
                    if (call.opcode() == Opcode.INVOKESTATIC && name.equals("exit") && call.owner().asInternalName().equals("java/lang/System")) {
                        builder.invokestatic(HOOKS, "exit", MethodTypeDesc.ofDescriptor("(I)V"));
                        return;
                    }
                    if (call.opcode() == Opcode.INVOKEVIRTUAL && (name.equals("printStackTrace")
                            && (type.equals("()V") || type.equals("(Ljava/io/PrintStream;)V") || type.equals("(Ljava/io/PrintWriter;)V"))
                            || name.equals("getStackTrace") && type.equals("()[Ljava/lang/StackTraceElement;"))) {
                        builder.invokestatic(HOOKS, name, MethodTypeDesc.ofDescriptor("(Ljava/lang/Throwable;" + type.substring(1)));
                        return;
                    }
                }
                builder.with(element);
            };
            // It has to know the classes of the program for the variable of a `catch`.
            var known = ClassHierarchyResolver.ofResourceParsing((ClassDesc c) -> {
                String d = c.descriptorString();
                byte[] own = all.get(d.substring(1, d.length() - 1).replace('/', '.'));
                return own == null ? null : new ByteArrayInputStream(own);
            }).orElse(ClassHierarchyResolver.defaultResolver());
            ClassFile files = ClassFile.of(ClassFile.StackMapsOption.STACK_MAPS_WHEN_REQUIRED, ClassFile.ClassHierarchyResolverOption.of(known));
            return files.transformClass(files.parse(bytes), ClassTransform.transformingMethodBodies(calls));
        }
    }

    // ---- running

    static final class Loader extends ClassLoader {
        final Map<String, byte[]> classes;

        Loader(Map<String, byte[]> classes) {
            super(Oracle.class.getClassLoader()); // unnamed, so that stack traces print no loader name
            this.classes = classes;
        }

        @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            byte[] bytes = classes.get(name);
            if (bytes == null) {
                if (name.startsWith("java.") || name.equals("qahwa.oracle.Hooks")) return super.loadClass(name, resolve);
                return ClassLoader.getPlatformClassLoader().loadClass(name);
            }
            synchronized (getClassLoadingLock(name)) {
                Class<?> loaded = findLoadedClass(name);
                return loaded != null ? loaded : defineClass(name, bytes, 0, bytes.length);
            }
        }
    }

    static final class Exit extends Error {
        Exit() {
            super(null, null, false, false);
        }
    }

    static final class ProgramThread extends Thread {
        final Program program;
        final Map<String, byte[]> classes;
        final Capture out = new Capture(), err = new Capture();
        final PrintStream outStream = new PrintStream(out, true, StandardCharsets.UTF_8);
        final PrintStream errStream = new PrintStream(err, true, StandardCharsets.UTF_8);
        final InputStream input;
        final BlockingQueue<Outcome> outcome = new java.util.concurrent.ArrayBlockingQueue<>(1);
        volatile boolean frozen;

        ProgramThread(Program program, Map<String, byte[]> classes) {
            super(null, null, "main", stack, false);
            setDaemon(true);
            this.program = program;
            this.classes = classes;
            this.input = new ByteArrayInputStream(program.input);
        }

        final class Capture extends OutputStream {
            private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

            @Override public void write(int b) {
                write(new byte[] {(byte) b}, 0, 1);
            }

            @Override public synchronized void write(byte[] source, int offset, int length) {
                if (frozen) return;
                if (bytes.size() + length > OUTPUT_LIMIT) {
                    finish("output", -1);
                    throw new Exit();
                }
                bytes.write(source, offset, length);
            }

            synchronized byte[] take() {
                return bytes.toByteArray();
            }
        }

        /** The answer is fixed here. What the program does afterwards, in finally blocks for example, no longer counts. */
        void finish(String kind, int status) {
            if (frozen) return;
            frozen = true;
            outcome.offer(new Outcome(kind, status, out.take(), err.take(), null));
        }

        @Override public void run() {
            Method main;
            Object receiver = null;
            try {
                Class<?> type;
                try {
                    type = Class.forName(program.main, true, new Loader(classes)); // initialized first, as the launcher does
                } catch (ClassNotFoundException missing) {
                    errStream.print("Error: Could not find or load main class " + program.main + "\nCaused by: java.lang.ClassNotFoundException: " + program.main + "\n");
                    finish("ran", 1);
                    return;
                }
                main = entry(type);
                if (main == null) {
                    errStream.print("Error: Main method not found in class " + program.main + "\n");
                    finish("ran", 1);
                    return;
                }
                main.setAccessible(true);
                if (!Modifier.isStatic(main.getModifiers())) {
                    var constructor = type.getDeclaredConstructor();
                    constructor.setAccessible(true);
                    receiver = constructor.newInstance();
                }
                if (main.getParameterCount() == 0) main.invoke(receiver);
                else main.invoke(receiver, (Object) new String[0]);
                finish("ran", 0);
            } catch (InvocationTargetException wrapped) {
                uncaught(wrapped.getCause());
            } catch (Throwable thrown) {
                uncaught(thrown);
            }
        }

        void uncaught(Throwable thrown) {
            if (frozen) return;
            try {
                errStream.print("Exception in thread \"main\" ");
                Hooks.trim(thrown);
                thrown.printStackTrace(errStream);
            } catch (Throwable second) {
                // The JVM ignores an exception thrown while it reports one.
            }
            finish("ran", 1);
        }

        /** JLS 12.1.4 in the order that the java launcher uses: main(String[]) before main(). */
        static Method entry(Class<?> type) {
            for (Class<?>[] parameters : new Class<?>[][] {{String[].class}, {}}) {
                for (Class<?> in = type; in != null; in = in.getSuperclass()) {
                    try {
                        Method main = in.getDeclaredMethod("main", parameters);
                        if (main.getReturnType() == void.class && !Modifier.isPrivate(main.getModifiers())) return main;
                    } catch (NoSuchMethodException next) {
                        // look in the superclass
                    }
                }
            }
            return null;
        }
    }

    /** A JVM of its own, for programs that touch state shared by the whole JVM. */
    static final class Isolated {
        static Outcome run(Map<String, byte[]> classes, Program program, byte[] diagnostics) throws Exception {
            Path directory = Files.createTempDirectory("qahwa-oracle");
            try {
                for (var entry : classes.entrySet()) {
                    Path file = directory.resolve(entry.getKey().replace('.', '/') + ".class");
                    Files.createDirectories(file.getParent());
                    Files.write(file, entry.getValue());
                }
                Path input = Files.write(directory.resolve("stdin"), program.input);
                Path out = directory.resolve("stdout"), err = directory.resolve("stderr");
                Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                        "-XX:TieredStopAtLevel=1", "-XX:+UseSerialGC", "-Duser.language=en", "-Duser.country=US", "-Duser.timezone=UTC",
                        "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-cp", directory.toString(), program.main)
                        .redirectInput(input.toFile()).redirectOutput(out.toFile()).redirectError(err.toFile()).start();
                boolean ended = process.waitFor(timeout, TimeUnit.MILLISECONDS);
                if (!ended) process.destroyForcibly().waitFor();
                return new Outcome(ended ? "ran" : "timeout", ended ? process.exitValue() : -1, head(out), head(err), diagnostics);
            } finally {
                try (var files = Files.walk(directory)) {
                    for (Path file : files.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(file);
                }
            }
        }

        static byte[] head(Path file) throws IOException {
            try (InputStream in = Files.newInputStream(file)) {
                return in.readNBytes(OUTPUT_LIMIT);
            }
        }
    }

    // ---- standard streams that belong to the running program

    static final class RoutedInput extends InputStream {
        InputStream target() {
            return Thread.currentThread() instanceof ProgramThread program ? program.input : InputStream.nullInputStream();
        }

        @Override public int read() throws IOException {
            return target().read();
        }

        @Override public int read(byte[] bytes, int offset, int length) throws IOException {
            return target().read(bytes, offset, length);
        }

        @Override public int available() throws IOException {
            return target().available();
        }
    }

    /** Hands every call to the running program's own stream, because a PrintStream remembers half of a surrogate pair. */
    static final class RoutedPrintStream extends PrintStream {
        final boolean error;

        RoutedPrintStream(boolean error) {
            super(OutputStream.nullOutputStream());
            this.error = error;
        }

        PrintStream target() {
            if (Thread.currentThread() instanceof ProgramThread program) return error ? program.errStream : program.outStream;
            return REAL_ERR;
        }

        @Override public void flush() { target().flush(); }
        @Override public void close() { target().close(); }
        @Override public boolean checkError() { return target().checkError(); }
        @Override public void write(int b) { target().write(b); }
        @Override public void write(byte[] bytes, int offset, int length) { target().write(bytes, offset, length); }
        @Override public void write(byte[] bytes) throws IOException { target().write(bytes); }
        @Override public void writeBytes(byte[] bytes) { target().writeBytes(bytes); }
        @Override public void print(boolean value) { target().print(value); }
        @Override public void print(char value) { target().print(value); }
        @Override public void print(int value) { target().print(value); }
        @Override public void print(long value) { target().print(value); }
        @Override public void print(float value) { target().print(value); }
        @Override public void print(double value) { target().print(value); }
        @Override public void print(char[] value) { target().print(value); }
        @Override public void print(String value) { target().print(value); }
        @Override public void print(Object value) { target().print(value); }
        @Override public void println() { target().println(); }
        @Override public void println(boolean value) { target().println(value); }
        @Override public void println(char value) { target().println(value); }
        @Override public void println(int value) { target().println(value); }
        @Override public void println(long value) { target().println(value); }
        @Override public void println(float value) { target().println(value); }
        @Override public void println(double value) { target().println(value); }
        @Override public void println(char[] value) { target().println(value); }
        @Override public void println(String value) { target().println(value); }
        @Override public void println(Object value) { target().println(value); }
        @Override public PrintStream printf(String format, Object... values) { target().printf(format, values); return this; }
        @Override public PrintStream printf(Locale locale, String format, Object... values) { target().printf(locale, format, values); return this; }
        @Override public PrintStream format(String format, Object... values) { target().format(format, values); return this; }
        @Override public PrintStream format(Locale locale, String format, Object... values) { target().format(locale, format, values); return this; }
        @Override public PrintStream append(CharSequence value) { target().append(value); return this; }
        @Override public PrintStream append(CharSequence value, int start, int end) { target().append(value, start, end); return this; }
        @Override public PrintStream append(char value) { target().append(value); return this; }
    }
}
