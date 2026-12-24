// Uses: hand-written tree, recursion
public class BinaryTree {
    static class Node {
        int key; Node left, right;
        Node(int k) { key = k; }
    }
    static Node insert(Node r, int k) {
        if (r == null) return new Node(k);
        if (k < r.key) r.left = insert(r.left, k);
        else if (k > r.key) r.right = insert(r.right, k);
        return r;
    }
    static void inorder(Node r, StringBuilder sb) {
        if (r == null) return;
        inorder(r.left, sb);
        sb.append(r.key).append(' ');
        inorder(r.right, sb);
    }
    static int height(Node r) {
        return r == null ? 0 : 1 + Math.max(height(r.left), height(r.right));
    }
    public static void main(String[] args) {
        Node root = null;
        int[] keys = {50, 30, 70, 20, 40, 60, 80, 35, 30};
        for (int k : keys) root = insert(root, k);
        StringBuilder sb = new StringBuilder();
        inorder(root, sb);
        System.out.println(sb.toString().trim());
        System.out.println("height " + height(root));
    }
}
