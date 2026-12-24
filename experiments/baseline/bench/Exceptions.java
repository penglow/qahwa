// Throwing and catching through a few calls, with finally.
public class Exceptions {
    static class Refused extends RuntimeException {
        final int code;

        Refused(int code) {
            super("refused");
            this.code = code;
        }
    }

    static int depth;

    static int descend(int level, int code) {
        depth++;
        try {
            if (level == 0) {
                if (code % 4 != 0) throw new Refused(code);
                return code;
            }
            return descend(level - 1, code) + 1;
        } finally {
            depth--;
        }
    }

    public static void main(String[] args) {
        long check = 0;
        for (int i = 0; i < 150_000; i++) {
            try {
                check += descend(4, i);
            } catch (Refused refused) {
                check = check * 3 + refused.code;
            }
        }
        System.out.println(check + " " + depth);
    }
}
