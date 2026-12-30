// valueOf with a name that is not a constant (JLS 8.9.3).
enum UncaughtColor {
    RED {
        public String toString() {
            return "red";
        }
    },
    GREEN,
    BLUE;
}
class UncaughtValueOfUnknown {
    public static void main(String[] args) {
        System.out.println("looking up VIOLET");
        System.out.println(UncaughtColor.valueOf("VIOLET"));
    }
}
