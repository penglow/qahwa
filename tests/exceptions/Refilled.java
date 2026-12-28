import java.util.*;
public class Refilled {
    public static void main(String[] a) {
        try { new ArrayList<>().get(3); }
        catch (RuntimeException e) {
            e.fillInStackTrace();
            throw e;
        }
    }
}
