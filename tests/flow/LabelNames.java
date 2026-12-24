// JLS: 14.7-200, 14.7-220#1, 14.7-300
// Tests: A label may share a local name and be reused after its statement ends.
class LabelNames {
    public static void main(String[] args) {
        int a = 0;
        a: while (a < 3) { a++; continue a; }
        a: { if (a == 3) break a; System.out.println(-1); }
        System.out.println(a);
    }
}
