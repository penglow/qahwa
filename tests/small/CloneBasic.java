public class CloneBasic {
    static class Point implements Cloneable {
        static int made;
        int x;
        String label;
        int[] data;
        Point(int x, String label, int[] data) {
            made++;
            this.x = x;
            this.label = label;
            this.data = data;
        }
        public Point clone() {
            try {
                return (Point) super.clone();
            } catch (CloneNotSupportedException e) {
                throw new AssertionError(e);
            }
        }
    }
    public static void main(String[] args) {
        int[] d = {1, 2};
        Point p = new Point(3, "hi", d);
        Point q = p.clone();
        System.out.println(Point.made);
        System.out.println(p != q);
        System.out.println(p.getClass() == q.getClass());
        System.out.println(q.x + " " + q.label);
        System.out.println(p.data == q.data);
        q.x = 9;
        System.out.println(p.x + " " + q.x);
        System.out.println(q.label == p.label);
        System.out.println(p.clone().getClass() == Point.class);
        int h = p.hashCode();
        Point r = p.clone();
        System.out.println(p.hashCode() == h);
        System.out.println(r.getClass().getSimpleName());
    }
}
