import java.util.*;

class TreeSetSourceSize extends ArrayList<Integer> {
    public int size() {
        System.out.println("size");
        return super.size();
    }
    public static void main(String[] args) {
        TreeSet<Integer> set = new TreeSet<>();
        TreeSetSourceSize source = new TreeSetSourceSize();
        for (int i = 0; i < 5; i++) {
            try { set.addAll(null); } catch (Exception e) { System.out.println(e); }
            source.add(i);
            System.out.println(set.addAll(source));
        }
    }
}
