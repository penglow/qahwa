public class ClassLiteralInit {
    static class A {
        static { System.out.println("A init"); }
    }
    static class B {
        static { System.out.println("B init"); }
        static int x = 1;
    }
    public static void main(String[] args) {
        System.out.println("start");
        Class<?> a = A.class;
        System.out.println("literal A");
        Class<?> b = B.class;
        System.out.println("literal B");
        System.out.println(A.class == a);
        System.out.println(B.class == b);
        int[][] arr = new int[1][1];
        System.out.println(arr.getClass() == int[][].class);
        System.out.println(A.class.getName());
        System.out.println("done");
    }
}
