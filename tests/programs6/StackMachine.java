import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StackMachine {
    sealed interface Instr permits Push, Pop, Add, Sub, Mul, Dup, Swap, Store, Load, Print {
    }

    record Push(int value) implements Instr {
    }

    record Pop() implements Instr {
    }

    record Add() implements Instr {
    }

    record Sub() implements Instr {
    }

    record Mul() implements Instr {
    }

    record Dup() implements Instr {
    }

    record Swap() implements Instr {
    }

    record Store(String name) implements Instr {
    }

    record Load(String name) implements Instr {
    }

    record Print() implements Instr {
    }

    record Trace(int step, String instruction, int depth, String top) {
    }

    static class Machine {
        private final ArrayDeque<Integer> stack = new ArrayDeque<>();
        private final Map<String, Integer> vars = new LinkedHashMap<>();
        private final StringBuilder output = new StringBuilder();
        private int steps;

        private int pop(String instruction) {
            if (stack.isEmpty()) {
                throw new IllegalStateException("stack underflow at step " + steps + " in " + instruction);
            }
            return stack.pop();
        }

        String run(List<Instr> program) {
            List<Trace> traces = new ArrayList<>();
            for (Instr instr : program) {
                steps++;
                String result = switch (instr) {
                    case Push(var value) -> {
                        stack.push(value);
                        yield "push " + value;
                    }
                    case Pop p -> {
                        int discarded = pop("pop");
                        yield "pop " + discarded;
                    }
                    case Add a -> {
                        int right = pop("add");
                        int left = pop("add");
                        stack.push(left + right);
                        yield "add " + left + "+" + right;
                    }
                    case Sub s -> {
                        int right = pop("sub");
                        int left = pop("sub");
                        stack.push(left - right);
                        yield "sub " + left + "-" + right;
                    }
                    case Mul m -> {
                        int right = pop("mul");
                        int left = pop("mul");
                        stack.push(left * right);
                        yield "mul " + left + "*" + right;
                    }
                    case Dup d -> {
                        int top = pop("dup");
                        stack.push(top);
                        stack.push(top);
                        yield "dup " + top;
                    }
                    case Swap sw -> {
                        int first = pop("swap");
                        int second = pop("swap");
                        stack.push(first);
                        stack.push(second);
                        yield "swap " + first + " " + second;
                    }
                    case Store(var name) -> {
                        int value = pop("store");
                        vars.put(name, value);
                        yield "store " + name + "=" + value;
                    }
                    case Load(var name) -> {
                        Integer value = vars.get(name);
                        if (value == null) {
                            throw new IllegalStateException("unknown variable " + name);
                        }
                        stack.push(value);
                        yield "load " + name + "=" + value;
                    }
                    case Print p -> {
                        Integer top = stack.peek();
                        if (top == null) {
                            throw new IllegalStateException("nothing to print");
                        }
                        output.append(top).append('\n');
                        yield "print " + top;
                    }
                };
                String top = stack.isEmpty() ? "-" : Integer.toString(stack.peek());
                traces.add(new Trace(steps, result, stack.size(), top));
            }
            StringBuilder report = new StringBuilder();
            for (Trace trace : traces) {
                report.append(String.format("  %2d. %-16s depth=%d top=%s%n",
                        trace.step(), trace.instruction(), trace.depth(), trace.top()));
            }
            report.append("output:\n").append(output);
            report.append("variables: ").append(vars).append('\n');
            report.append("stack bottom->top: ").append(stack);
            return report.toString();
        }
    }

    static List<Instr> compilePostfix(String text) {
        List<Instr> program = new ArrayList<>();
        for (String token : text.split(" ")) {
            if (token.isEmpty()) {
                continue;
            }
            switch (token) {
                case "+" -> program.add(new Add());
                case "-" -> program.add(new Sub());
                case "*" -> program.add(new Mul());
                case "dup" -> program.add(new Dup());
                case "swap" -> program.add(new Swap());
                case "print" -> program.add(new Print());
                default -> {
                    if (token.startsWith("store:")) {
                        program.add(new Store(token.substring(6)));
                    } else if (token.startsWith("load:")) {
                        program.add(new Load(token.substring(5)));
                    } else {
                        program.add(new Push(Integer.parseInt(token)));
                    }
                }
            }
        }
        return program;
    }

    public static void main(String[] args) {
        String postfix = "2 3 + 4 * dup 5 swap - store:r load:r print";
        List<Instr> program = compilePostfix(postfix);
        System.out.println("postfix: " + postfix);
        System.out.println("instructions: " + program.size());
        for (int i = 0; i < program.size(); i++) {
            System.out.println("  " + (i + 1) + ": " + program.get(i));
        }
        String report = new Machine().run(program);
        System.out.print(report);
        System.out.println();

        List<List<Instr>> badPrograms = List.of(
                List.of(new Push(1), new Add()),
                List.of(new Push(7), new Load("missing")),
                List.of(new Pop()));
        int attempt = 1;
        for (List<Instr> bad : badPrograms) {
            try {
                new Machine().run(bad);
            } catch (IllegalStateException e) {
                System.out.println("attempt " + attempt + " failed: " + e.getMessage());
            }
            attempt++;
        }

        List<Instr> second = List.of(
                new Push(10),
                new Push(4),
                new Sub(),
                new Store("total"),
                new Load("total"),
                new Push(3),
                new Mul(),
                new Print(),
                new Load("total"),
                new Print());
        System.out.println("second program:");
        System.out.print(new Machine().run(second));
        System.out.println();
        System.out.println("instruction class: " + new Push(1).getClass().getSimpleName()
                + ", is instruction: " + (new Add() instanceof Instr));
        var sample = new Machine();
        System.out.println("empty program result: [" + sample.run(List.of()).replace("\n", "|") + "]");
    }
}
