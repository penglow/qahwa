// The arguments run before Java notices that the object is null (JLS 15.12.4).
class NullReceiverRunsArguments {
    int f;
    void m(int n) { System.out.println("m"); }
    static int say(String s) { System.out.println(s); return 1; }

    public static void main(String[] args) {
        NullReceiverRunsArguments x = null;
        x.m(say("argument"));
    }
}
