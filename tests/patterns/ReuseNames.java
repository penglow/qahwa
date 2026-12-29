// The same pattern variable name may be declared in separate scopes (JLS 6.4).
class ReuseNames {
    static class Point {
        final int x, y;
        Point(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

    static String points(Object a, Object b, Object c) {
        String out = "";
        if (a instanceof Point p) {
            out += "a:" + p.x + "," + p.y + " ";
        }
        if (b instanceof Point p) {
            out += "b:" + p.x + "," + p.y + " ";
        } else if (c instanceof Point p) {
            out += "c:" + p.x + "," + p.y + " ";
        }
        return out;
    }

    static String blocks(Object a, Object b) {
        String out = "";
        {
            if (a instanceof String s) {
                out += "1:" + s + " ";
            }
        }
        {
            if (b instanceof String s) {
                out += "2:" + s + " ";
            }
        }
        return out;
    }

    static String branches(Object a, Object b) {
        String out = "";
        if (a instanceof String s) {
            if (s.length() > 2) {
                out += "long:" + s;
            } else {
                out += "short:" + s;
            }
        } else if (b instanceof String s) {
            out += "fallback:" + s;
        }
        return out;
    }

    static String loops(Object[] items) {
        String out = "";
        for (int i = 0; i < items.length; i++) {
            if (items[i] instanceof String s) {
                out += s;
            }
            if (items[i] instanceof Integer n && n > 1) {
                out += n;
            }
        }
        return out;
    }

    static String switchNames(Object o, int k) {
        return switch (k) {
            case 0 -> o instanceof String s ? s : "none";
            case 1 -> o instanceof String s ? s + "!" : "none";
            default -> o instanceof Integer n ? "n" + n : "other";
        };
    }

    public static void main(String[] args) {
        System.out.println(points(new Point(1, 2), new Point(3, 4), new Point(5, 6)));
        System.out.println(points(Integer.valueOf(0), new Point(7, 8), new Point(9, 10)));
        System.out.println(points(null, null, new Point(11, 12)));
        System.out.println(blocks("a", "bb"));
        System.out.println(branches("abc", "zz"));
        System.out.println(branches("a", "zz"));
        System.out.println(branches(Integer.valueOf(1), "fallback"));
        System.out.println(loops(new Object[]{"x", Integer.valueOf(1), "y", Integer.valueOf(2)}));
        System.out.println(switchNames("q", 0));
        System.out.println(switchNames("q", 1));
        System.out.println(switchNames(Integer.valueOf(5), 2));
    }
}
