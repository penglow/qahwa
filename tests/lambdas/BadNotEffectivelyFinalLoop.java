class BadNotEffectivelyFinalLoop {
    public static void main(String[] args) {
        Runnable[] all = new Runnable[3];
        for (int i = 0; i < 3; i++) {
            all[i] = () -> System.out.println(i);
        }
    }
}
