/** The names of inner classes in a stack trace. */
class Traces {
    int zero;
    class In {
        int v = 1 / zero;
    }
    Object go() {
        class Loc {
            Object make() {
                return new Object() {
                    Object o = new In();
                };
            }
        }
        return new Loc().make();
    }
    public static void main(String[] args) {
        new Traces().go();
    }
}
