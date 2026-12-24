class NullArrayStore {
    static int say(String s) { System.out.println(s); return 0; }

    public static void main(String[] args) {
        int[] a = null;
        a[say("index")] = say("value");
    }
}
