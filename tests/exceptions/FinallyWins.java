/** JLS 14.20.2, 14.17: an abrupt end of finally replaces the earlier return or exception. */
class FinallyWins {
    static int ret() {
        try {
            System.out.println("ret try");
            return 1;
        } finally {
            System.out.println("ret fin");
            return 2;
        }
    }
    static int fromCatch() {
        try {
            throw new IllegalStateException("x");
        } catch (IllegalStateException e) {
            System.out.println("catch");
            return 3;
        } finally {
            System.out.println("fin");
            return 4;
        }
    }
    static int swallowThrow() {
        try {
            throw new IllegalStateException("swallowed");
        } finally {
            System.out.println("swallow fin");
            return 5;
        }
    }
    static int throwFromFinally() {
        try {
            System.out.println("throwFromFinally try");
            return 6;
        } finally {
            System.out.println("throwFromFinally fin");
            throw new IllegalArgumentException("from finally");
        }
    }
    static int replaceThrow() {
        try {
            throw new IllegalStateException("original");
        } finally {
            throw new IllegalArgumentException("replacement");
        }
    }
    static void throwCatchFinally() {
        try {
            throw new RuntimeException("one");
        } catch (RuntimeException e) {
            System.out.println("in catch " + e.getMessage());
            throw new IllegalStateException("two");
        } finally {
            System.out.println("in finally");
        }
    }
    static int loopRet() {
        for (int i = 0; i < 3; i++) {
            try {
                System.out.println("lr " + i);
                if (i == 1) return 10;
            } finally {
                System.out.println("lr fin " + i);
                if (i == 1) return 20;
            }
        }
        return 30;
    }
    public static void main(String[] args) {
        System.out.println("ret=" + ret());
        System.out.println("fromCatch=" + fromCatch());
        System.out.println("swallowThrow=" + swallowThrow());
        try {
            System.out.println("throwFromFinally=" + throwFromFinally());
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
        try {
            System.out.println("replaceThrow=" + replaceThrow());
        } catch (IllegalArgumentException e) {
            System.out.println("replaced " + e.getMessage());
        }
        try {
            throwCatchFinally();
        } catch (IllegalStateException e) {
            System.out.println("outer " + e.getMessage());
        }
        int count = 0;
        out:
        for (int i = 0; i < 3; i++) {
            count++;
            try {
                System.out.println("break try " + i);
                break out;
            } finally {
                System.out.println("break fin " + i);
                break out;
            }
        }
        System.out.println("count=" + count);
        int k = 0;
        for (int i = 0; i < 3; i++) {
            k++;
            try {
                System.out.println("fall " + i);
            } finally {
                System.out.println("fall fin " + i);
                if (i == 1) break;
            }
        }
        System.out.println("k=" + k);
        for (int i = 0; i < 3; i++) {
            try {
                System.out.println("cont try " + i);
                if (i == 0) continue;
                System.out.println("cont body " + i);
            } finally {
                System.out.println("cont fin " + i);
                if (i == 0) continue;
            }
            System.out.println("cont after " + i);
        }
        outer:
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                try {
                    System.out.println("nested " + i + j);
                    if (j == 0) break;
                } finally {
                    System.out.println("nested fin " + i + j);
                    if (i == 0) continue outer;
                }
            }
            System.out.println("outer end " + i);
        }
        System.out.println("loopret=" + loopRet());
    }
}
