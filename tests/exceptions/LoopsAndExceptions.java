/** JLS 11.3, 14.20: exceptions thrown and caught one thousand times in loops with counters. */
class LoopsAndExceptions {
    static class Flow extends Exception {
        final int code;
        Flow(int code) { super("flow" + code); this.code = code; }
    }
    static int caught = 0;
    static int finallyCount = 0;
    static int normal = 0;
    static int checksum = 0;

    static void breakByException(int limit) throws Flow {
        for (int i = 0; i < limit; i++) {
            if (i == 7) throw new Flow(i);
        }
    }

    static int loopReturn(int k) {
        try {
            if (k % 2 == 0) return 1;
            throw new IllegalStateException("odd");
        } catch (IllegalStateException e) {
            return 2;
        } finally {
            finallyCount++;
        }
    }

    public static void main(String[] args) {
        // 1000 exceptions in a for loop
        for (int i = 0; i < 1000; i++) {
            try {
                throw new Flow(i);
            } catch (Flow f) {
                caught++;
                checksum += f.code % 10;
            } finally {
                finallyCount++;
            }
        }
        System.out.println("for caught=" + caught + " finally=" + finallyCount + " checksum=" + checksum);
        // 1000 iterations in a while loop, some normal and some throwing
        int c2 = 0, n2 = 0, fin2 = 0;
        int i = 0;
        while (i < 1000) {
            try {
                if (i % 5 != 0) throw new IllegalStateException("w" + (i % 5));
                n2 += 100;
            } catch (RuntimeException e) {
                c2++;
            } finally {
                fin2++;
            }
            i++;
        }
        System.out.println("while c2=" + c2 + " n2=" + n2 + " fin2=" + fin2);
        // exception leaving a nested loop, 1000 times
        int breaks = 0;
        int outerRuns = 0;
        for (int round = 0; round < 1000; round++) {
            outerRuns++;
            try {
                inner:
                for (int a = 0; a < 10; a++) {
                    for (int b = 0; b < 10; b++) {
                        if (a == 3 && b == 4) throw new Flow(a * 10 + b);
                        if (b == 9) continue inner;
                    }
                }
            } catch (Flow f) {
                if (f.code == 34) breaks++;
            }
        }
        System.out.println("breaks=" + breaks + " outerRuns=" + outerRuns);
        int viaThrow = 0;
        for (int r = 0; r < 1000; r++) {
            try {
                breakByException(100);
            } catch (Flow f) {
                viaThrow++;
            }
        }
        System.out.println("viaThrow=" + viaThrow);
        // checked exception thrown 1000 times from inside the loop, caught by different types
        int aCount = 0, bCount = 0;
        for (int k = 0; k < 1000; k++) {
            try {
                if (k % 2 == 0) throw new Flow(k);
                throw new java.io.IOException("io" + k);
            } catch (Flow f) {
                aCount++;
            } catch (java.io.IOException e) {
                bCount++;
            }
        }
        System.out.println("multi a=" + aCount + " b=" + bCount);
        // nested try in loop with return through finally 1000 times
        int total = 0;
        for (int k = 0; k < 1000; k++) {
            total += loopReturn(k);
        }
        System.out.println("total=" + total);
        // exception checked in catch and rethrown once per loop
        int rethrown = 0;
        for (int k = 0; k < 1000; k++) {
            try {
                try {
                    throw new Flow(k);
                } catch (Flow f) {
                    if (f.code >= 0) throw f;
                }
            } catch (Flow f) {
                rethrown++;
            }
        }
        System.out.println("rethrown=" + rethrown + " finallyTotal=" + finallyCount);
        System.out.println("done");
    }
}
