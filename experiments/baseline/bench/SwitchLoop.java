// A small machine: a loop around a switch.
public class SwitchLoop {
    public static void main(String[] args) {
        int state = 0;
        int a = 1;
        int b = 0;
        for (int i = 0; i < 30_000_000; i++) {
            switch (state) {
                case 0:
                    a += b;
                    state = 1;
                    break;
                case 1:
                    b ^= a << 1;
                    state = (a & 1) == 0 ? 2 : 3;
                    break;
                case 2:
                    a -= 3;
                    state = 4;
                    break;
                case 3:
                    a = a * 31 + i;
                    state = 4;
                    break;
                default:
                    b++;
                    state = 0;
            }
        }
        System.out.println(a);
        System.out.println(b);
    }
}
