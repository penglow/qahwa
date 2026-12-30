// Caught MatchException values: no matching label, passing accessor, instanceof.
class MatchExceptionCaught {
    interface Tag {}
    sealed interface Box<T> permits Text, Marked {}
    record Text<T>(T value) implements Box<T> {}
    record Marked<T extends Tag>(T value) implements Box<T> {}
    record Label() implements Tag {}

    record Broken(Object value) {
        @Override
        public Object value() {
            throw new IllegalArgumentException("bad value");
        }
    }

    static <T> String onlyText(Box<T> box) {
        return switch (box) {
            case Text<T> text -> "text";
        };
    }

    static String where(Throwable e) {
        StackTraceElement top = e.getStackTrace()[0];
        return top.getFileName() + ":" + top.getLineNumber() + " " + top.getMethodName();
    }

    public static void main(String[] args) {
        System.out.println("good=" + onlyText(new Text<>("ok")));
        try {
            System.out.println(onlyText(new Marked<>(new Label())));
        } catch (MatchException e) {
            System.out.println("match class=" + e.getClass().getName());
            System.out.println("match message=" + e.getMessage() + " cause=" + e.getCause());
            System.out.println("match at " + where(e));
        }
        try {
            Object o = new Broken("x");
            switch (o) {
                case Broken(Object value) -> System.out.println(value);
                default -> System.out.println("default");
            }
        } catch (MatchException e) {
            System.out.println("accessor message=" + e.getMessage());
            System.out.println("accessor cause=" + e.getCause().getClass().getName() + ":" + e.getCause().getMessage());
            System.out.println("accessor at " + where(e) + " cause at " + where(e.getCause()));
        }
        try {
            Object o = new Broken("x");
            boolean matched = o instanceof Broken(Object value);
            System.out.println("instanceof=" + matched);
        } catch (MatchException e) {
            System.out.println("instanceof message=" + e.getMessage());
            System.out.println("instanceof at " + where(e));
        }
    }
}
