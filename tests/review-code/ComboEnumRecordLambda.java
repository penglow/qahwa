import java.util.*;
import java.util.function.*;

public class ComboEnumRecordLambda {
    sealed interface Action permits Click, Move, Key {}
    record Click(int x, int y, Button btn) implements Action {}
    record Move(int dx, int dy) implements Action {}
    record Key(char ch, EnumSet<Mod> mods) implements Action {}

    enum Button {
        LEFT { int weight() { return 1; } },
        RIGHT { int weight() { return 2; } },
        MIDDLE { int weight() { return 3; } };
        abstract int weight();
    }

    enum Mod { SHIFT, CTRL, ALT }

    static Function<Action, String> formatter(String prefix) {
        return a -> switch (a) {
            case Click(int x, int y, Button b) when b == Button.LEFT && x == y -> prefix + ":diag:" + x;
            case Click(int x, int y, Button b) -> prefix + ":" + b.name() + "(" + x + "," + y + ")w=" + b.weight();
            case Move(int dx, int dy) -> prefix + ":mv(" + dx + "," + dy + ")";
            case Key(char ch, EnumSet<Mod> mods) when mods.isEmpty() -> prefix + ":k:" + ch;
            case Key(char ch, EnumSet<Mod> mods) -> prefix + ":k:" + mods + "+" + ch;
        };
    }

    public static void main(String[] args) {
        List<Action> actions = List.of(
            new Click(5, 5, Button.LEFT),
            new Click(1, 2, Button.RIGHT),
            new Click(0, 9, Button.MIDDLE),
            new Move(-3, 7),
            new Key('a', EnumSet.noneOf(Mod.class)),
            new Key('c', EnumSet.of(Mod.CTRL, Mod.SHIFT))
        );
        Function<Action, String> f = formatter("EVT");
        EnumMap<Button, Integer> counts = new EnumMap<>(Button.class);
        for (Action a : actions) {
            System.out.println(f.apply(a));
            if (a instanceof Click(int x, int y, Button b)) {
                counts.put(b, counts.getOrDefault(b, 0) + b.weight());
            }
        }
        System.out.println("counts=" + counts);
    }
}
