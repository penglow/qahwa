import java.util.Scanner;

/** Asks for a name on the standard input and greets it. An argument replaces the greeting. */
public class Greeting {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        String greeting = args.length > 0 ? args[0] : "Hello";
        while (in.hasNextLine()) {
            String name = in.nextLine().strip();
            if (name.isEmpty()) throw new IllegalArgumentException("no name");
            System.out.println(greeting + ", " + name + "!");
        }
    }
}
