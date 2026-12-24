// A constant made of many parts, which are also used on their own.
class LongConstantChain {
    static final String AB = "a" + "b";
    static final String ABC = AB + "c";
    static final String TEN = "0" + 1 + 2 + '3' + 4L + "56" + ("7" + 8) + 9;
    static final String ALL = TEN + TEN + ABC + AB + TEN;

    public static void main(String[] args) {
        System.out.println(AB);
        System.out.println(ABC);
        System.out.println(TEN);
        System.out.println(ALL);
        System.out.println("x" + AB + AB == "xabab");
    }
}
