// What printf has already written when a later part is wrong.
class FormatPartial {
    public static void main(String[] args) {
        System.out.print("1: ");
        try {
            System.out.printf("a %s b %d c%n", "one", "two");
        } catch (RuntimeException e) {
            System.out.println();
            System.out.println(e);
        }
        System.out.print("2: ");
        try {
            System.out.printf("x=%d y=%d%n", 5);
        } catch (RuntimeException e) {
            System.out.println();
            System.out.println(e);
        }
        System.out.print("3: ");
        try {
            System.out.printf("head %s %z", "ok", 1);
        } catch (RuntimeException e) {
            System.out.println();
            System.out.println(e);
        }
        System.out.print("4: ");
        try {
            String.format("ok %s bad %d", "x", "y");
        } catch (RuntimeException e) {
            System.out.println("caught " + e);
        }
        System.out.println("after");
        try {
            System.err.printf("err %d %s%n", 1, 2);
        } catch (RuntimeException e) {
            System.err.println(e);
        }
        try {
            System.err.format("err %s %d%n", "ok", "bad");
        } catch (RuntimeException e) {
            System.err.println();
            System.err.println(e);
        }
    }
}
