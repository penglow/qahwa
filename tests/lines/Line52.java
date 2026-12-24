class B52 {
    static int h = 1 / Line52.z();
}

class Line52 {
    static int z() {
        return 0;
    }

    static int t() {
        int x = (
            B52.h
            > 1) ? 1 : 2;
        return x;
    }

    public static void main(String[] args) {
        System.out.println(t());
    }
}
