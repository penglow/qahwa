// Pattern variables are in scope after if statements that cannot complete normally (JLS 6.3.2.2, 14.22).
class Exits {
    static String byReturn(Object o) {
        if (!(o instanceof String s)) {
            return "not a string";
        }
        return "return:" + s.toUpperCase();
    }

    static String byThrow(Object o) {
        if (!(o instanceof String s)) {
            throw new IllegalArgumentException("not a string");
        }
        return "throw:" + s;
    }

    static String elseThrows(Object o) {
        if (o instanceof String s) {
            // The then branch can complete normally.
        } else {
            throw new IllegalArgumentException("bad");
        }
        return "after:" + s.length();
    }

    static String loopContinue(Object[] items) {
        String out = "";
        for (int i = 0; i < items.length; i++) {
            if (!(items[i] instanceof String s)) {
                continue;
            }
            out += s + ";";
        }
        return out;
    }

    static String labeledBreak(Object o, int n) {
        String out = "start";
        L: {
            if (n == 0) {
                out = "break0";
                break L;
            }
            if (!(o instanceof String s)) {
                out = "not";
                break L;
            }
            out = "label:" + s;
        }
        return out;
    }

    static String labeledScope(Object o) {
        L: if (!(o instanceof String s)) {
            return "none";
        }
        return "label-scope:" + s;
    }

    static int switchYield(Object o, int k) {
        return switch (k) {
            case 0 -> {
                if (!(o instanceof String s)) {
                    yield -1;
                }
                yield s.length();
            }
            case 1 -> {
                if (o instanceof String s) {
                    yield s.length() * 2;
                } else {
                    yield 0;
                }
            }
            default -> -2;
        };
    }

    public static void main(String[] args) {
        System.out.println(byReturn("ab") + " " + byReturn(Integer.valueOf(1)));
        System.out.println(byThrow("cd"));
        try {
            byThrow(null);
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
        System.out.println(elseThrows("ef"));
        try {
            elseThrows(Integer.valueOf(2));
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
        System.out.println(loopContinue(new Object[]{"a", Integer.valueOf(2), "bc"}));
        System.out.println(labeledBreak("xy", 1) + " " + labeledBreak("xy", 0) + " " + labeledBreak(Integer.valueOf(1), 1));
        System.out.println(labeledScope("zz") + " " + labeledScope(Integer.valueOf(1)));
        System.out.println(switchYield("abcd", 0) + " " + switchYield("k", 1) + " " + switchYield("k", 9));
    }
}
