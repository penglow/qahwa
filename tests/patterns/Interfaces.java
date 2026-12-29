// Pattern matching with interfaces, superinterfaces and default methods (JLS 9.4, 15.20.2).
class Interfaces {
    interface Named {
        String name();
        default String loud() {
            return name().toUpperCase();
        }
    }

    interface Aged {
        int age();
    }

    interface Both extends Named, Aged {
        default String tag() {
            return name() + "/" + age();
        }
    }

    static class Person implements Both {
        public String name() {
            return "Ada";
        }
        public int age() {
            return 36;
        }
    }

    static class Robot implements Named {
        public String name() {
            return "R2";
        }
    }

    static class Clock implements Aged {
        public int age() {
            return 12;
        }
    }

    static String describe(Object o) {
        if (o instanceof Both b) {
            return "both:" + b.tag();
        } else if (o instanceof Named n && n.name().startsWith("R")) {
            return "robot:" + n.loud();
        } else if (o instanceof Named n) {
            return "named:" + n.loud();
        } else if (o instanceof Aged a) {
            return "aged:" + a.age();
        } else if (o instanceof CharSequence c) {
            return "chars:" + c.length();
        }
        return "none";
    }

    static String twoChecks(Object o) {
        if (o instanceof Named n && o instanceof Aged a) {
            return n.name() + ":" + a.age();
        }
        if (o instanceof Named n && n.name().length() > 1) {
            return "long-name:" + n.name();
        }
        return "no";
    }

    static String runnable(Object o) {
        if (o instanceof Runnable r) {
            r.run();
            return "ran";
        }
        return "not runnable";
    }

    public static void main(String[] args) {
        System.out.println(describe(new Person()));
        System.out.println(describe(new Robot()));
        System.out.println(describe(new Clock()));
        System.out.println(describe("hello"));
        System.out.println(describe(null));
        System.out.println(describe(Integer.valueOf(1)));
        System.out.println(twoChecks(new Person()));
        System.out.println(twoChecks(new Robot()));
        System.out.println(twoChecks(new Clock()));
        System.out.println(runnable(new Robot()));
        System.out.println(runnable("x"));
        Runnable lambda = () -> System.out.print("");
        System.out.println(runnable(lambda));
    }
}
