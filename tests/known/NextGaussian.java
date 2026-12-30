import java.util.*;
class NextGaussian {
    public static void main(String[] args) {
        Random r = new Random(1);
        System.out.println(r.nextGaussian(0, 1));
        System.out.println(new Random(2).nextGaussian());
    }
}
