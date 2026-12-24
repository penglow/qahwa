// JLS: 5.1.2-400, 5.1.2-410, 5.1.2-200-A
// Tests: widening sign extends, char zero extends
public class WideningSignExtend {
    public static void main(String[] args) {
        byte b = -1;
        char c = (char) b;
        int i = b;
        long l = i;
        int j = c;
        System.out.println(i);
        System.out.println(l);
        System.out.println(j);
    }
}
