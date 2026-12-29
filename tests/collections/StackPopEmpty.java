import java.util.Stack;

/** Popping an empty `Stack` throws `EmptyStackException` and ends the program. */
class StackPopEmpty {
    public static void main(String[] args) {
        Stack<String> stack = new Stack<>();
        System.out.println("empty " + stack.empty() + " size " + stack.size() + " " + stack);
        stack.push("first");
        stack.push("second");
        stack.push("third");
        System.out.println("stack " + stack + " peek " + stack.peek());
        System.out.println("search first " + stack.search("first") + " second " + stack.search("second") + " third " + stack.search("third"));
        System.out.println("search missing " + stack.search("missing"));
        System.out.println("pop " + stack.pop() + " left " + stack);
        System.out.println("pop " + stack.pop() + " left " + stack);
        System.out.println("contains first " + stack.contains("first") + " isEmpty " + stack.isEmpty());
        System.out.println("first element " + stack.firstElement() + " last " + stack.lastElement());
        IteratorSeen.show(stack);
        stack.push("again");
        stack.push("more");
        System.out.println("refilled " + stack + " peek " + stack.peek());
        stack.pop();
        stack.pop();
        stack.pop();
        System.out.println("drained " + stack + " empty " + stack.empty());
        System.out.println("about to pop an empty stack");
        stack.pop();
        System.out.println("never printed");
    }

    static class IteratorSeen {
        static void show(Stack<String> stack) {
            StringBuilder sb = new StringBuilder();
            for (String item : stack) sb.append(item).append(' ');
            System.out.println("foreach " + sb);
        }
    }
}
