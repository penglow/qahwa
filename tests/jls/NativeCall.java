/** JLS 12.3.3-130, 15.12.4.5-140: a native method without an implementation throws UnsatisfiedLinkError. */
class NativeCall {
    native static int missing();

    // jls: 12.3.3-130#1
    static void declaredNativeNoImplementation() {
        try {
            missing();
        } catch (UnsatisfiedLinkError e) {
            System.out.println("native declaration " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.12.4.5-140
    static void nativeLinkFails() {
        try {
            missing();
        } catch (UnsatisfiedLinkError e) {
            System.out.println("native link " + e.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        declaredNativeNoImplementation();
        nativeLinkFails();
    }
}
