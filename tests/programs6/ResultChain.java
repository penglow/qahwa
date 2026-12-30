import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class ResultChain {
    sealed interface Result<T> permits Ok, Err {
        static <T> Result<T> ok(T value) {
            return new Ok<>(value);
        }

        static <T> Result<T> err(String message) {
            return new Err<>(message);
        }

        default boolean isOk() {
            return this instanceof Ok<?>;
        }

        default T orElse(T fallback) {
            return switch (this) {
                case Ok<T>(var value) -> value;
                case Err<T> e -> fallback;
            };
        }

        default String message() {
            return switch (this) {
                case Ok<T> o -> "ok";
                case Err<T>(var text) -> text;
            };
        }
    }

    record Ok<T>(T value) implements Result<T> {
        Ok {
            if (value == null) {
                throw new IllegalArgumentException("ok value cannot be null");
            }
        }
    }

    record Err<T>(String message) implements Result<T> {
        Err {
            if (message == null || message.isBlank()) {
                throw new IllegalArgumentException("error needs a message");
            }
        }
    }

    static <T, U> Result<U> map(Result<T> result, Function<? super T, ? extends U> fn) {
        return switch (result) {
            case Ok<T>(var value) -> Result.ok(fn.apply(value));
            case Err<T>(var message) -> Result.err(message);
        };
    }

    static <T, U> Result<U> flatMap(Result<T> result, Function<? super T, Result<U>> fn) {
        return switch (result) {
            case Ok<T>(var value) -> fn.apply(value);
            case Err<T>(var message) -> Result.err(message);
        };
    }

    static Result<Integer> parseInt(String text, int min, int max) {
        String trimmed = text.strip();
        if (trimmed.isEmpty()) {
            return Result.err("empty number");
        }
        try {
            int value = Integer.parseInt(trimmed);
            if (value < min || value > max) {
                return Result.err("out of range: " + value);
            }
            return Result.ok(value);
        } catch (NumberFormatException e) {
            return Result.err("not a number: " + trimmed);
        }
    }

    record Setting(String key, int value) {
        Setting {
            if (key == null || key.isBlank()) {
                throw new IllegalArgumentException("empty key");
            }
        }
    }

    static Result<Setting> parseSetting(String line) {
        int eq = line.indexOf('=');
        if (eq <= 0) {
            return Result.err("missing '=' in '" + line + "'");
        }
        String key = line.substring(0, eq).strip();
        String raw = line.substring(eq + 1);
        return map(parseInt(raw, 1, 1000), value -> new Setting(key, value));
    }

    static String describe(Result<?> result) {
        return switch (result) {
            case Ok<?>(var value) -> "success: " + value;
            case Err<?>(var message) when message.startsWith("missing") -> "bad line: " + message;
            case Err<?>(var message) -> "bad value: " + message;
        };
    }

    public static void main(String[] args) {
        Result<Integer> first = Result.ok(12);
        Result<Integer> doubled = map(first, n -> n * 2);
        Result<Integer> divided = flatMap(doubled, n -> n % 6 == 0 ? Result.ok(n / 6) : Result.err("not divisible"));
        Result<Integer> bad = flatMap(first, n -> Result.err("stopped at " + n));
        System.out.println("first: " + describe(first) + " isOk=" + first.isOk());
        System.out.println("doubled: " + describe(doubled) + " orElse=" + doubled.orElse(-1));
        System.out.println("divided: " + describe(divided) + " value=" + divided.orElse(0));
        System.out.println("bad: " + describe(bad) + " value=" + bad.orElse(99) + " message=" + bad.message());
        try {
            new Ok<String>(null);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected ok: " + e.getMessage());
        }

        List<String> lines = List.of(
                "timeout = 30",
                "retries=3",
                "limit = zero",
                "window = 9999",
                "broken",
                "empty=",
                "  rate = 25 ",
                "max = 100");
        List<Setting> settings = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (String line : lines) {
            Result<Setting> parsed = parseSetting(line);
            switch (parsed) {
                case Ok<Setting>(var setting) -> {
                    settings.add(setting);
                    System.out.println("  loaded " + setting.key() + " -> " + setting.value());
                }
                case Err<Setting>(var message) -> {
                    errors.add(message);
                    System.out.println("  skipped " + line.strip() + ": " + message);
                }
            }
        }
        System.out.println("settings: " + settings);
        System.out.println("errors (" + errors.size() + "): " + errors);
        System.out.println("total timeout: " + flatMap(Result.ok(settings.get(0)), s -> Result.ok(s.value() * 2))
                .orElse(0));
        Result<Integer> start = map(Result.ok(5), n -> n + 1);
        Result<Integer> chained = flatMap(start, n -> n > 4 ? Result.ok(n * 10) : Result.err("small"));
        System.out.println("chaining: " + chained.orElse(-1));
        Result<String> typed = Result.ok("harbor");
        System.out.println("typed: " + describe(typed) + " / " + describe(Result.err("missing end")));
    }
}
