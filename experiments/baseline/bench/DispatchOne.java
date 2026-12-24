// Virtual and interface calls that always reach the same method.
public class DispatchOne {
    interface Step {
        int apply(int x);
    }

    static class Base {
        int next(int x) {
            return x + 1;
        }
    }

    static class Add extends Base implements Step {
        int amount = 3;

        @Override
        int next(int x) {
            return x + amount;
        }

        @Override
        public int apply(int x) {
            return x ^ amount;
        }
    }

    public static void main(String[] args) {
        Base base = new Add();
        Step step = new Add();
        int x = 1;
        for (int i = 0; i < 100_000_000; i++) {
            x = base.next(x);
            x = step.apply(x);
        }
        System.out.println(x);
    }
}
