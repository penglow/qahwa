import java.lang.annotation.*;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.CLASS)
@Documented
@Inherited
@interface Tag {}

@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.CONSTRUCTOR, ElementType.LOCAL_VARIABLE, ElementType.TYPE_USE, ElementType.RECORD_COMPONENT, ElementType.TYPE_PARAMETER})
@interface Many {}

@Tag
class Base {}

@Tag
class Targets<@Many T> extends Base {
    @Many
    int f;

    @Many
    Targets() {
    }

    @Many
    int m(@Many int x) {
        @Many
        int y = x;
        return y;
    }

    @Override
    public String toString() {
        return "Targets";
    }

    @SafeVarargs
    static <U> int count(U... xs) {
        return xs.length;
    }

    @FunctionalInterface
    interface F {
        int run(int x);
    }

    @Deprecated(since = "1", forRemoval = false)
    static int old() {
        return 1;
    }

    @SuppressWarnings({"a", "b"})
    static int quiet(int x) {
        return x;
    }

    static void main(String[] args) {
        Targets<String> t = new Targets<>();
        F f = x -> x + 1;
        System.out.println(t.m(3) + " " + count(1, 2) + " " + f.run(4) + " " + old() + " " + quiet(5));
    }
}
