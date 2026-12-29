import java.util.*;
import java.util.stream.*;

/** OptionalInt, OptionalLong and OptionalDouble members, including stream(). */
class OptionalPrimitives {
    public static void main(String[] args) {
        OptionalInt ei = OptionalInt.empty();
        OptionalInt i = OptionalInt.of(3);
        System.out.println("int values " + ei.toString() + " " + i.toString() + " present " + i.isPresent() + " " + ei.isPresent());
        System.out.println("int empty " + ei.isEmpty() + " " + i.isEmpty() + " get " + i.getAsInt());
        System.out.print("int ifPresent ");
        i.ifPresent(x -> System.out.print(x + " "));
        ei.ifPresent(x -> System.out.print("never "));
        System.out.println();
        i.ifPresentOrElse(x -> System.out.print("then " + x + " "), () -> System.out.print("never "));
        ei.ifPresentOrElse(x -> System.out.print("never "), () -> System.out.print("else "));
        System.out.println();
        System.out.println("int orElse " + i.orElse(9) + " " + ei.orElse(9));
        System.out.println("int orElseGet " + i.orElseGet(() -> { System.out.print("called "); return 8; }));
        System.out.println("int orElseGet empty " + ei.orElseGet(() -> { System.out.print("called "); return 8; }));
        System.out.println("int orElseThrow " + i.orElseThrow() + " " + i.orElseThrow(() -> new IllegalStateException("x")));
        System.out.println("int stream " + i.stream().sum() + " " + Arrays.toString(i.stream().toArray())
                + " empty " + ei.stream().count() + " " + i.stream().boxed().toList());
        System.out.println("int equals hash " + i.equals(OptionalInt.of(3)) + " " + ei.equals(OptionalInt.empty())
                + " " + i.equals(OptionalInt.of(4)) + " " + i.hashCode() + " " + ei.hashCode());

        OptionalLong el = OptionalLong.empty();
        OptionalLong l = OptionalLong.of(4L);
        System.out.println("long values " + el.toString() + " " + l.toString() + " present " + l.isPresent() + " " + el.isPresent());
        System.out.println("long empty " + el.isEmpty() + " " + l.isEmpty() + " get " + l.getAsLong());
        System.out.print("long ifPresent ");
        l.ifPresent(x -> System.out.print(x + " "));
        el.ifPresent(x -> System.out.print("never "));
        System.out.println();
        l.ifPresentOrElse(x -> System.out.print("then " + x + " "), () -> System.out.print("never "));
        el.ifPresentOrElse(x -> System.out.print("never "), () -> System.out.print("else "));
        System.out.println();
        System.out.println("long orElse " + l.orElse(9L) + " " + el.orElse(9L));
        System.out.println("long orElseGet " + l.orElseGet(() -> 8L) + " " + el.orElseGet(() -> 8L));
        System.out.println("long orElseThrow " + l.orElseThrow() + " " + l.orElseThrow(() -> new IllegalStateException("x")));
        System.out.println("long stream " + l.stream().sum() + " " + Arrays.toString(l.stream().toArray())
                + " empty " + el.stream().count() + " " + l.stream().boxed().toList());
        System.out.println("long equals hash " + l.equals(OptionalLong.of(4L)) + " " + el.equals(OptionalLong.empty())
                + " " + l.equals(OptionalLong.of(5L)) + " " + l.hashCode() + " " + el.hashCode());

        OptionalDouble ed = OptionalDouble.empty();
        OptionalDouble d = OptionalDouble.of(1.5);
        System.out.println("double values " + ed.toString() + " " + d.toString() + " present " + d.isPresent() + " " + ed.isPresent());
        System.out.println("double empty " + ed.isEmpty() + " " + d.isEmpty() + " get " + d.getAsDouble());
        System.out.print("double ifPresent ");
        d.ifPresent(x -> System.out.print(x + " "));
        ed.ifPresent(x -> System.out.print("never "));
        System.out.println();
        d.ifPresentOrElse(x -> System.out.print("then " + x + " "), () -> System.out.print("never "));
        ed.ifPresentOrElse(x -> System.out.print("never "), () -> System.out.print("else "));
        System.out.println();
        System.out.println("double orElse " + d.orElse(9.0) + " " + ed.orElse(9.0));
        System.out.println("double orElseGet " + d.orElseGet(() -> 8.0) + " " + ed.orElseGet(() -> 8.0));
        System.out.println("double orElseThrow " + d.orElseThrow() + " " + d.orElseThrow(() -> new IllegalStateException("x")));
        System.out.println("double stream " + d.stream().sum() + " " + Arrays.toString(d.stream().toArray())
                + " empty " + ed.stream().count() + " " + d.stream().boxed().toList());
        System.out.println("double equals hash " + d.equals(OptionalDouble.of(1.5)) + " " + ed.equals(OptionalDouble.empty())
                + " " + d.equals(OptionalDouble.of(2.5)) + " " + d.hashCode() + " " + ed.hashCode());
    }
}
