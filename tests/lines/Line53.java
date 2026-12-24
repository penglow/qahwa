class B53 {
    static int h = 1 / Line53.z();
}

class Line53 {
    static int z() {
        return 0;
    }

    static int t(int k) {
        int x = k > 0 ? (
            B53.h
        ) : 2;
        return x;
    }

    public static void main(String[] args) {
        System.out.println(t(1));
    }
}
