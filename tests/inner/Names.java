/** The names of nested, local and anonymous classes. */
class Names {
    static void who(Object o) { System.out.println(o.getClass().getName() + "|" + o.getClass().getSimpleName()); }
    Object field = new Object() { };
    static Object fixed = new Object() { };
    class In { Object o = new Object() { }; class Loc { } }
    static class Nested { static void go() { class Loc { } who(new Loc()); who(new Object() { }); } }
    static void one() { class Loc { class Deep { } } who(new Loc()); who(new Loc().new Deep()); }
    static void two() { class Loc { void in() { class Loc2 { } who(new Loc2()); who(new Object() { }); } } who(new Loc()); new Loc().in(); }
    static void three() { class Other { } who(new Other()); who(new Object() { Object o = new Object() { }; { who(o); } }); }
    Names() { who(new Object() { }); }
    public static void main(String[] args) {
        one();
        two();
        three();
        Nested.go();
        Names n = new Names();
        who(n.field);
        who(fixed);
        who(n.new In().o);
        who(n.new In().new Loc());
        who(new Names[0]);
        who(new Object[0][0]);
        { class Loc { } who(new Loc()); }
        { class Loc { } who(new Loc()); }
    }
}
