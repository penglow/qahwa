// JLS: 14.15-400
// Tests: break to a label that does not enclose it is rejected.
class BadBreakUnknownLabel {
    public static void main(String[] args) {
        a: { }
        while (args.length == 0) { break a; }
    }
}
