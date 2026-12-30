import java.util.ArrayList;
import java.util.List;

public class CrashStateMachine {
    enum State {
        NEW("new"),
        RUNNING("running"),
        PAUSED("paused"),
        DONE("done");

        final String label;

        State(String label) {
            this.label = label;
        }

        boolean active() {
            return this == RUNNING || this == PAUSED;
        }
    }

    sealed interface Event permits Start, Pause, Resume, Finish {
    }

    record Start(String actor) implements Event {
        Start {
            if (actor == null || actor.isBlank()) {
                throw new IllegalArgumentException("actor required");
            }
        }
    }

    record Pause(String reason) implements Event {
    }

    record Resume(String reason) implements Event {
    }

    record Finish(int exitCode) implements Event {
    }

    record Transition(int step, State from, State to, Event event) {
        String render() {
            return String.format("%2d. %-8s -> %-8s by %s", step, from.label, to.label, event);
        }
    }

    static State transition(State state, Event event) {
        return switch (event) {
            case Start s when state == State.NEW -> State.RUNNING;
            case Pause p when state == State.RUNNING -> State.PAUSED;
            case Resume r when state == State.PAUSED -> State.RUNNING;
            case Finish f when state == State.RUNNING -> State.DONE;
            case Start s -> throw new IllegalStateException("cannot start while " + state.label);
            case Pause p -> throw new IllegalStateException("cannot pause while " + state.label);
            case Resume r -> throw new IllegalStateException("cannot resume while " + state.label);
            case Finish f -> throw new IllegalStateException("cannot finish while " + state.label);
        };
    }

    static String describeEvent(Event event) {
        return switch (event) {
            case Start(var actor) -> "start by " + actor;
            case Pause(var reason) -> reason.isBlank() ? "pause" : "pause: " + reason;
            case Resume(var reason) -> reason.isBlank() ? "resume" : "resume: " + reason;
            case Finish(var code) -> "finish with code " + code;
        };
    }

    public static void main(String[] args) {
        State state = State.NEW;
        List<Transition> history = new ArrayList<>();
        List<Event> events = List.of(
                new Start("scheduler"),
                new Pause("waiting for input"),
                new Resume("input ready"),
                new Finish(0),
                new Resume("should fail"));
        System.out.println("states: " + List.of(State.values()));
        int step = 1;
        for (Event event : events) {
            System.out.println("event " + step + ": " + describeEvent(event) + " while " + state.label);
            State next = transition(state, event);
            history.add(new Transition(step, state, next, event));
            state = next;
            step++;
        }
        System.out.println("history:");
        for (Transition transition : history) {
            System.out.println("  " + transition.render());
        }
        System.out.println("final state: " + state);
    }
}
