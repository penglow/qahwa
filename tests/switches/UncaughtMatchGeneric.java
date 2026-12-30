// An exhaustive switch over a generic sealed family fails at run time with MatchException.
class UncaughtMatchGeneric {
    interface Marker {}
    sealed interface Box<T> permits Text, Numbered {}
    record Text<T>(T value) implements Box<T> {}
    record Numbered<T extends Marker>(T value) implements Box<T> {}
    record Tag() implements Marker {}

    static <T> String value(Box<T> box) {
        return switch (box) {
            case Text<T> text -> "text";
        };
    }

    static int size(Box<?> box) {
        if (box instanceof Text<?> text) return 1;
        return 2;
    }

    static Box<String> make() {
        return new Text<>("ok");
    }

    public static void main(String[] args) {
        Box<String> good = make();
        System.out.println(value(good));
        System.out.println(size(good));
        System.out.println(size(new Numbered<Tag>(new Tag())));
        System.out.println("before failing generic switch");
        System.out.println(value(new Numbered<Tag>(new Tag())));
        System.out.println("not reached");
    }
}
