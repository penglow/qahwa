class NullFieldRead {
    NullFieldRead next;
    int value;

    public static void main(String[] args) {
        NullFieldRead x = new NullFieldRead();
        System.out.println(x.next);
        System.out.println(x.next.value);
    }
}
