import java.nio.*;
class CharBufferMore {
    static void t(String name, Runnable r) {
        try { r.run(); System.out.println(name + " ok"); }
        catch (Throwable e) { System.out.println(name + " " + e.getClass().getName() + ": " + e.getMessage()); }
    }
    public static void main(String[] args) {
        CharBuffer full = CharBuffer.allocate(1);
        full.put('x');
        t("put char", () -> full.put('y'));
        t("put string", () -> full.put("ab"));
        t("put chars", () -> full.put(new char[] {'a', 'b'}));
        t("put string range", () -> full.put("abc", 0, 2));
        t("get char", () -> full.get());
        t("get chars", () -> full.get(new char[2]));
        t("get chars range", () -> full.get(new char[2], 0, 2));
        CharBuffer empty = CharBuffer.allocate(1);
        empty.get();
        t("empty get", () -> empty.get());
        t("empty get chars", () -> empty.get(new char[2]));
        t("empty put", () -> empty.put('a'));
        CharBuffer zero = CharBuffer.allocate(0);
        t("zero put", () -> zero.put('a'));
        t("zero put string", () -> zero.put("a"));
        t("zero get", () -> zero.get());
        t("zero get 0", () -> zero.get(new char[0]));
        CharBuffer two = CharBuffer.allocate(2);
        two.put('a');
        t("put string overflow", () -> two.put("bc"));
        t("put string range overflow", () -> two.put("abcd", 0, 2));
        t("get range too big", () -> two.get(new char[1], 0, 2));
        t("put offset bad", () -> two.put(new char[2], -1, 1));
        t("get offset bad", () -> two.get(new char[2], 0, 3));
        t("put null", () -> two.put((char[]) null));
        t("get null", () -> two.get((char[]) null));
        t("put string null", () -> two.put((String) null));
        CharBuffer ok = CharBuffer.allocate(4);
        ok.put("ab");
        char[] out = new char[2];
        ok.get(out);
        System.out.println(new String(out));
    }
}
