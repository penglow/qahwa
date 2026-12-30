// An enhanced switch statement over a sealed value must be exhaustive.
sealed interface Option permits Some, None {}

final class Some implements Option {}

final class None implements Option {}

class BadNotExhaustiveStatement {
    static void handle(Option option) {
        switch (option) {
            case Some s -> System.out.println("some");
        }
    }
}
