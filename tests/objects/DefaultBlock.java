class DefaultBlock {
    static int x;
    int y = 1;

    default {
        y += 4;
    }

    static default {
        x = 5;
    }

    default static {
        x *= 2;
    }

    public static void main(String[] args) {
        System.out.println(x + " " + new DefaultBlock().y);
    }
}
