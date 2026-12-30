import java.util.*;
class MergeTrace {
    public static void main(String[] args) {
        Integer[] a = new Integer[64];
        for (int i = 0; i < a.length; i++) a[i] = (i * 37) % 64;
        int[] calls = {0};
        try {
            Arrays.sort(a, (x, y) -> {
                calls[0]++;
                if (calls[0] > 100) throw new IllegalStateException("cmp");
                return Integer.compare(x, y);
            });
        } catch (RuntimeException e) {
            for (StackTraceElement x : e.getStackTrace()) {
                System.out.println(x.getClassName() + "." + x.getMethodName());
            }
        }
    }
}
