class SbCapacity {
    public static void main(String[] args) {
        StringBuilder b = new StringBuilder(1);
        b.append("0");
        System.out.println(b.capacity());
        b.append('\u0100');
        System.out.println(b.capacity());
    }
}
