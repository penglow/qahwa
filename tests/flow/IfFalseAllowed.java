// JLS: 14.22-300-I.1, 14.22-300-I.4
// Tests: Dead branches of if (false) and if (true) are legal.
class IfFalseAllowed {
    public static void main(String[] args) {
        final boolean debug = false;
        if (false) System.out.println(1);
        if (debug) { System.out.println(2); }
        if (true) System.out.println(3); else System.out.println(4);
        while (args.length > 0) { if (false) return; break; }
        System.out.println(5);
    }
}
