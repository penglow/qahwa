public class EnumSwitchAddedMiddle {
    enum Day {
        MON, TUE, WED, THU, FRI, SAT, SUN;

        static Day next(Day d) {
            return switch (d) {
                case MON -> TUE;
                case TUE -> WED;
                case WED -> THU;
                case THU -> FRI;
                case FRI -> SAT;
                case SAT -> SUN;
                case SUN -> MON;
            };
        }
    }

    enum Sparse {
        C0, C1, C2, C3, C4, C5, C6, C7, C8, C9, C10, C11, C12
    }

    static int switchSparse(Sparse s) {
        return switch (s) {
            case C0 -> 100;
            case C5 -> 500;
            case C12 -> 1200;
            default -> -s.ordinal();
        };
    }

    static String oldSwitch(Day d) {
        String r = "";
        switch (d) {
            case WED:
                r += "W";
            case THU:
                r += "T";
                break;
            case MON:
            case FRI:
                r += "MF";
                break;
            default:
                r += "O";
        }
        return r;
    }

    public static void main(String[] args) {
        Day d = Day.MON;
        for (int i = 0; i < 8; i++) {
            System.out.println(d + " -> " + oldSwitch(d));
            d = Day.next(d);
        }
        for (Sparse s : Sparse.values()) {
            System.out.println(s + ":" + switchSparse(s));
        }
    }
}
