import java.util.function.*;

/** JLS 15.13.1, 15.13.3: bound method references evaluate the receiver once. */
class BoundRefs {
    static class Recv {
        final String name;
        Recv(String name) { this.name = name; System.out.println("new " + name); }
        String say(String s) { return name + ":" + s; }
        String loud(String s) { return name.toUpperCase() + ":" + s; }
        String round(int n) { return name + "#" + n; }
    }
    static Recv make(String n) { System.out.println("make " + n); return new Recv(n); }
    static int index() { System.out.println("index"); return 1; }
    static class Base {
        String tag = "base";
        String hi(String s) { return "Base.hi " + tag + s; }
    }
    static class Sub extends Base {
        String tag = "sub";
        String hi(String s) { return "Sub.hi " + tag + s; }
        Function<String, String> fromSuper() { return super::hi; }
        Function<String, String> fromThis() { return this::hi; }
    }
    static class Outer {
        String tag = "outer";
        String out(String s) { return "Outer.out " + tag + s; }
        class Inner {
            String tag = "inner";
            Function<String, String> ref() { return Outer.this::out; }
            Function<String, String> inner() { return this::in; }
            String in(String s) { return "Inner.in " + tag + s; }
        }
    }

    public static void main(String[] args) {
        Recv r = new Recv("r");
        Function<String, String> say = r::say;
        System.out.println(say.apply("1") + " " + say.apply("2"));
        Function<String, String> once = make("once")::say;
        System.out.println("after creation");
        System.out.println(once.apply("a"));
        System.out.println(once.apply("b"));
        Recv none = null;
        try {
            Function<String, String> bad = none::say;
            System.out.println("not reached " + bad.apply("x"));
        } catch (NullPointerException e) {
            System.out.println("npe at creation");
        }
        Recv[] arr = {new Recv("a0"), new Recv("a1")};
        Function<String, String> picked = arr[index()]::say;
        arr[1] = new Recv("replaced");
        System.out.println("after replace");
        System.out.println(picked.apply("z"));
        Recv[] withNull = {null};
        try {
            Function<String, String> bad2 = withNull[0]::say;
            System.out.println("not reached " + bad2.apply("x"));
        } catch (NullPointerException e) {
            System.out.println("npe array element");
        }
        Function<String, String> created = new Recv("tmp")::loud;
        System.out.println(created.apply("q"));
        IntSupplier len = "hello"::length;
        System.out.println(len.getAsInt());
        Supplier<String> upper = "mixed Case"::toUpperCase;
        System.out.println(upper.get());
        Function<Integer, String> boxedArg = r::round;
        IntFunction<String> primArg = r::round;
        System.out.println(boxedArg.apply(4) + " " + primArg.apply(5));
        Sub sub = new Sub();
        System.out.println(sub.fromSuper().apply("1") + " | " + sub.fromThis().apply("2"));
        Outer o = new Outer();
        Outer.Inner in = o.new Inner();
        System.out.println(in.ref().apply("3") + " | " + in.inner().apply("4"));
        Function<String, String> chosen = (args.length == 0 ? r : new Recv("no"))::say;
        System.out.println(chosen.apply("5"));
    }
}
