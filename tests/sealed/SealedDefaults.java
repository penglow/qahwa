// A sealed interface with constants, default methods and a private helper.
sealed interface Greeter permits Formal, Casual {
    int LIMIT = 12;

    String name();

    private String clip(String text) {
        return text.length() > LIMIT ? text.substring(0, LIMIT) : text;
    }

    default String greeting() {
        return clip("Hello, " + name() + "!");
    }

    static String twice(Greeter greeter) {
        return greeter.greeting() + " / " + greeter.greeting();
    }
}

final class Formal implements Greeter {
    private final String title;
    Formal(String title) { this.title = title; }
    public String name() { return "Dr. " + title; }
}

record Casual(String handle) implements Greeter {
    public String name() { return "@" + handle; }
}

class SealedDefaults {
    static String message(Greeter greeter) {
        if (greeter instanceof Formal formal) return "formal " + formal.name().length();
        if (greeter instanceof Casual casual) return "casual " + casual.handle();
        return "greeter";
    }

    public static void main(String[] args) {
        Greeter[] all = {
            new Formal("Ada"),
            new Casual("bob"),
            new Casual("very-long-handle-name"),
            new Formal("Lovelace")
        };
        for (Greeter greeter : all) {
            System.out.println(greeter.getClass().getSimpleName() + " | " + greeter.greeting() + " | " + message(greeter));
        }
        System.out.println("constant=" + Greeter.LIMIT);
        System.out.println("twice=" + Greeter.twice(all[0]));
        Greeter greeter = all[1];
        Casual casual = (Casual) greeter;
        System.out.println("cast handle=" + casual.handle());
        System.out.println("casual is Formal=" + (((Greeter) casual) instanceof Formal));
        System.out.println("formal is Greeter=" + (all[0] instanceof Greeter));
    }
}
