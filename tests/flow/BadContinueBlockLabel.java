// JLS: 14.16-300#2
// Tests: continue cannot name a label on a block.
class BadContinueBlockLabel {
    public static void main(String[] args) {
        a: { continue a; }
    }
}
