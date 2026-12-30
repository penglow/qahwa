// A NullPointerException inside a compact constructor, using the implicit parameter name in the message
// (JLS 8.10.4.2).
class UncaughtCompactNpe {
    record Label(String text, int priority) {
        Label {
            int length = text.length();
            if (length > 100) {
                text = text.substring(0, 100);
            }
        }

        String shortText() {
            return text.length() > 3 ? text.substring(0, 3) : text;
        }

        int weight() {
            return priority * 2 + text.length();
        }
    }

    static Label make(String text, int priority) {
        return new Label(text, priority);
    }

    public static void main(String[] args) {
        Label a = make("alpha", 1);
        Label b = make("beta", 2);
        System.out.println(a);
        System.out.println(b);
        System.out.println(a.shortText() + " " + b.shortText());
        System.out.println(a.weight() + b.weight());
        System.out.println(a.equals(make("alpha", 1)));
        System.out.println(a.hashCode() == make("alpha", 1).hashCode());
        System.out.println(a.equals(b));
        System.out.println(make("x".repeat(120), 5));
        System.out.println("about to construct with a null text");
        Label bad = make(null, 7);
        System.out.println("not reached " + bad);
    }
}
