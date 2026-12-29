// A pattern variable shadows a field only where it is in scope (JLS 6.4, 6.4.1).
class ShadowField {
    String s = "field";

    String pick(Object o) {
        if (!(o instanceof String s)) {
            System.out.println(s);
            return "field:" + s;
        } else {
            return "pattern:" + s;
        }
    }

    String both(Object o) {
        if (o instanceof String s) {
            return "pattern=" + s + " field=" + this.s;
        }
        return "field=" + s;
    }

    String change(Object o) {
        if (!(o instanceof String s)) {
            this.s = "changed";
            return s;
        }
        return "still " + s;
    }

    String lambdaInElse(Object o) {
        if (!(o instanceof String s)) {
            java.util.function.Supplier<String> get = () -> s;
            return "lambda:" + get.get();
        } else {
            java.util.function.Supplier<String> get = () -> s.toUpperCase();
            return "lambda:" + get.get();
        }
    }

    String withLocal(Object o) {
        if (o instanceof String s) {
            String t = s + "!";
            return t + "/" + this.s;
        }
        return "none/" + s;
    }

    public static void main(String[] args) {
        ShadowField f = new ShadowField();
        System.out.println(f.pick("abc"));
        System.out.println(f.pick(Integer.valueOf(1)));
        System.out.println(f.both("xy"));
        System.out.println(f.both(null));
        System.out.println(f.lambdaInElse("lo"));
        System.out.println(f.lambdaInElse(Integer.valueOf(2)));
        System.out.println(f.change(Integer.valueOf(3)));
        System.out.println(f.change("keep"));
        System.out.println(f.s);
        System.out.println(f.withLocal("z"));
        System.out.println(f.withLocal(null));
    }
}
