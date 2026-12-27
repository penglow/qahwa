import java.io.IOException;

/** JLS 15.27.2, 18.2.5: checked exceptions in functional interfaces and generic throws. */
class Checked {
    interface IO { String read() throws IOException; }
    interface CanFail { void run() throws Exception; }
    interface Task<E extends Exception> { void go() throws E; }
    static <E extends Exception> void call(Task<E> task) throws E { task.go(); }
    interface Thrower<E extends Throwable> { void go() throws E; }
    static <E extends Throwable> void callT(Thrower<E> task) throws E { task.go(); }
    interface Compute<T, E extends Exception> { T get() throws E; }
    static <T, E extends Exception> T compute(Compute<T, E> c) throws E { return c.get(); }
    static String useIO(IO io) throws IOException { return io.read(); }
    static <E extends Exception> void twice(Task<E> task) throws E { task.go(); task.go(); }
    static String readRef() throws IOException { throw new IOException("ref"); }
    static void runChecked() throws IOException { throw new IOException("task ref"); }

    public static void main(String[] args) throws Exception {
        IO io = () -> { throw new IOException("boom"); };
        try {
            System.out.println(useIO(io));
        } catch (IOException e) {
            System.out.println("io caught " + e.getMessage());
        }
        IO ok = () -> "data";
        try {
            System.out.println(useIO(ok));
        } catch (IOException e) {
            System.out.println("no");
        }
        CanFail fail = () -> { throw new IllegalStateException("state"); };
        try {
            fail.run();
        } catch (Exception e) {
            System.out.println("caught " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
        try {
            call(() -> { throw new IOException("inferred io"); });
        } catch (IOException e) {
            System.out.println("caught inferred io " + e.getMessage());
        }
        try {
            call(() -> { throw new IllegalStateException("inferred unchecked"); });
        } catch (IllegalStateException e) {
            System.out.println("caught inferred unchecked " + e.getMessage());
        }
        try {
            call(() -> { throw new IllegalStateException("caught runtime"); });
        } catch (RuntimeException e) {
            System.out.println("runtime inferred " + e.getMessage());
        }
        try {
            callT(() -> { throw new IllegalStateException("throwable bound"); });
        } catch (RuntimeException e) {
            System.out.println("throwable inferred " + e.getMessage());
        }
        try {
            callT(() -> { throw new AssertionError("error bound"); });
        } catch (Error e) {
            System.out.println("error inferred " + e.getMessage());
        }
        try {
            call(() -> {});
            System.out.println("empty ok");
        } catch (Exception e) {
            System.out.println("empty threw");
        }
        try {
            twice(() -> { throw new IOException("twice"); });
        } catch (IOException e) {
            System.out.println("twice caught " + e.getMessage());
        }
        IO refIO = Checked::readRef;
        try {
            useIO(refIO);
        } catch (IOException e) {
            System.out.println("ref caught " + e.getMessage());
        }
        try {
            call(Checked::runChecked);
        } catch (IOException e) {
            System.out.println("task ref caught " + e.getMessage());
        }
        Compute<String, IOException> c = () -> { throw new IOException("compute"); };
        try {
            compute(c);
        } catch (IOException e) {
            System.out.println("compute caught " + e.getMessage());
        }
        try {
            Checked.<IOException>call(() -> { throw new IOException("explicit"); });
        } catch (IOException e) {
            System.out.println("explicit caught " + e.getMessage());
        }
        CanFail broad = () -> { throw new IOException("broad"); };
        try {
            broad.run();
        } catch (IOException e) {
            System.out.println("broad io " + e.getMessage());
        }
        CanFail runtime = () -> { throw new IllegalArgumentException("arg"); };
        try {
            runtime.run();
        } catch (Exception e) {
            System.out.println("runtime " + e.getMessage());
        }
    }
}
