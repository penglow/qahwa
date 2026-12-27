/** JLS 14.20.3, 8.4.6: own resources, close without throws, inherited close and java.io.Closeable. */
class OwnCloseable {
    interface Clean extends AutoCloseable {
        void close();
    }
    static class Base implements AutoCloseable {
        public void close() { System.out.println("Base.close"); }
    }
    static class Derived extends Base {
        Derived() { System.out.println("Derived()"); }
    }
    static class Gen<T> implements AutoCloseable {
        final String name;
        final T value;
        Gen(String name, T value) {
            this.name = name;
            this.value = value;
            System.out.println("Gen " + name);
        }
        public void close() { System.out.println("Gen.close " + name + " " + value); }
    }
    static class Quiet implements Clean {
        final String label;
        Quiet(String label) { this.label = label; }
        public void close() { System.out.println("Quiet.close " + label); }
    }
    static class IoRes implements java.io.Closeable {
        public void close() { System.out.println("IoRes.close"); }
    }
    static class IoFail implements java.io.Closeable {
        final boolean fail;
        IoFail(boolean fail) { this.fail = fail; }
        public void close() throws java.io.IOException {
            System.out.println("IoFail.close " + fail);
            if (fail) throw new java.io.IOException("io close fail");
        }
    }
    static class BothInterfaces implements AutoCloseable, java.io.Closeable {
        public void close() { System.out.println("Both.close"); }
    }
    static class ThrowsException implements AutoCloseable {
        public void close() throws Exception { System.out.println("ThrowsException.close"); }
    }

    static <R extends AutoCloseable> void genericResource(R r) throws Exception {
        try (r) {
            System.out.println("genericResource body");
        }
    }

    static <T> Gen<T> make(String n, T v) {
        return new Gen<>(n, v);
    }

    static <R extends AutoCloseable> void useOrFail(R r) throws Exception {
        try (r) {
            System.out.println("useOrFail body");
            throw new IllegalStateException("inside");
        }
    }

    public static void main(String[] args) {
        try (Clean c = new Quiet("c")) {
            System.out.println("clean body");
        }
        try (Derived d = new Derived()) {
            System.out.println("derived body");
        }
        Base b = new Derived();
        try (b) {
            System.out.println("base var body " + b.getClass().getSimpleName());
        }
        try (Gen<String> g = new Gen<>("s", "text"); Gen<Integer> h = make("i", 42)) {
            System.out.println("gen body " + g.value + " " + h.value);
        }
        try (IoRes io = new IoRes()) {
            System.out.println("io body");
        }
        try {
            try (IoFail ok = new IoFail(false); IoFail bad = new IoFail(true)) {
                System.out.println("iofail body");
            }
        } catch (java.io.IOException e) {
            System.out.println("caught IOException " + e.getMessage());
        }
        try (BothInterfaces both = new BothInterfaces()) {
            System.out.println("both body");
        }
        try {
            try (ThrowsException te = new ThrowsException()) {
                System.out.println("te body");
            }
        } catch (Exception e) {
            System.out.println("caught Exception " + (e.getMessage() == null));
        }
        try {
            genericResource(new Quiet("generic"));
            genericResource(new ThrowsException());
        } catch (Exception e) {
            System.out.println("generic caught " + e.getMessage());
        }
        try {
            try {
                useOrFail(new Gen<String>("fail", "v"));
            } catch (IllegalStateException e) {
                System.out.println("gen fail caught " + e.getMessage());
            }
        } catch (Exception e) {
            System.out.println("unexpected");
        }
        System.out.println("end");
    }
}
