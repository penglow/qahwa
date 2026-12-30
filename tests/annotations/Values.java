import java.lang.annotation.*;

@interface Level {
    int x();
}

enum Color {
    RED, GREEN
}

@Retention(RetentionPolicy.RUNTIME)
@interface Config {
    int count() default 3;
    String name() default "none";
    Color color() default Color.RED;
    Class<?> type() default int.class;
    String[] items() default {"a"};
    Level level() default @Level(x = 7);
}

@Config(count = 1 + 2, name = "a" + "b", color = Color.GREEN, type = String.class, items = {"x", "y"}, level = @Level(x = 9))
class Values {
    @Config(color = Color.GREEN)
    int f;

    static void main(String[] args) {
        System.out.println(new Values().f + 1);
    }
}
