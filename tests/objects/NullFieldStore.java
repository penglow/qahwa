class NullFieldStore {
    int f;
    static int say(String s) { System.out.println(s); return 1; }

    public static void main(String[] args) {
        NullFieldStore x = null;
        x.f = say("value");
    }
}
