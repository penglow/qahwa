import java.util.*;
import java.util.function.*;

/** All normal Optional behaviors with empty, one and null values. */
class OptionalBasics {
    public static void main(String[] args) {
        Optional<String> empty = Optional.empty();
        Optional<String> value = Optional.of("abc");
        Optional<String> nullableNull = Optional.ofNullable(null);
        Optional<String> nullableValue = Optional.ofNullable("x");
        System.out.println("values " + empty + " " + value + " " + nullableNull + " " + nullableValue);
        System.out.println("get " + value.get() + " present " + value.isPresent() + " " + empty.isPresent());
        System.out.println("isEmpty " + empty.isEmpty() + " " + value.isEmpty());

        System.out.print("ifPresent ");
        value.ifPresent(s -> System.out.print("yes " + s + " "));
        empty.ifPresent(s -> System.out.print("never "));
        System.out.println();
        System.out.print("ifPresentOrElse ");
        value.ifPresentOrElse(s -> System.out.print("then "), () -> System.out.print("never "));
        empty.ifPresentOrElse(s -> System.out.print("never "), () -> System.out.print("else "));
        System.out.println();

        System.out.println("filter true " + value.filter(s -> s.length() == 3));
        System.out.println("filter false " + value.filter(s -> s.length() > 5));
        System.out.println("filter empty " + empty.filter(s -> true));
        System.out.println("map " + value.map(String::length) + " " + value.map(s -> (String) null) + " " + empty.map(s -> 1));
        System.out.println("flatMap " + value.flatMap(s -> Optional.of(s.length()))
                + " " + value.flatMap(s -> Optional.<Integer>empty())
                + " " + empty.flatMap(s -> Optional.of(1)));
        System.out.println("or present " + value.or(() -> Optional.of("other")));
        System.out.println("or empty " + empty.or(() -> Optional.of("other")));
        System.out.println("or empty result " + empty.or(() -> Optional.<String>empty()));
        System.out.print("or not called ");
        value.or(() -> { System.out.print("called "); return Optional.of("x"); });
        System.out.println();

        System.out.println("stream empty " + empty.stream().count() + " " + empty.stream().toList());
        System.out.println("stream value " + value.stream().toList() + " " + value.stream().map(String::length).toList());
        System.out.println("orElse " + value.orElse("fallback") + " " + empty.orElse("fallback"));
        System.out.println("orElseGet present " + value.orElseGet(() -> { System.out.print("called "); return "fallback"; }));
        System.out.println("orElseGet empty " + empty.orElseGet(() -> { System.out.print("called "); return "fallback"; }));
        System.out.println("orElseThrow present " + value.orElseThrow());
        System.out.println("orElseThrow supplier " + value.orElseThrow(() -> new IllegalStateException("no")));

        System.out.println("equals " + value.equals(Optional.of("abc")) + " " + value.equals(Optional.of("x"))
                + " " + empty.equals(Optional.empty()) + " " + value.equals("abc"));
        System.out.println("hash " + value.hashCode() + " " + empty.hashCode() + " " + value.map(String::length).hashCode());
        System.out.println("toString " + value.toString() + " " + empty.toString());
    }
}
