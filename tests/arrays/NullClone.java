// The message about the clone of an array names the array type as the JVM writes it.
class NullClone {
    static NullClone[][] all = new NullClone[2][];

    static int deep(int n) {
        return n == 0 ? all[1].clone().length : 0;
    }

    public static void main(String[] args) {
        int[] a = {1, 2};
        System.out.println(a.clone()[1] + deep(1));
        String[] names = new String[1];
        System.out.println(names.clone()[0] == null);
        System.out.println(all.clone()[0].length);
    }
}
