import java.util.Optional;

/** get on an empty Optional returns Object here, not String. */
class BadOptionalGetType {
    static String describe(Optional<String> value) {
        if (value.isPresent()) {
            return "has " + value.get();
        }
        return "empty";
    }

    public static void main(String[] args) {
        Optional<String> present = Optional.of("hi");
        System.out.println("present " + present);
        System.out.println("get " + present.get());
        System.out.println("describe " + describe(present));
        System.out.println("describe empty " + describe(Optional.empty()));
        Optional<Integer> number = Optional.of(7);
        System.out.println("number " + number + " " + number.get());
        Optional<String> none = Optional.empty();
        System.out.println("none present " + none.isPresent() + " " + none.isEmpty());
        Optional<String> nullable = Optional.ofNullable(null);
        System.out.println("nullable " + nullable + " " + nullable.orElse("fallback"));
        System.out.println("orElse " + none.orElse("missing"));
        Optional<Integer> absentNumber = Optional.empty();
        System.out.println("absent number " + absentNumber);
        String value = Optional.empty().get();
        System.out.println(value);
    }
}
