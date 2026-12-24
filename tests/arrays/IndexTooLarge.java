class IndexTooLarge {
    static int say(int v) { System.out.println("value"); return v; }

    public static void main(String[] args) {
        int[] a = new int[3];
        a[3] = say(1);
    }
}
