/** JLS 10.3, 15.10.2: an array too large for the virtual machine throws OutOfMemoryError. */
class HugeArray {
    public static void main(String[] args) {
        try {
            int[] a = new int[Integer.MAX_VALUE];
            System.out.println("made " + a.length);
        } catch (OutOfMemoryError e) {
            System.out.println("caught " + e.getClass().getName());
            System.out.println("msg=" + e.getMessage());
            System.out.println("str=" + e);
        }
        try {
            long[][] b = new long[Integer.MAX_VALUE][];
            System.out.println("made " + b.length);
        } catch (OutOfMemoryError e) {
            System.out.println("caught2 " + e.getClass().getName() + " msg=" + e.getMessage());
        }
        try {
            byte[] c = new byte[Integer.MAX_VALUE];
            System.out.println("made " + c.length);
        } catch (OutOfMemoryError e) {
            System.out.println("caught3 " + e.getClass().getName() + " msg=" + e.getMessage());
        }
        System.out.println("done");
    }
}
