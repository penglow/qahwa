class B54 {
    static int h = 1 / Line54.z();
}

class Line54 {
    static int z() {
        return 0;
    }

    static int t() {
        int x = (
            (
                B54.h
                > 1
            )) ? 1 : 2;
        return x;
    }

    public static void main(String[] args) {
        System.out.println(t());
    }
}
