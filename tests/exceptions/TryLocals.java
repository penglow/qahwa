/** JLS 16.2.15: local variables changed in try, read in catch, finally and after; definite assignment. */
class TryLocals {
    static void run(int mode) {
        int i = 1;
        long l = 2L;
        double d = 3.5;
        boolean b = true;
        String s = "start";
        int[] arr = {1, 2, 3};
        int after;
        try {
            i = 10;
            l = 20L;
            d = 40.5;
            b = false;
            s = "try";
            arr[1] = 99;
            if (mode == 1) throw new IllegalStateException("mode1");
            if (mode == 2) throw new IllegalArgumentException("mode2");
            i = 100;
            after = 5;
        } catch (IllegalStateException e) {
            System.out.println("ISE sees " + i + " " + l + " " + d + " " + b + " " + s + " " + arr[1] + " " + e.getMessage());
            i = 11;
            s = s + "-catch";
            arr = null;
            after = 6;
        } catch (RuntimeException e) {
            System.out.println("RE sees " + i + " " + l + " " + d + " " + b + " " + s + " " + arr[1] + " " + e.getMessage());
            after = 7;
        } finally {
            System.out.println("finally sees " + i + " " + l + " " + d + " " + b + " " + s + " " + (arr == null ? "null-arr" : "arr" + arr[2]));
            d = d + 1;
        }
        System.out.println("after " + i + " " + l + " " + d + " " + b + " " + s + " " + (arr == null ? "null-arr" : "arr" + arr[1]) + " " + after);
    }

    static int assignedInTry() {
        int x;
        try {
            x = 7;
        } finally {
            System.out.println("ait finally");
        }
        return x;
    }

    static int assignedInTryOrCatch(boolean fail) {
        int x;
        try {
            if (fail) throw new RuntimeException("f");
            x = 1;
        } catch (RuntimeException e) {
            x = 2;
        }
        return x;
    }

    static int assignedInTryAndCatch() {
        int x = 0;
        try {
            x = 3;
            if (x > 0) throw new RuntimeException("x");
        } catch (RuntimeException e) {
            System.out.println("x in catch " + x);
            x = 4;
        } finally {
            System.out.println("x in finally " + x);
        }
        return x;
    }

    static int changedInFinally(int start) {
        int x = start;
        try {
            x = x + 10;
            return x;
        } finally {
            x = -1;
            System.out.println("changedInFinally finally x=" + x);
        }
    }

    public static void main(String[] args) {
        run(0);
        run(1);
        run(2);
        System.out.println("ait=" + assignedInTry());
        System.out.println("fail=" + assignedInTryOrCatch(true) + " ok=" + assignedInTryOrCatch(false));
        System.out.println("both=" + assignedInTryAndCatch());
        System.out.println("changed=" + changedInFinally(5));
        int outer = 1;
        {
            int inner;
            try {
                inner = outer + 1;
                outer = inner * 2;
            } catch (RuntimeException e) {
                inner = 0;
            }
            System.out.println("inner=" + inner + " outer=" + outer);
        }
        String text = "a";
        try {
            String temp = "tmp";
            text = text + temp;
        } catch (RuntimeException e) {
            text = "bad";
        } finally {
            text = text + "!";
        }
        System.out.println("text=" + text);
        int z;
        try {
            z = 1;
        } catch (RuntimeException e) {
            z = 2;
        } finally {
            z = 3;
        }
        System.out.println("z=" + z);
        boolean flag = false;
        int[] counts = new int[2];
        try {
            try {
                flag = true;
                counts[0]++;
                throw new RuntimeException("deep");
            } finally {
                counts[1] += 10;
            }
        } catch (RuntimeException e) {
            counts[0] += 100;
        }
        System.out.println("flag=" + flag + " counts=" + counts[0] + "," + counts[1]);
    }
}
