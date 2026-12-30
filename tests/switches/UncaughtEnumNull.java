// Switching over a null enum without a null label ends with an uncaught NullPointerException.
class UncaughtEnumNull {
    enum Day { MONDAY, TUESDAY, WEDNESDAY }

    static String work(Day day) {
        return switch (day) {
            case MONDAY -> "start";
            case TUESDAY -> "more";
            case WEDNESDAY -> "half";
        };
    }

    static String oldForm(Day day) {
        switch (day) {
            case MONDAY:
                return "m";
            case TUESDAY:
                return "t";
            case WEDNESDAY:
                return "w";
            default:
                return "none";
        }
    }

    static Day pick(boolean first) {
        return first ? Day.MONDAY : Day.TUESDAY;
    }

    public static void main(String[] args) {
        System.out.println(work(pick(true)));
        System.out.println(work(pick(false)));
        System.out.println(oldForm(Day.WEDNESDAY));
        System.out.println("before null enum switch");
        Day none = null;
        System.out.println(work(none));
        System.out.println("not reached");
    }
}
