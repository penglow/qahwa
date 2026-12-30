import java.util.function.*;

public class FieldLocalNames {
    static void show(String what, Object o) {
        Class<?> c = o.getClass();
        System.out.println(what + ": " + c.getName() + " [" + c.getSimpleName() + "] " + c.getTypeName() + " " + c.isAnonymousClass() + " " + c);
    }

    static int one() {
        return 1;
    }

    record Pair(Object a, Object b) { }

    static int inSwitch = switch (one()) {
        case 1 -> {
            record R(int a) { }
            enum E { X, Y { } }
            interface I { }
            class C {
                class In { }
                static class Nest { }
                Object make() {
                    class Deep { }
                    return new Deep();
                }
                Object field = switch (one()) {
                    default -> {
                        class F { }
                        yield new F();
                    }
                };
            }
            show("record", new R(1));
            System.out.println(new R(2));
            show("enum", E.X);
            show("constant with a body", E.Y);
            System.out.println(E.X.getDeclaringClass().getSimpleName());
            show("class", new C());
            show("inner of it", new C().new In());
            show("static in it", new C.Nest());
            show("local in its method", new C().make());
            show("local in its field", new C().field);
            show("anonymous", new Object() { });
            show("anonymous of the interface", new I() { });
            show("array", new C[0]);
            show("arrays", new R[0][0]);
            Supplier<Object> s = () -> {
                class L { }
                return new L();
            };
            show("in a lambda", s.get());
            yield 1;
        }
        default -> 2;
    };

    int instance = switch (one()) {
        default -> {
            class C { }
            record R(String s) { }
            show("instance field", new C());
            System.out.println(new R("x"));
            show("anonymous in an instance field", new Object() { });
            yield 1;
        }
    };

    static Object plain = new Object() { };

    static Supplier<Object> lambda = () -> {
        class C { }
        return new Pair(new C().getClass().getSimpleName(), new C().getClass());
    };

    static Object inClass = new Object() {
        Object get() {
            class C { }
            return new C();
        }
    }.get();

    static Object inClassSwitch = new Object() {
        Object get() {
            return switch (one()) {
                default -> {
                    class C { }
                    yield new C();
                }
            };
        }
    }.get();

    static int[] array = {switch (one()) {
        default -> {
            class C { }
            show("array", new C());
            yield 1;
        }
    }};

    static {
        int x = switch (one()) {
            default -> {
                class C { }
                show("static block", new C());
                yield 1;
            }
        };
    }

    {
        int x = switch (one()) {
            default -> {
                class C { }
                show("instance block", new C());
                yield 1;
            }
        };
    }

    enum Kind {
        A(switch (one()) {
            default -> {
                class C { }
                show("argument of a constant", new C());
                yield 1;
            }
        });

        Kind(int x) { }
    }

    interface Holder {
        int VALUE = switch (one()) {
            default -> {
                class C { }
                show("interface field", new C());
                yield one();
            }
        };
    }

    static class Sub extends FieldLocalNames {
        Sub() {
            this(switch (one()) {
                default -> {
                    class C { }
                    show("argument of this", new C());
                    yield 1;
                }
            });
        }

        Sub(int x) { }
    }

    static Supplier<Object> lambdaSwitch = () -> switch (one()) {
        default -> {
            class C { }
            yield new C();
        }
    };

    static Object switchLambda = switch (one()) {
        default -> {
            Supplier<Object> s = () -> new Object() { };
            yield s.get();
        }
    };

    static Object nested = switch (one()) {
        default -> {
            class Out {
                static Object in() {
                    class C { }
                    return new C();
                }
            }
            yield Out.in();
        }
    };

    public static void main(String[] args) {
        show("plain", plain);
        System.out.println(lambda.get());
        show("in", inClass);
        show("inClassSwitch", inClassSwitch);
        show("lambdaSwitch", lambdaSwitch.get());
        show("switchLambda", switchLambda);
        show("nested", nested);
        new FieldLocalNames();
        new Sub();
        System.out.println(Kind.A + " " + Holder.VALUE);
    }
}
