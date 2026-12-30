class CloneSuper implements Cloneable {
    int x = 4;
    public Object clone() throws CloneNotSupportedException {
        return super.clone();
    }
    public static void main(String[] args) throws Exception {
        System.out.println(((CloneSuper) new CloneSuper().clone()).x);
    }
}
