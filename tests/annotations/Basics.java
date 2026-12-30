import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@interface Info {
    String name();
    int level() default 1;
    String[] tags() default {};
}

@Info(name = "demo", tags = {"a", "b"})
class Basics {
    @Info(name = "field")
    int value = 7;

    @Info(name = "method", level = 2)
    int add(@Info(name = "p") int x) {
        return value + x;
    }

    @Deprecated
    @SuppressWarnings("unused")
    int old() {
        return value;
    }

    static void main(String[] args) {
        Basics b = new Basics();
        System.out.println(b.add(5) + " " + b.old());
    }
}
