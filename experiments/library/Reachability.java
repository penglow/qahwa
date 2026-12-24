class Reachability {
    static final StringBuilder trace = new StringBuilder();

    static int mark(String event) {
        trace.append(event).append(' ');
        return 0;
    }

    abstract static class Base {
        static int ignored = mark("base");
        abstract int value();
    }

    interface Defaulted {
        int IGNORED = mark("default");
        default int unused() { return 0; }
    }

    static class Live extends Base implements Defaulted {
        static int ignored = Helper.markLive();
        @Override int value() { return Library.answer(); }
    }

    static class Dead extends Base {
        static int ignored = mark("dead");
        @Override int value() { return -1; }
    }

    static class Dormant extends Base {
        static int ignored = mark("dormant");
        static void touch() {}
        @Override int value() { return -2; }
    }

    static class Library {
        static int answer() { return 42; }
    }

    static class Helper {
        static int markLive() { return mark("live"); }
    }

    static int invoke(Base receiver) { return receiver.value(); }
    static Base make() { return new Live(); }

    public static void main(String[] args) {
        int result = invoke(make());
        if (Dead.class == null) throw new AssertionError();
        Dormant.touch();
        if (result != 42 || !trace.toString().equals("base default live dormant ")) {
            throw new AssertionError(result + ": " + trace);
        }
        System.out.println(result + ": " + trace.toString().stripTrailing());
    }
}
