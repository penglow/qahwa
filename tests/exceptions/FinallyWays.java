/** JLS 14.20.2: finally runs on every way out of try and catch. */
class FinallyWays {
    static int f(int mode) {
        try {
            System.out.println("try " + mode);
            if (mode == 1) return 11;
            if (mode == 2) throw new RuntimeException("boom");
        } catch (RuntimeException e) {
            System.out.println("catch " + e.getMessage());
            if (mode == 3) return 33;
        } finally {
            System.out.println("finally " + mode);
        }
        System.out.println("after " + mode);
        return 99;
    }
    static long fl(boolean b) {
        try {
            if (b) return 5L;
            System.out.println("fl try");
        } finally {
            System.out.println("fl fin");
        }
        return 7L;
    }
    static double fd(boolean b) {
        try {
            if (b) return 2.5;
        } catch (RuntimeException e) {
            return 1.0;
        } finally {
            System.out.println("fd fin");
        }
        return 3.5;
    }
    static String fs(int k) {
        try {
            if (k == 0) return "zero";
            if (k == 1) throw new IllegalArgumentException("one");
            return "other";
        } catch (IllegalArgumentException e) {
            System.out.println("fs catch " + e.getMessage());
            return "caught";
        } finally {
            System.out.println("fs fin " + k);
        }
    }
    static void fv(int mode) {
        try {
            if (mode == 0) return;
            System.out.println("fv try " + mode);
        } finally {
            System.out.println("fv fin " + mode);
        }
        System.out.println("fv after");
    }
    public static void main(String[] args) {
        System.out.println(f(0) + " " + f(1) + " " + f(2) + " " + f(3));
        System.out.println(fl(true) + " " + fl(false));
        System.out.println(fd(true) + " " + fd(false));
        System.out.println(fs(0) + " " + fs(1) + " " + fs(2));
        fv(0);
        fv(1);
        try {
            System.out.println("plain try");
        } finally {
            System.out.println("plain fin");
        }
        try {
            try {
                throw new IllegalStateException("thrown");
            } finally {
                System.out.println("throw fin");
            }
        } catch (IllegalStateException e) {
            System.out.println("outer caught " + e.getMessage());
        }
        for (int i = 0; i < 3; i++) {
            try {
                if (i == 1) continue;
                System.out.println("loop " + i);
                if (i == 2) break;
            } finally {
                System.out.println("loop fin " + i);
            }
        }
        outer:
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                try {
                    System.out.println("ij " + i + j);
                    if (j == 1) continue outer;
                    if (i == 1) break outer;
                } finally {
                    System.out.println("fin ij " + i + j);
                }
            }
        }
        int hits = 0;
        while (hits < 3) {
            hits++;
            try {
                if (hits == 1) continue;
                if (hits == 2) break;
                System.out.println("while body " + hits);
            } finally {
                System.out.println("while fin " + hits);
            }
        }
        System.out.println("hits=" + hits);
    }
}
