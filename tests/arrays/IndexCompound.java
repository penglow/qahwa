// `+=` looks at the element before the value on the right runs.
class IndexCompound {
    static int say(int v) { System.out.println("value"); return v; }

    public static void main(String[] args) {
        int[] a = new int[1];
        a[9] += say(1);
    }
}
