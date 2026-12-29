// The unnamed pattern variable `_` declares nothing that can be referenced (JLS 14.30.1).
class Unnamed {
    static String single(Object o) {
        if (o instanceof String _) {
            return "string";
        }
        if (o instanceof Integer _) {
            return "integer";
        }
        return "other";
    }

    static String both(Object o, Object p) {
        String out = "";
        if (o instanceof String _ && p instanceof Integer _) {
            out += "both ";
        }
        if (o instanceof String _ || p instanceof Integer _) {
            out += "one ";
        }
        if (!(o instanceof String _)) {
            out += "not ";
        }
        return out;
    }

    static String ternary(Object o, Object p) {
        String a = o instanceof String _ ? "str" : "no";
        int b = p instanceof Integer _ ? 1 : 0;
        return a + ":" + b;
    }

    static String loops(Object o) {
        int n = 0;
        while (!(o instanceof String _)) {
            n++;
            o = "x";
        }
        return n + ":done";
    }

    static String switchArms(Object o, int k) {
        return switch (k) {
            case 0 -> o instanceof String _ ? "s" : "no";
            case 1 -> {
                if (o instanceof Integer _) {
                    yield "i";
                }
                yield "no";
            }
            default -> "d";
        };
    }

    static String finalUnnamed(Object o) {
        if (o instanceof final String _) {
            return "final-string";
        }
        return "no";
    }

    public static void main(String[] args) {
        System.out.println(single("abc"));
        System.out.println(single(Integer.valueOf(3)));
        System.out.println(single(null));
        System.out.println(both("a", Integer.valueOf(1)));
        System.out.println(both("a", "b"));
        System.out.println(both(Integer.valueOf(1), null));
        System.out.println(ternary("x", Integer.valueOf(2)));
        System.out.println(ternary(null, null));
        System.out.println(loops(Integer.valueOf(0)));
        System.out.println(loops("start"));
        System.out.println(switchArms("x", 0));
        System.out.println(switchArms(Integer.valueOf(1), 1));
        System.out.println(switchArms("x", 2));
        System.out.println(finalUnnamed("yes"));
        System.out.println(finalUnnamed(7));
    }
}
