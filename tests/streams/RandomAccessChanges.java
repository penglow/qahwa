import java.util.*;

class RandomAccessChanges extends AbstractList<Integer> implements RandomAccess {
    int n = 3;
    public int size() { return 3; }
    public Integer get(int i) {
        if (i >= n) throw new IndexOutOfBoundsException("get");
        return i;
    }
    public static void main(String[] args) {
        for (int limit = 0; limit <= 3; limit++) {
            for (int n = 0; n <= 3; n++) {
                RandomAccessChanges list = new RandomAccessChanges();
                list.n = n;
                try {
                    list.stream().limit(limit).forEach(x -> System.out.println(x));
                } catch (Exception e) { System.out.println(e); }
            }
        }
        RandomAccessChanges list = new RandomAccessChanges();
        try {
            list.stream().forEach(x -> list.n--);
        } catch (Exception e) { System.out.println(e); }
        try {
            list.stream().forEach(x -> { throw new IndexOutOfBoundsException("action"); });
        } catch (Exception e) { System.out.println(e); }
    }
}
