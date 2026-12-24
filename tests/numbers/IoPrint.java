class IoPrint {
    public static void main(String[] a) {
        int k = a.length;
        IO.println(switch (k) {
            case 0 -> 'A';
            default -> 1;
        });
        IO.println(switch (k) {
            case 0 -> 65;
            default -> 1.0;
        });
        IO.println(switch (k) {
            case 1 -> 1.5;
            default -> 65;
        });
        IO.println(switch (k) {
            case 0 -> true;
            default -> false;
        });
        IO.println(k == 0 ? ' ' : 1.0f);
        IO.println(switch (k) {
            case 0 -> 16777217;
            default -> 1.0f;
        });
        IO.print(switch (k) {
            case 0 -> 'A';
            default -> 1;
        });
        IO.println();
    }
}
