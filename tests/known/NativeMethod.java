class NativeMethod {
    static native void n();
    public static void main(String[] args) {
        try {
            n();
        } catch (UnsatisfiedLinkError e) {
            System.out.println(e.getClass().getName());
        }
    }
}
