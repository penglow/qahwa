import java.util.*;
public class StackClone {
    public static void main(String[] args) {
        Stack<Integer> s = new Stack<>();
        s.push(1);
        try { System.out.println(s.clone()); } catch (Error e) { System.out.println(e); }
    }
}
