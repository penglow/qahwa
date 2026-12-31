class Repeat {
    public static void main(String[] args) {
        for (int count : new int[] {0, 1, 2, 3, 7, 8, 9}) {
            StringBuilder b = new StringBuilder("!");
            b.repeat("ab", count).repeat(0x1f600, count).repeat('x', count);
            System.out.println(b + ":" + "abc".repeat(count));
        }
        StringBuilder self = new StringBuilder("abc");
        System.out.println(self.repeat(self, 5));
    }
}
