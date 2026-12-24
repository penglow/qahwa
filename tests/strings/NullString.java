// `switch` on a null string, after the value was worked out.
class NullString {
    static String none() { System.out.println("none"); return null; }

    public static void main(String[] args) {
        switch (none()) {
            case "a": System.out.println("a");
            default: System.out.println("default");
        }
    }
}
