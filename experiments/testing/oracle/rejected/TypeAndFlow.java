class TypeAndFlow {
    static int type() {
        int x = "text";
        return x;
    }

    static int flow() {
        int y;
        return y;
    }

    static int missing(boolean b) {
        if (b) return 1;
    }

    static void unreachable() {
        return;
        int z = 1;
    }
}

class Second {
    static int flow() {
        final int k = 1;
        k = 2;
        return undefined;
    }
}

class Third {
    int alone() {
        int q;
        return q;
    }
    void checked() {
        throw new Exception();
    }
}
