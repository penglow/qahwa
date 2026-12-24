class BadLongUshrCase {
    public static void main(String[] a) {
        switch (1) {
            case (int) (4L >>> 2L):
                break;
        }
    }
}
