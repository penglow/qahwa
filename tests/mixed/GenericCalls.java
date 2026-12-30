// JLS 4.10.4, 18.*: generic methods infer an intersection for their type argument.
import java.util.*;
import java.util.stream.*;
class GenericCalls {
    interface A { String n(); }
    interface B { String m(); }
    static class Circle implements A, B { public String n() { return "circle"; } public String m() { return "round"; } }
    static class Square implements A, B { public String n() { return "square"; } public String m() { return "boxy"; } }
    static <T> T pick(boolean f, T x, T y) { return f ? x : y; }
    public static void main(String[] args) {
        var xs = List.of(1, "a");
        System.out.println(xs + " " + xs.get(0).getClass().getSimpleName());
        var ys = List.of(new Circle(), new Square());
        System.out.println(ys.get(0).n() + ys.get(1).m());
        var zs = Arrays.asList(new Circle(), new Square());
        System.out.println(zs.get(0).n() + " " + zs.get(1).m());
        var st = Stream.of(new Circle(), new Square());
        System.out.println(st.map(x -> x.n()).collect(Collectors.joining(",")));
        var st2 = Stream.of(1, "a");
        System.out.println(st2.map(Object::toString).collect(Collectors.joining(",")));
        var mp = Map.of("k1", 1, "k2", "v");
        System.out.println(mp.get("k1") + " " + mp.get("k2"));
        var hs = new HashSet<>(List.of(new Circle(), new Square()));
        System.out.println(hs.size() + " " + pick(true, new Circle(), new Square()).m());
        System.out.println(pick(true, new Circle(), new Square()).getClass().getSimpleName());
    }
}
