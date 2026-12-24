// JLS: 15.20.1-130, 15.21.1-120
// Tests: mixed comparisons happen in the promoted type
public class MixedComparisonRounds {
    public static void main(String[] args) {
        int i = 16777217;
        long l = 9007199254740993L;
        float f = 16777216f;
        double d = 9007199254740992.0;
        System.out.println(i == f);
        System.out.println(i > f);
        System.out.println(l == d);
        System.out.println('a' == 97.0);
    }
}
