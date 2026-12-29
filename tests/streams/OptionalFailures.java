import java.util.*;

/** Empty Optional get/orElseThrow messages and null arguments. */
class OptionalFailures {
    static void run(String name, Runnable r) {
        System.out.print(name + ": ");
        try {
            r.run();
            System.out.println();
        } catch (Throwable e) {
            System.out.println(e);
        }
    }

    public static void main(String[] args) {
        run("optional get", () -> System.out.println(Optional.empty().get()));
        run("optional orElseThrow", () -> System.out.println(Optional.empty().orElseThrow()));
        run("optional orElseThrow supplier", () -> System.out.println(Optional.empty().orElseThrow(() -> new IllegalStateException("gone"))));
        run("optional of null", () -> System.out.println(Optional.of(null)));
        run("optional map null", () -> System.out.println(Optional.of(1).map(null)));
        run("optional flatMap null", () -> System.out.println(Optional.of(1).flatMap(null)));
        run("optional filter null", () -> System.out.println(Optional.of(1).filter(null)));
        run("optional or null supplier", () -> System.out.println(Optional.empty().or(null)));
        run("optional or supplier null", () -> System.out.println(Optional.empty().or(() -> null)));
        run("optional orElseGet null", () -> System.out.println(Optional.empty().orElseGet(null)));
        run("optional orElseThrow null supplier", () -> System.out.println(Optional.empty().orElseThrow(null)));
        run("optional ifPresent null", () -> Optional.of(1).ifPresent(null));
        run("optional ifPresentOrElse null then", () -> Optional.of(1).ifPresentOrElse(null, () -> { }));
        run("optional ifPresentOrElse empty null then", () -> Optional.empty().ifPresentOrElse(null, () -> { }));
        run("optional ofNullable null", () -> System.out.println(Optional.ofNullable(null)));

        run("optionalInt get", () -> System.out.println(OptionalInt.empty().getAsInt()));
        run("optionalInt orElseThrow", () -> System.out.println(OptionalInt.empty().orElseThrow()));
        run("optionalInt orElseThrow supplier", () -> System.out.println(OptionalInt.empty().orElseThrow(() -> new IllegalStateException("no int"))));
        run("optionalLong get", () -> System.out.println(OptionalLong.empty().getAsLong()));
        run("optionalLong orElseThrow", () -> System.out.println(OptionalLong.empty().orElseThrow()));
        run("optionalLong orElseThrow supplier", () -> System.out.println(OptionalLong.empty().orElseThrow(() -> new IllegalStateException("no long"))));
        run("optionalDouble get", () -> System.out.println(OptionalDouble.empty().getAsDouble()));
        run("optionalDouble orElseThrow", () -> System.out.println(OptionalDouble.empty().orElseThrow()));
        run("optionalDouble orElseThrow supplier", () -> System.out.println(OptionalDouble.empty().orElseThrow(() -> new IllegalStateException("no double"))));
        run("optionalInt orElseGet null", () -> System.out.println(OptionalInt.empty().orElseGet(null)));
        run("optionalLong orElseGet null", () -> System.out.println(OptionalLong.empty().orElseGet(null)));
        run("optionalDouble orElseGet null", () -> System.out.println(OptionalDouble.empty().orElseGet(null)));
        run("optionalInt ifPresent null", () -> OptionalInt.of(1).ifPresent(null));
        run("optionalLong ifPresent null", () -> OptionalLong.of(1L).ifPresent(null));
        run("optionalDouble ifPresent null", () -> OptionalDouble.of(1.0).ifPresent(null));
    }
}
