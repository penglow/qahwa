class BadConstLocalRead {
    public static void main(String[] a) {
        switch (a.length) {
            case 1:
                final int x = 5;
                break;
            case 0:
                int y = x;
                System.out.println(y);
        }
    }
}
