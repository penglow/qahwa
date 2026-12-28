public class LostIntern {
    static String[] more = new String[40];
    static int f() {
        try { return f(); }
        catch (StackOverflowError e) { for (String s : more) s.intern(); return 1; }
    }
    public static void main(String[] a) {
        String[] first = new String[25];
        for (int i = 0; i < 25; i++) first[i] = ("q" + i).intern();
        for (int i = 0; i < 40; i++) more[i] = "p" + i;
        f();
        int same = 0;
        for (int i = 0; i < 25; i++) if (("q" + i).intern() == first[i]) same++;
        System.out.println(same);
    }
}
