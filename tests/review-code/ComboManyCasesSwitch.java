public class ComboManyCasesSwitch {
    record Wrap(int k, String s) {}

    static String bigSwitch(Object o) {
        return switch (o) {
            case null -> "null";
            case Wrap(int k, String s) when k == 0 -> "w0:" + s;
            case Wrap(int k, String s) when k == 1 -> "w1:" + s;
            case Wrap(int k, String s) when k == 2 -> "w2:" + s;
            case Wrap(int k, String s) when k == 3 -> "w3:" + s;
            case Wrap(int k, String s) when k == 4 -> "w4:" + s;
            case Wrap(int k, String s) when k == 5 -> "w5:" + s;
            case Wrap(int k, String s) when k == 6 -> "w6:" + s;
            case Wrap(int k, String s) when k == 7 -> "w7:" + s;
            case Wrap(int k, String s) when k == 8 -> "w8:" + s;
            case Wrap(int k, String s) when k == 9 -> "w9:" + s;
            case Wrap(int k, String s) -> "wOther:" + k;
            case String s when s.equals("a") -> "sa";
            case String s when s.equals("b") -> "sb";
            case String s when s.equals("c") -> "sc";
            case String s when s.equals("d") -> "sd";
            case String s when s.equals("e") -> "se";
            case String s -> "s:" + s;
            case Integer i when i < 0 -> "neg";
            case Integer i when i == 0 -> "zero";
            case Integer i when i < 10 -> "small";
            case Integer i -> "big:" + i;
            case Long l -> "long:" + l;
            case Double d -> "dbl:" + d;
            case Boolean b -> "bool:" + b;
            default -> "def";
        };
    }

    static int bigIntSwitch(int n) {
        return switch (n) {
            case 0 -> 10; case 1 -> 11; case 2 -> 12; case 3 -> 13; case 4 -> 14;
            case 5 -> 15; case 6 -> 16; case 7 -> 17; case 8 -> 18; case 9 -> 19;
            case 100 -> 1000; case 200 -> 2000; case 300 -> 3000; case 400 -> 4000;
            case 500 -> 5000; case -10 -> -100; case -1 -> -1;
            default -> n * 2;
        };
    }

    public static void main(String[] args) {
        for (int i = 0; i <= 11; i++) System.out.println(bigSwitch(new Wrap(i, "x")));
        for (String s : new String[] { "a", "c", "e", "z" }) System.out.println(bigSwitch(s));
        for (Object o : new Object[] { null, -1, 0, 5, 50, 9L, 1.5, true, 'q' }) System.out.println(bigSwitch(o));
        int acc = 0;
        for (int n : new int[] { -10, -1, 0, 5, 9, 10, 100, 300, 500, 777 }) {
            acc += bigIntSwitch(n);
        }
        System.out.println("acc=" + acc);
    }
}
