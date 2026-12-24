// Unlike `=`, `+=` reads the old value first.
class NullCompoundStore {
    int f;
    static int say(String s) { System.out.println(s); return 1; }

    public static void main(String[] args) {
        NullCompoundStore x = null;
        x.f += say("value");
    }
}
