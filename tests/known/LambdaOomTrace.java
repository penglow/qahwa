class LambdaOomTrace {
    public static void main(String[] args) {
        try {
            Runnable r = () -> { int[] a = new int[Integer.MAX_VALUE]; };
            r.run();
        } catch (OutOfMemoryError e) {
            StackTraceElement[] st = e.getStackTrace();
            System.out.println(st.length);
            System.out.println(st[0].getMethodName());
            System.out.println(st[1].getMethodName());
        }
    }
}
