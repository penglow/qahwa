// needs class literals
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

public class PluginPipeline {
    sealed interface Stage permits Trim, CollapseSpaces, Upper, Replace, Surround {
    }

    record Trim() implements Stage {
    }

    record CollapseSpaces() implements Stage {
    }

    record Upper() implements Stage {
    }

    record Replace(String target, String replacement) implements Stage {
        Replace {
            if (target == null || target.isEmpty()) {
                throw new IllegalArgumentException("target must not be empty");
            }
        }
    }

    record Surround(String prefix, String suffix) implements Stage {
    }

    record Run(String label, String output, int edits, List<String> log) {
    }

    static String collapse(String text) {
        StringBuilder builder = new StringBuilder();
        boolean lastSpace = false;
        for (char ch : text.toCharArray()) {
            if (ch == ' ' || ch == '\t') {
                if (!lastSpace && builder.length() > 0) {
                    builder.append(' ');
                }
                lastSpace = true;
            } else {
                builder.append(ch);
                lastSpace = false;
            }
        }
        if (builder.length() > 0 && builder.charAt(builder.length() - 1) == ' ') {
            builder.setLength(builder.length() - 1);
        }
        return builder.toString();
    }

    static String applyStage(Stage stage, String text, List<String> log) {
        return switch (stage) {
            case Trim t -> {
                String out = text.strip();
                log.add("trim: " + (text.length() - out.length()) + " chars removed");
                yield out;
            }
            case CollapseSpaces c -> {
                String out = collapse(text);
                log.add("collapse: " + (text.length() - out.length()) + " spaces removed");
                yield out;
            }
            case Upper u -> {
                String out = text.toUpperCase();
                log.add("upper: " + text.length() + " chars folded");
                yield out;
            }
            case Replace(var target, var replacement) -> {
                String out = text.replace(target, replacement);
                int count = 0;
                int from = 0;
                while ((from = text.indexOf(target, from)) >= 0) {
                    count++;
                    from += target.length();
                }
                log.add("replace '" + target + "' -> '" + replacement + "': " + count);
                yield out;
            }
            case Surround(var prefix, var suffix) -> {
                log.add("surround " + prefix + "..." + suffix);
                yield prefix + text + suffix;
            }
        };
    }

    static String transform(Stage stage, String text) {
        return applyStage(stage, text, new ArrayList<>());
    }

    static Run run(String label, String input, List<Stage> stages, Set<Class<?>> disabled,
                   Map<Class<?>, String> names, Map<Class<?>, UnaryOperator<String>> overrides) {
        String current = input;
        List<String> log = new ArrayList<>();
        int edits = 0;
        for (Stage stage : stages) {
            Class<?> type = stage.getClass();
            if (disabled.contains(type)) {
                log.add("skip " + names.getOrDefault(type, "?"));
                continue;
            }
            String before = current;
            UnaryOperator<String> special = overrides.get(type);
            if (special != null) {
                current = special.apply(current);
                log.add("override " + names.getOrDefault(type, "?") + " (" + before.length() + " -> " + current.length() + ")");
            } else {
                current = applyStage(stage, current, log);
            }
            if (!current.equals(before)) {
                edits++;
            }
        }
        return new Run(label, current, edits, log);
    }

    public static void main(String[] args) {
        String source = """
                the   quiet   harbor   sleeps
                under   a  silver   sky
                the   boats   dream   of   morning""";

        Map<Class<?>, String> names = new LinkedHashMap<>();
        names.put(Trim.class, "trim");
        names.put(CollapseSpaces.class, "collapse");
        names.put(Upper.class, "upper");
        names.put(Replace.class, "replace");
        names.put(Surround.class, "surround");
        Map<Class<?>, UnaryOperator<String>> overrides = new LinkedHashMap<>();
        overrides.put(Upper.class, s -> s.toUpperCase().replace("THE", "A"));

        List<Stage> stages = new ArrayList<>(List.of(
                new Trim(),
                new CollapseSpaces(),
                new Replace("harbor", "bay"),
                new Upper(),
                new Surround("<< ", " >>")));
        System.out.println("stage interface: " + Stage.class.getSimpleName() + " / " + Stage.class.getName());
        System.out.println("stage classes: " + names.keySet().stream().map(Class::getSimpleName).collect(Collectors.joining(", ")));
        System.out.println("source lines: " + source.lines().count());

        Run full = run("full", source, stages, Set.of(), names, Map.of());
        System.out.println();
        System.out.println("run: " + full.label());
        for (String line : full.log()) {
            System.out.println("  log: " + line);
        }
        System.out.println("edits: " + full.edits());
        System.out.println("output:");
        System.out.println(full.output());

        Run skipUpper = run("skip upper", source, stages, Set.of(Upper.class), names, Map.of());
        System.out.println("run: " + skipUpper.label() + " edits=" + skipUpper.edits());
        System.out.println("  log: " + skipUpper.log());
        System.out.println("  out: " + skipUpper.output().replace("\n", " | "));

        Run special = run("override", source, stages, Set.of(CollapseSpaces.class), names, overrides);
        System.out.println("run: " + special.label() + " edits=" + special.edits());
        for (String line : special.log()) {
            System.out.println("  log: " + line);
        }
        System.out.println("  out: " + special.output());

        List<String> disabledNames = new ArrayList<>();
        for (Map.Entry<Class<?>, String> entry : names.entrySet()) {
            if (entry.getKey() == Trim.class || entry.getKey() == Surround.class) {
                disabledNames.add(entry.getValue());
            }
        }
        System.out.println("disabled by class literal: " + disabledNames);
        try {
            stages.add(new Replace("", "x"));
        } catch (IllegalArgumentException e) {
            System.out.println("bad stage: " + e.getMessage());
        }
        System.out.println("checks: " + (stages.get(0).getClass() == Trim.class) + " "
                + (stages.get(3).getClass() == Upper.class) + " " + names.containsKey(Surround.class)
                + " " + Surround.class.getSimpleName());

        String shortText = "  ONE   two  ";
        StringBuilder report = new StringBuilder();
        for (Stage stage : List.of(new Trim(), new CollapseSpaces(), new Upper(), new Surround("[", "]"))) {
            String next = transform(stage, shortText);
            report.append(names.get(stage.getClass())).append(": '").append(next).append("'\n");
            shortText = next;
        }
        System.out.print(report);
        System.out.println("final length: " + shortText.length());
    }
}
