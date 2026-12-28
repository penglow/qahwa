public class LambdaClassName {
    public static void main(String[] a) {
        Runnable r = () -> {};
        System.out.println(r.getClass().getSimpleName().startsWith("LambdaClassName$$Lambda"));
    }
}
