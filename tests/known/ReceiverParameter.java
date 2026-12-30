class ReceiverParameter {
    int f(ReceiverParameter this) {
        return 1;
    }
    public static void main(String[] args) {
        System.out.println(new ReceiverParameter().f());
    }
}
