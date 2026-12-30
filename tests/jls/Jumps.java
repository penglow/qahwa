/** JLS 14.15, 14.16, 14.17, 15.6.400: break, continue, return and other abrupt statements. */
class Jumps {
    static int boomInt() { throw new IllegalStateException("boom"); }

    static void early(boolean stop) {
        if (stop) return;
        System.out.println("not printed");
    }

    static int returnBoom() { return boomInt(); }

    static int computed() {
        System.out.println("computing");
        return 7;
    }

    // jls: 14.15-500
    static void unlabeledBreakAbrupt() {
        int i = 0;
        while (i < 3) {
            System.out.print("iter" + i + " ");
            if (i == 1) break;
            i++;
        }
        System.out.println("after=" + i);
    }

    // jls: 14.15-510
    static void labeledBreakAbrupt() {
        StringBuilder s = new StringBuilder();
        outer:
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                s.append(i).append(j).append(" ");
                if (j == 1) break outer;
            }
            s.append("never ");
        }
        System.out.println(s + "done");
    }

    // jls: 14.16-500
    static void unlabeledContinueAbrupt() {
        int sum = 0;
        for (int i = 0; i < 4; i++) {
            if (i % 2 == 0) continue;
            sum += i;
        }
        System.out.println("sum=" + sum);
    }

    // jls: 14.16-510
    static void labeledContinueAbrupt() {
        int total = 0;
        outer:
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                total++;
                if (j == 1) continue outer;
            }
            total += 100;
        }
        System.out.println("total=" + total);
    }

    // jls: 14.17-400
    static void returnWithoutValueAbrupt() {
        early(true);
        System.out.println("returned");
    }

    // jls: 14.17-410#2
    static void returnExpressionAbrupt() {
        int x = -1;
        try {
            x = returnBoom();
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage() + " x=" + x);
        }
    }

    // jls: 14.17-410#3
    static void returnValueCompletes() {
        int v = computed();
        System.out.println("got " + v);
    }

    // jls: 15.6-400#2
    static void nonExceptionAbruptStatements() {
        int count = 0;
        for (int i = 0; i < 3; i++) {
            if (i == 1) continue;
            if (i == 2) break;
            count++;
        }
        System.out.println("count=" + count);
    }

    public static void main(String[] args) {
        unlabeledBreakAbrupt();
        labeledBreakAbrupt();
        unlabeledContinueAbrupt();
        labeledContinueAbrupt();
        returnWithoutValueAbrupt();
        returnExpressionAbrupt();
        returnValueCompletes();
        nonExceptionAbruptStatements();
    }
}
