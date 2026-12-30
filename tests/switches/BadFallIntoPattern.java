// A statement group cannot fall through into a pattern that declares a variable.
class BadFallIntoPattern {
    static void handle(Object value) {
        switch (value) {
            case String s:
                System.out.println(s.length());
            case Integer i:
                System.out.println(i + 1);
                break;
            default:
                break;
        }
    }
}
