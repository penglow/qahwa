// An accessor that returns a different value on every call shows which cases re-extract.
class AccessorChanges {
    static String log = "";
    static int calls = 0;

    sealed interface I permits A, C {}
    static final class A implements I {}
    static final class C implements I {}

    record Flip(Object placeholder) {
        @Override
        public Object placeholder() {
            log = log + "v" + calls + ";";
            return (calls++ % 2 == 0) ? new A() : new C();
        }
    }

    static String merged(int start) {
        log = "";
        calls = start;
        String r = switch (new Flip(null)) {
            case Flip(A a) -> "A";
            case Flip(C c) -> "C";
            default -> "other";
        };
        return r + " [" + log + "]";
    }

    static String withWildcard(int start) {
        log = "";
        calls = start;
        String r = switch (new Flip(null)) {
            case Flip(A a) -> "A";
            case Flip(_) -> "any";
            default -> "other";
        };
        return r + " [" + log + "]";
    }

    static String withObject(int start) {
        log = "";
        calls = start;
        String r = switch (new Flip(null)) {
            case Flip(A a) -> "A";
            case Flip(Object o) -> "object";
            default -> "other";
        };
        return r + " [" + log + "]";
    }

    public static void main(String[] args) {
        System.out.println("merged start 0: " + merged(0));
        System.out.println("merged start 1: " + merged(1));
        System.out.println("wildcard start 1: " + withWildcard(1));
        System.out.println("object start 1: " + withObject(1));
        System.out.println("merged start 2: " + merged(2));
        System.out.println("wildcard start 0: " + withWildcard(0));
    }
}
