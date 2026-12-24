// JLS: 15.17.1-300-A, 15.17.1-300-C, 15.17.2-300-C, 15.18.2-500-B, 15.18.2-500-C, 15.18.2-500-E, 15.18.2-500-F
// Tests: infinities, NaN and signed zeros through + - * /.
public class FloatSpecialArithmetic {
    public static void main(String[] args) {
        double inf = 1 / 0.0, z = 0.0, nz = -0.0;
        System.out.println(inf * z);
        System.out.println(inf / inf);
        System.out.println(inf - inf);
        System.out.println(inf + inf);
        System.out.println(z + nz);
        System.out.println(nz + nz);
        System.out.println((0.0 / 0) * 2);
    }
}
