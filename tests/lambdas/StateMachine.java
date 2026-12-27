/** A tiny expression evaluator whose states are kept in an array of functions. */
class StateMachine {
    interface Step { int run(char c); }
    static final int EXPECT = 0;
    static final int DIGIT = 1;
    static final int DONE = 2;
    static final int ERROR = 3;

    static String run(String input) {
        int[] total = {0};
        int[] current = {0};
        int[] sign = {1};
        Step[] states = new Step[4];
        states[EXPECT] = c -> {
            System.out.println("expect sees " + c);
            if (c >= '0' && c <= '9') {
                current[0] = c - '0';
                return DIGIT;
            }
            if (c == '-' || c == '+') {
                sign[0] = c == '-' ? -1 : 1;
                return EXPECT;
            }
            System.out.println("bad start " + c);
            return ERROR;
        };
        states[DIGIT] = c -> {
            if (c >= '0' && c <= '9') {
                current[0] = current[0] * 10 + (c - '0');
                return DIGIT;
            }
            total[0] += sign[0] * current[0];
            System.out.println("number ends at " + c + " total " + total[0]);
            current[0] = 0;
            sign[0] = 1;
            if (c == '+') return EXPECT;
            if (c == '-') {
                sign[0] = -1;
                return EXPECT;
            }
            if (c == '=') return DONE;
            return ERROR;
        };
        states[DONE] = c -> {
            System.out.println("done ignores " + c);
            return DONE;
        };
        states[ERROR] = c -> {
            System.out.println("error at " + c);
            return ERROR;
        };
        int state = EXPECT;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            state = states[state].run(c);
        }
        return "state " + state + " total " + total[0];
    }

    public static void main(String[] args) {
        System.out.println(run("12+3-40+7="));
        System.out.println(run("-5+10="));
        System.out.println(run("4*2="));
        System.out.println(run("9="));
        System.out.println(run("="));
        Step[] table = new Step[2];
        table[0] = c -> c == 'a' ? 1 : 0;
        table[1] = c -> c == 'b' ? 0 : 1;
        String input = "aabba";
        int state = 0;
        StringBuilder path = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            state = table[state].run(input.charAt(i));
            path.append(state);
        }
        System.out.println("path " + path);
    }
}
