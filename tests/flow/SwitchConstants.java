// JLS: 14.11.1-230, 14.11.1-210#2
// Tests: Case constants may be constant expressions on byte, short and char selectors.
class SwitchConstants {
    static final int K = 3;
    public static void main(String[] args) {
        final byte two = 2;
        for (byte b = 0; b < 6; b++) {
            switch (b) {
                case two -> System.out.println(20);
                case K -> System.out.println(30);
                case K + 1 -> System.out.println(40);
                default -> System.out.println(-1);
            }
        }
        short s = -32768;
        switch (s) { case -32768 -> System.out.println(1); default -> System.out.println(0); }
        char c = 'B';
        switch (c) { case 'A' + 1 -> System.out.println(2); default -> System.out.println(0); }
    }
}
