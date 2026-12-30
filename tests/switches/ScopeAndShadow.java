// Scopes of pattern variables in cases, guards, groups and after the switch.
class ScopeAndShadow {
    int s = 100;

    int arrow(Object value) {
        return switch (value) {
            case String s when s.length() < 5 -> s.length() + this.s;
            case String s -> s.length() + this.s + 1;
            case Integer s -> s + this.s;
            case null -> this.s;
            default -> this.s * 2;
        };
    }

    String groups(Object value) {
        String out;
        switch (value) {
            case String s:
                out = "string " + s + " field " + this.s;
                break;
            case Integer s:
                out = "int " + s + " field " + this.s;
                break;
            case null:
                out = "null";
                break;
            default:
                out = "other";
        }
        return out;
    }

    String after(Object value) {
        String text = switch (value) {
            case String s -> {
                int local = s.length();
                yield s + ":" + local;
            }
            case Integer i -> {
                int local = i + 1;
                yield "n" + local;
            }
            default -> "none";
        };
        String s = "after";
        return text + " / " + s;
    }

    String shadowField() {
        String s = "local";
        return s + " vs " + this.s;
    }

    public static void main(String[] args) {
        ScopeAndShadow scope = new ScopeAndShadow();
        Object[] values = { "abc", "longer", 7, null, true };
        for (Object value : values) {
            System.out.println(scope.arrow(value) + " | " + scope.groups(value) + " | " + scope.after(value));
        }
        System.out.println(scope.shadowField());
        System.out.println("field still " + scope.s);
    }
}
