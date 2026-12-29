import java.util.stream.*;

class SmallGeneratedArray {
    public static void main(String[] args) {
        for (int n = 0; n <= 4; n++) {
            for (int k = 0; k <= 4; k++) {
                int length = k;
                try {
                    System.out.println(IntStream.range(0, n).boxed().filter(x -> true).toArray(i -> new Integer[length]).length);
                } catch (Exception e) { System.out.println(e); }
            }
        }
    }
}
