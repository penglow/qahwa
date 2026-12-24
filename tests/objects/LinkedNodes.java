// A list and a tree made by hand.
class LinkedNodes {
    static class Node { int value; Node next; Node(int value, Node next) { this.value = value; this.next = next; } }
    static class Tree {
        int key; Tree left, right;
        Tree(int key) { this.key = key; }
        void add(int k) {
            if (k < key) { if (left == null) left = new Tree(k); else left.add(k); }
            else if (right == null) right = new Tree(k); else right.add(k);
        }
        int depth() { return 1 + Math.max(left == null ? 0 : left.depth(), right == null ? 0 : right.depth()); }
        void print() { if (left != null) left.print(); System.out.print(key + " "); if (right != null) right.print(); }
    }

    public static void main(String[] args) {
        Node list = null;
        for (int i = 0; i < 5; i++) list = new Node(i * i, list);
        Node back = null;
        while (list != null) { Node next = list.next; list.next = back; back = list; list = next; }
        for (Node n = back; n != null; n = n.next) System.out.println(n.value);
        Tree t = new Tree(50);
        int k = 7;
        for (int i = 0; i < 30; i++) { k = (k * 31 + 11) % 101; t.add(k); }
        t.print();
        System.out.println();
        System.out.println(t.depth());
    }
}
