import java.util.function.*;

/** JLS 15.27.4: a lambda body runs at invocation, never when the lambda is created. */
class Evaluation {
    interface Task { void run(); }
    static Task make(String name) {
        System.out.println("create " + name);
        return () -> System.out.println("run " + name);
    }
    static Task mark(String name, Task body) {
        System.out.println("mark " + name);
        return body;
    }
    static void runAll(Task a, Task b) {
        System.out.println("in runAll");
        a.run();
        b.run();
    }
    static int counter = 0;
    static int next() {
        counter++;
        System.out.println("next " + counter);
        return counter * 10;
    }
    public static void main(String[] args) {
        System.out.println("before lambda");
        Task lazy = () -> System.out.println("body later");
        System.out.println("after create");
        lazy.run();
        lazy.run();
        runAll(make("first"), make("second"));
        runAll(mark("one", () -> System.out.println("A " + next())),
                mark("two", () -> System.out.println("B " + next())));
        boolean flag = args.length == 0;
        Task chosen = flag ? () -> System.out.println("chose yes") : () -> System.out.println("chose no");
        System.out.println("after conditional");
        chosen.run();
        int base = 3;
        IntUnaryOperator add = x -> x + base;
        System.out.println("operator " + add.applyAsInt(4));
        int[] cell = {1};
        Supplier<String> view = () -> "cell " + cell[0];
        System.out.println("before change " + view.get());
        cell[0] = 9;
        System.out.println("after change " + view.get());
        Supplier<Task> factory = () -> make("inside factory");
        Task fromFactory = factory.get();
        fromFactory.run();
        System.out.println("done");
    }
}
