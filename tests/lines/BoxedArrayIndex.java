class BoxedArrayIndex {
    static Integer[] boxes = {1};
    static Integer five = 5;
    public static void main(String[] args) {
        try {
            boxes[
                five]++;
        } catch (Exception e) { System.out.println(e.getStackTrace()[0].getLineNumber()); }
        try {
            ++boxes[
                five];
        } catch (Exception e) { System.out.println(e.getStackTrace()[0].getLineNumber()); }
        try {
            boxes[
                (five)] += 1;
        } catch (Exception e) { System.out.println(e.getStackTrace()[0].getLineNumber()); }
    }
}
