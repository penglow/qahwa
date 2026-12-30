import java.lang.annotation.*;

@Repeatable(Tags.class)
@Retention(RetentionPolicy.RUNTIME)
@interface Tag {
    String value();
}

@Retention(RetentionPolicy.RUNTIME)
@interface Tags {
    Tag[] value();
}

@Tag("a")
@Tag("b")
class RepeatableUse {
    @Tag("one")
    @Tag("two")
    int f;

    static void main(String[] args) {
        System.out.println(new RepeatableUse().f + 1);
    }
}
