// Uses: uncaught NullPointerException, HashMap missing key
import java.util.*;
public class UncaughtNull {
    static class Contact {
        String phone;
        Contact(String p) { phone = p; }
    }
    public static void main(String[] args) {
        Map<String, Contact> book = new HashMap<>();
        book.put("ali", new Contact("555-1234"));
        book.put("sara", new Contact("555-9876"));
        String[] wanted = {"ali", "sara", "mona"};
        for (String n : wanted) {
            System.out.println("looking up " + n);
            Contact c = book.get(n);
            System.out.println(c.phone.substring(4));
        }
        System.out.println("finished");
    }
}
