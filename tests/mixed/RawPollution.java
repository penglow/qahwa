// JLS 4.6, 5.1.9, 5.5: raw types let wrong objects in; casts happen where erased types differ.
import java.util.*;
class RawPollution {
    interface A { String a(); }
    interface B { String b(); }
    static class X implements A, B { public String a() { return "xa"; } public String b() { return "xb"; } }
    static class W implements A { public String a() { return "wa"; } }
    static class Holder<T extends A & B> {
        T v;
        Holder(T v) { this.v = v; }
        T get() { return v; }
        void take(T x) { System.out.println("take " + x.a() + x.b()); }
        String both() { return v.a() + v.b(); }
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void main(String[] args) {
        Holder raw = new Holder(new X());
        System.out.println(raw.both());
        raw.v = new W();
        try { System.out.println(raw.both()); } catch (ClassCastException e) { System.out.println("raw " + e.getMessage()); }
        try { raw.take(new W()); } catch (ClassCastException e) { System.out.println("take " + e.getMessage()); }
        try { System.out.println(((B) raw.get())); } catch (ClassCastException e) { System.out.println("get " + e.getMessage()); }
        List rawList = new ArrayList();
        rawList.add(new W());
        List<String> ls = rawList;
        try { System.out.println(ls.get(0)); } catch (ClassCastException e) { System.out.println("list " + e.getMessage()); }
        var list = new ArrayList<>(List.of(new X()));
        List raw2 = list;
        raw2.add(new W());
        System.out.println(list.get(0).a());
        try { System.out.println(list.get(1).b()); } catch (ClassCastException e) { System.out.println("list2 " + e.getMessage()); }
    }
}
