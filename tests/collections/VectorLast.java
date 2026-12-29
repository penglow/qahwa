import java.util.*;

class VectorLast {
    public static void main(String[] args) {
        for (int n = 1; n <= 5; n++) {
            for (int i = 0; i < n; i++) {
                Vector<Integer> v = new Vector<>();
                for (int j = 0; j < n; j++) v.add(j);
                int at = i;
                try {
                    v.iterator().forEachRemaining(x -> {
                        System.out.println(x);
                        if (x == at) v.remove(v.size() - 1);
                    });
                } catch (Exception e) { System.out.println(e); }
            }
        }
    }
}
