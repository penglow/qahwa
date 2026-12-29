import java.util.ArrayList;
import java.util.EmptyStackException;
import java.util.Iterator;
import java.util.Stack;

/** The stack methods `push`, `pop`, `peek`, `empty` and `search` of `Stack`. */
class StackBasics {
    public static void main(String[] args) {
        Stack<String> s = new Stack<>();
        System.out.println(s.empty() + " " + s.toString() + " " + s.size() + " " + s.isEmpty());
        System.out.println("push " + s.push("one") + " " + s.push("two") + " " + s.push("three"));
        System.out.println("stack " + s + " empty " + s.empty() + " size " + s.size());
        System.out.println("peek " + s.peek() + " " + s);
        System.out.println("pop " + s.pop() + " " + s + " peek " + s.peek());
        System.out.println("search three " + s.search("three") + " search one " + s.search("one") + " search missing " + s.search("missing"));
        s.push("one");
        System.out.println("duplicate " + s + " search one " + s.search("one") + " " + s.search("two"));

        Stack<Integer> numbers = new Stack<>();
        for (int i = 1; i <= 5; i++) numbers.push(i);
        StringBuilder down = new StringBuilder();
        while (!numbers.empty()) down.append(numbers.pop()).append(' ');
        System.out.println("popped " + down + " empty " + numbers.empty());
        numbers.push(10);
        numbers.push(20);
        numbers.push(30);
        StringBuilder up = new StringBuilder();
        Iterator<Integer> it = numbers.iterator();
        while (it.hasNext()) {
            int value = it.next();
            up.append(value).append(':').append(numbers.search(value)).append(' ');
        }
        System.out.println("iterator " + up + " " + numbers);
        StringBuilder each = new StringBuilder();
        numbers.forEach(value -> each.append(value).append(','));
        System.out.println("forEach " + each);

        Stack<String> copy = new Stack<>();
        copy.push("a");
        copy.push("b");
        Stack<String> same = new Stack<>();
        same.push("a");
        same.push("b");
        System.out.println("equals " + copy.equals(same) + " " + same.equals(copy) + " " + copy.hashCode() + " " + same.hashCode());
        System.out.println("equals other " + copy.equals(new ArrayList<>(java.util.List.of("a", "b"))) + " " + copy.equals(new Stack<>()));
        System.out.println("contains " + copy.contains("a") + " " + copy.contains("z") + " first " + copy.firstElement() + " last " + copy.lastElement());

        Stack<String> empty = new Stack<>();
        try {
            empty.pop();
        } catch (EmptyStackException ex) {
            System.out.println("empty pop " + ex.getClass().getSimpleName());
        }
        try {
            empty.peek();
        } catch (EmptyStackException ex) {
            System.out.println("empty peek " + ex.getClass().getSimpleName());
        }
        System.out.println("empty search " + empty.search("x") + " " + empty.empty());

        Stack<String> nulls = new Stack<>();
        nulls.push(null);
        nulls.push("top");
        System.out.println("nulls " + nulls + " peek " + nulls.peek() + " search null " + nulls.search(null));
        System.out.println("pop top " + nulls.pop() + " pop null " + nulls.pop() + " " + nulls);
        System.out.println("search null empty " + nulls.search(null));
        nulls.push("a");
        nulls.clear();
        System.out.println("cleared " + nulls + " " + nulls.empty() + " " + nulls.size());
    }
}
