import java.util.*;

// The scanner is an iterator too, but nobody removes anything from it.
public class ScannerAndRemove {
    interface Part extends AutoCloseable {
        void close();
    }
    static void finish(AutoCloseable c) throws Exception {
        c.close();
    }
    public static void main(String[] args) throws Exception {
        Scanner in = new Scanner("1 2 3");
        Collection<Integer> all = new ArrayList<>();
        while (in.hasNextInt()) all.add(in.nextInt());
        all.remove(2);
        Iterator<Integer> it = all.iterator();
        it.next();
        it.remove();
        System.out.println(all);
        Part p = () -> System.out.println("closed");
        finish(p);
        finish(in);
        in.remove();
    }
}
