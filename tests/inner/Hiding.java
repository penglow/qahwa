/** JLS 6.4.1, 15.12.1: which class a simple name belongs to. */
class Hiding {
    String f = "outer";
    static String who() { return "outer who"; }
    String who(int x) { return "outer who int"; }
    String only() { return "outer only"; }
    static class Top { String f = "top"; String only() { return "top only"; } }
    class In extends Top {
        String a() { return f + " " + Hiding.this.f + " " + only() + " " + Hiding.this.only(); }
        String b() { String f = "local"; return f + " " + this.f + " " + super.f + " " + Hiding.who(); }
    }
    String c(String f) {
        class Loc { String g() { return f; } String h(String f) { return f + Hiding.this.f; } }
        return new Loc().g() + new Loc().h("p");
    }
    String d() {
        String x = "x";
        return new Object() { String x = "field"; String g() { return x; } String h() { String x = "l"; return x + this.x; } }.h() + x;
    }
    public static void main(String[] args) {
        Hiding h = new Hiding();
        System.out.println(h.new In().a() + ", " + h.new In().b() + ", " + h.c("c") + ", " + h.d());
    }
}
