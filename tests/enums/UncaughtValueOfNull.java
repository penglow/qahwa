// valueOf with a null name.
enum NullColor {
    RED,
    GREEN;
}
class UncaughtValueOfNull {
    public static void main(String[] args) {
        System.out.println("before null");
        String name = null;
        System.out.println(NullColor.valueOf(name));
    }
}
