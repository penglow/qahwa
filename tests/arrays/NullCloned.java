class NullCloned {
    public static void main(String[] args) {
        int[][] a = new int[2][];
        System.out.println(a.length);
        System.out.println(a[1].clone().length);
    }
}
