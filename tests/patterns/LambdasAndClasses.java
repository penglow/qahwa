// Pattern variables inside lambdas, local classes and anonymous classes (JLS 6.3, 6.4, 15.27).
class LambdasAndClasses {
    static String inLambda(Object o) {
        java.util.function.Function<Object, String> f = x -> {
            if (x instanceof String s) {
                return "s:" + s.toUpperCase();
            }
            if (x instanceof Integer n && n > 2) {
                return "n:" + n;
            }
            return "other";
        };
        return f.apply(o);
    }

    static String lambdaCondition(Object o) {
        java.util.function.Predicate<Object> starts = x -> x instanceof String s && s.startsWith("a");
        java.util.function.Predicate<Object> notEmpty = x -> !(x instanceof String s) || !s.isEmpty();
        return starts.test(o) + " " + notEmpty.test(o);
    }

    static String localClass(Object o) {
        if (o instanceof String s) {
            class Local {
                String show() {
                    return "local:" + s;
                }
            }
            return new Local().show();
        }
        return "none";
    }

    static String localClassOwnName(Object o) {
        if (o instanceof String s) {
            class Local {
                String s = "inner";
                String m(String s) {
                    return s;
                }
                String show() {
                    return s + "/" + m("param");
                }
            }
            return new Local().show() + "/" + s;
        }
        return "none";
    }

    static String anonymous(Object o) {
        if (o instanceof Integer n) {
            java.util.function.Supplier<String> sup = new java.util.function.Supplier<String>() {
                public String get() {
                    return "anon:" + (n + 1);
                }
            };
            return sup.get();
        }
        return "none";
    }

    static String anonymousOwnName(Object o) {
        if (o instanceof String s) {
            java.util.function.Supplier<String> sup = new java.util.function.Supplier<String>() {
                String s = "fieldInAnon";
                public String get() {
                    return s + ":" + s.length();
                }
            };
            return sup.get() + "/" + s;
        }
        return "none";
    }

    static String lambdaInsidePattern(Object o) {
        if (o instanceof String s) {
            java.util.function.Function<String, String> f = x -> s + x;
            return f.apply("!");
        }
        return "none";
    }

    public static void main(String[] args) {
        System.out.println(inLambda("abc") + " " + inLambda(Integer.valueOf(5)) + " " + inLambda(null));
        System.out.println(lambdaCondition("apple") + " " + lambdaCondition("berry"));
        System.out.println(lambdaCondition(Integer.valueOf(1)));
        System.out.println(localClass("lo") + " " + localClass(null));
        System.out.println(localClassOwnName("out"));
        System.out.println(anonymous(Integer.valueOf(4)) + " " + anonymous("x"));
        System.out.println(anonymousOwnName("out"));
        System.out.println(lambdaInsidePattern("a"));
    }
}
