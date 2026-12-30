// needs EnumMap, EnumSet and class literals
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class TaskPriorityBoard {
    enum Priority {
        LOW(1, "low", 10),
        MEDIUM(2, "medium", 20),
        HIGH(3, "high", 35),
        CRITICAL(4, "critical", 50);

        final int rank;
        final String label;
        final int costPerHour;

        Priority(int rank, String label, int costPerHour) {
            this.rank = rank;
            this.label = label;
            this.costPerHour = costPerHour;
        }

        boolean urgent() {
            return rank >= 3;
        }

        int costFor(int minutes) {
            return costPerHour * minutes / 60;
        }
    }

    enum Status {
        TODO, DOING, DONE
    }

    record Task(String id, String title, Priority priority, int minutes, Status status) {
        Task {
            if (id == null || id.length() < 2) {
                throw new IllegalArgumentException("bad id " + id);
            }
            if (minutes <= 0) {
                throw new IllegalArgumentException("minutes must be positive");
            }
        }

        Task withStatus(Status next) {
            return new Task(id, title, priority, minutes, next);
        }

        Task withPriority(Priority next) {
            return new Task(id, title, next, minutes, status);
        }
    }

    sealed interface Action permits AddTask, StartTask, Promote, Complete {
    }

    record AddTask(Task task) implements Action {
    }

    record StartTask(String id) implements Action {
    }

    record Promote(String id) implements Action {
    }

    record Complete(String id) implements Action {
    }

    static class Board {
        final EnumMap<Priority, ArrayDeque<Task>> lanes = new EnumMap<>(Priority.class);
        final Map<String, Task> tasks = new LinkedHashMap<>();
        final EnumSet<Priority> active = EnumSet.allOf(Priority.class);
        int moves;

        Board() {
            for (Priority priority : Priority.values()) {
                lanes.put(priority, new ArrayDeque<>());
            }
        }

        String apply(Action action) {
            moves++;
            return switch (action) {
                case AddTask(Task(var id, var title, var priority, var minutes, var status)) -> {
                    if (tasks.containsKey(id)) {
                        yield "duplicate task " + id;
                    }
                    Task task = new Task(id, title, priority, minutes, status);
                    tasks.put(id, task);
                    lanes.get(priority).addLast(task);
                    yield "added " + id + " [" + priority.label + "] " + title;
                }
                case StartTask(var id) -> {
                    Task task = tasks.get(id);
                    if (task == null) {
                        yield "unknown task " + id;
                    }
                    if (task.status() == Status.DONE) {
                        yield "already done: " + id;
                    }
                    Task next = task.withStatus(Status.DOING);
                    tasks.put(id, next);
                    lanes.get(next.priority()).remove(task);
                    yield "started " + id + " (" + next.priority().label + ")";
                }
                case Promote(var id) -> {
                    Task task = tasks.get(id);
                    if (task == null) {
                        yield "unknown task " + id;
                    }
                    Priority current = task.priority();
                    Priority[] values = Priority.values();
                    if (current.ordinal() == values.length - 1) {
                        yield "already highest: " + id;
                    }
                    Priority raised = values[current.ordinal() + 1];
                    Task next = task.withPriority(raised);
                    tasks.put(id, next);
                    lanes.get(current).remove(task);
                    lanes.get(raised).addLast(next);
                    yield "promoted " + id + " " + current + " -> " + raised;
                }
                case Complete(var id) -> {
                    Task task = tasks.get(id);
                    if (task == null) {
                        yield "unknown task " + id;
                    }
                    Task next = task.withStatus(Status.DONE);
                    tasks.put(id, next);
                    lanes.get(next.priority()).remove(task);
                    yield "completed " + id + " in " + next.minutes() + "m";
                }
            };
        }

        Optional<Task> popNext() {
            Priority[] order = Priority.values();
            for (int i = order.length - 1; i >= 0; i--) {
                Priority priority = order[i];
                if (!active.contains(priority)) {
                    continue;
                }
                Task task = lanes.get(priority).pollFirst();
                if (task != null) {
                    return Optional.of(task);
                }
            }
            return Optional.empty();
        }
    }

    public static void main(String[] args) {
        Board board = new Board();
        List<Action> actions = new ArrayList<>(List.of(
                new AddTask(new Task("T1", "write notes", Priority.LOW, 30, Status.TODO)),
                new AddTask(new Task("T2", "fix login", Priority.HIGH, 90, Status.TODO)),
                new AddTask(new Task("T3", "rotate keys", Priority.CRITICAL, 45, Status.TODO)),
                new AddTask(new Task("T4", "review page", Priority.MEDIUM, 20, Status.TODO)),
                new AddTask(new Task("T5", "patch build", Priority.HIGH, 60, Status.TODO)),
                new StartTask("T2"),
                new Promote("T1"),
                new AddTask(new Task("T2", "duplicate", Priority.LOW, 10, Status.TODO)),
                new Complete("T3"),
                new StartTask("T4"),
                new Promote("T5"),
                new Complete("T1"),
                new AddTask(new Task("T6", "send report", Priority.MEDIUM, 25, Status.TODO))));
        try {
            actions.add(new AddTask(new Task("TX", "bad minutes", Priority.LOW, 0, Status.TODO)));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected task: " + e.getMessage());
        }

        System.out.println("board types: " + Task.class.getSimpleName() + ", " + Action.class.getSimpleName()
                + ", priority class " + Priority.class.getName());
        for (Action action : actions) {
            System.out.println("  " + board.apply(action));
        }

        System.out.println("active lanes: " + board.active);
        System.out.println("disabled lanes: " + EnumSet.complementOf(board.active));
        System.out.println();
        System.out.println("queue snapshot:");
        for (Priority priority : Priority.values()) {
            System.out.printf("  %-8s %s%n", priority, board.lanes.get(priority).stream()
                    .map(t -> t.id() + ":" + t.status()).collect(Collectors.joining(", ")));
        }

        System.out.println();
        System.out.println("next tasks taken:");
        Optional<Task> next;
        while ((next = board.popNext()).isPresent()) {
            Task task = next.get();
            System.out.println("  ran " + task.id() + " " + task.title() + " [" + task.priority().label + "] "
                    + task.minutes() + "m cost " + task.priority().costFor(task.minutes()));
        }
        System.out.println("no more tasks: " + board.popNext().isEmpty());

        EnumMap<Priority, Integer> minutesByPriority = new EnumMap<>(Priority.class);
        EnumMap<Status, Long> statusCounts = new EnumMap<>(Status.class);
        for (Priority priority : Priority.values()) {
            minutesByPriority.put(priority, 0);
        }
        for (Task task : board.tasks.values()) {
            minutesByPriority.merge(task.priority(), task.minutes(), Integer::sum);
            statusCounts.merge(task.status(), 1L, Long::sum);
        }
        System.out.println("minutes by priority: " + minutesByPriority);
        System.out.println("status counts: " + statusCounts);
        System.out.println("total task cost: "
                + board.tasks.values().stream().mapToInt(t -> t.priority().costFor(t.minutes())).sum());
        System.out.println("urgent open tasks: " + board.tasks.values().stream()
                .filter(t -> t.priority().urgent() && t.status() != Status.DONE)
                .sorted(Comparator.comparing(Task::id))
                .map(Task::id)
                .collect(Collectors.toList()));
        System.out.println("valueOf: " + Priority.valueOf("HIGH").compareTo(Priority.MEDIUM)
                + " ordinal " + Priority.CRITICAL.ordinal());
        System.out.println("class checks: " + (Task.class.getSimpleName().equals("Task"))
                + " " + (new AddTask(new Task("Z1", "z", Priority.LOW, 5, Status.TODO)).getClass() == AddTask.class));
    }
}
