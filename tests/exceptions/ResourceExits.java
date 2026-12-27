/** JLS 14.20.3: return, break and continue out of try-with-resources close resources first. */
class ResourceExits {
    static class Res implements AutoCloseable {
        final String name;
        Res(String name) {
            this.name = name;
            System.out.println("open " + name);
        }
        public void close() {
            System.out.println("close " + name);
        }
    }
    static int ret(int v) {
        try (Res r = new Res("ret" + v)) {
            System.out.println("ret body " + v);
            if (v > 0) return v * 10;
        }
        System.out.println("ret fall " + v);
        return -1;
    }
    static int retFinally(int v) {
        try (Res r = new Res("rf" + v)) {
            System.out.println("rf body " + v);
            return v;
        } finally {
            System.out.println("rf finally " + v);
        }
    }
    static int retWithNested(int v) {
        try (Res a = new Res("n-outer"); Res b = new Res("n-inner")) {
            return v + 1;
        }
    }
    static int retOverridesAnyChange() {
        int x = 1;
        try (Res r = new Res("rv")) {
            return x;
        } finally {
            x = 99;
            System.out.println("rv finally x=" + x);
        }
    }
    static String returnString() {
        StringBuilder sb = new StringBuilder("a");
        try (Res r = new Res("rs")) {
            return sb.toString();
        } finally {
            sb.append("b");
            System.out.println("rs finally " + sb);
        }
    }
    public static void main(String[] args) {
        System.out.println("ret0=" + ret(0));
        System.out.println("ret3=" + ret(3));
        System.out.println("rf0=" + retFinally(0));
        System.out.println("rf4=" + retFinally(4));
        System.out.println("rn=" + retWithNested(5));
        System.out.println("rv=" + retOverridesAnyChange());
        System.out.println("rs=" + returnString());
        for (int i = 0; i < 3; i++) {
            try (Res r = new Res("loop" + i)) {
                System.out.println("loop body " + i);
                if (i == 1) continue;
                if (i == 2) break;
            }
            System.out.println("loop after " + i);
        }
        outer:
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                try (Res r = new Res("ij " + i + j)) {
                    System.out.println("ij body " + i + j);
                    if (j == 1) continue outer;
                    if (i == 1) break outer;
                }
            }
            System.out.println("outer after " + i);
        }
        System.out.println("end");
    }
}
