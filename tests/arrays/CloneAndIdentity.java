class CloneAndIdentity {
    public static void main(String[] args) {
        int[] a = { 1, 2, 3 };
        int[] b = a.clone();
        b[0] = 9;
        System.out.println(a[0] + " " + b[0] + " " + b.length + " " + (a == b) + " " + a.equals(b) + " " + a.equals(a));
        int[][] deep = { { 1 }, { 2 } };
        int[][] copy = deep.clone();
        System.out.println((copy == deep) + " " + (copy[0] == deep[0]));
        Object o = a;
        System.out.println(o == a);
        String[] s = { "q" };
        Object[] t = s.clone();
        System.out.println(t.getClass() == s.getClass());
    }
}
