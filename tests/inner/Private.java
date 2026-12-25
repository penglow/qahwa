/** JLS 6.6.1: nested classes use each other's private members. */
class Private {
    private int secret = 5;
    private static int shared = 6;
    private int get() { return secret; }
    private Private() { }
    class In {
        private int own = 7;
        private int all() { secret++; shared += 2; return secret + shared + get() + own; }
        private class Deep { private int far = own + secret; private int up() { return ++own + far--; } }
    }
    static class Sibling { private String s = "s"; private Sibling() { } int peek(Private p) { return p.secret; } }
    interface Face { private int hid() { return 1; } default int show() { return hid(); } }
    public static void main(String[] args) {
        Private p = new Private();
        In i = p.new In();
        System.out.println(i.all() + " " + i.own + " " + i.new Deep().up() + " " + new Sibling().s + new Sibling().peek(p));
        i.own += p.get();
        i.own++;
        System.out.println(i.own + new Face() { }.show());
    }
}
