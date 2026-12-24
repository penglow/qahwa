// JLS: 14.5-170#1
// Tests: else belongs to the nearest if.
class DanglingElse {
    public static void main(String[] args) {
        for (int i = 0; i < 3; i++)
            if (i > 0)
                if (i > 1) System.out.println(2);
                else System.out.println(1);
    }
}
