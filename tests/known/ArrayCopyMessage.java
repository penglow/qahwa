class ArrayCopyMessage {
    public static void main(String[] args) {
        Object[] a = new String[2];
        Object[] b = new Integer[2];
        a[0] = "x";
        try {
            System.arraycopy(a, 0, b, 0, 1);
        } catch (ArrayStoreException e) {
            System.out.println(e.getMessage());
        }
    }
}
