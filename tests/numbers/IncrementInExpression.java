// JLS: 15.15.1-200#2, 15.15.1-200#5, 15.14.2-200#5, 15.26-400#1
// Tests: side effects in operands happen in order
public class IncrementInExpression {
    public static void main(String[] args) {
        int i = 0;
        System.out.println(i++ + ++i * i++);
        System.out.println(i);
        i = i++;
        System.out.println(i);
        int a, b;
        a = b = i += 2;
        System.out.println(a + b);
    }
}
