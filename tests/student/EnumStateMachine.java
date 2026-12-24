// Uses: enums, switch, state machine
import java.util.*;
public class EnumStateMachine {
    enum State { IDLE, RUNNING, DONE }
    static State next(State s, char c) {
        switch (s) {
            case IDLE:
                return c == 's' ? State.RUNNING : State.IDLE;
            case RUNNING:
                if (c == 'q') return State.DONE;
                return c == 'p' ? State.IDLE : State.RUNNING;
            default:
                return State.DONE;
        }
    }
    public static void main(String[] args) {
        State s = State.IDLE;
        int[] visits = new int[State.values().length];
        for (char c : "xxsaapbsqzz".toCharArray()) {
            s = next(s, c);
            visits[s.ordinal()]++;
            System.out.println(c + " -> " + s.name());
        }
        System.out.println(Arrays.toString(visits));
    }
}
