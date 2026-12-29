// Pattern variables in switch expressions and switch statement groups (JLS 6.3.1.6, 6.3.2.6).
class SwitchFlow {
    static String arrowExpr(Object o, int k) {
        return switch (k) {
            case 0 -> o instanceof String s ? s.toUpperCase() : "none";
            case 1 -> {
                if (!(o instanceof String s)) {
                    yield "no";
                }
                yield "len:" + s.length();
            }
            case 2 -> {
                if (o instanceof String s) {
                    yield "yes:" + s;
                } else {
                    yield "else";
                }
            }
            case 3 -> throw new IllegalArgumentException("three");
            default -> "default";
        };
    }

    static String groupExpr(Object o, int k) {
        return switch (k) {
            case 0:
                if (!(o instanceof String s)) {
                    yield "none";
                }
                yield s + "!";
            case 1:
                if (o instanceof String s) {
                    yield "a:" + s;
                } else {
                    yield "b";
                }
            default:
                yield "d";
        };
    }

    static String groupStmt(Object o, int k) {
        String out = "";
        switch (k) {
            case 0:
                if (!(o instanceof String s)) {
                    break;
                }
                out = s.toUpperCase();
                break;
            case 1:
                if (o instanceof String s) {
                    out = s;
                } else {
                    out = "none";
                }
                break;
            case 2:
                if (!(o instanceof String s)) {
                    out = "skip";
                    break;
                }
                out = "two:" + s;
            case 3:
                out = out + ":three";
                break;
            default:
                out = "other";
        }
        return out;
    }

    public static void main(String[] args) {
        System.out.println(arrowExpr("ab", 0) + " " + arrowExpr(Integer.valueOf(1), 0));
        System.out.println(arrowExpr("abcd", 1) + " " + arrowExpr("x", 2) + " " + arrowExpr("x", 7));
        try {
            arrowExpr("x", 3);
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
        System.out.println(groupExpr("xy", 0) + " " + groupExpr("xy", 1) + " " + groupExpr("xy", 9));
        System.out.println(groupStmt("abc", 0) + " " + groupStmt(Integer.valueOf(1), 0));
        System.out.println(groupStmt("abc", 1));
        System.out.println(groupStmt("abc", 2) + " " + groupStmt(Integer.valueOf(1), 2));
        System.out.println(groupStmt("abc", 3));
    }
}
