// A student table with aligned columns and a summary line.
class StudentTable {
    public static void main(String[] args) {
        String[] names = {"Alpha", "Beta", "Gamma", "Delta"};
        int[] ages = {19, 21, 20, 18};
        double[] grades = {92.5, 78.0, 85.25, 64.75};
        System.out.printf("%-10s %4s %8s%n", "Name", "Age", "Grade");
        System.out.println("--------------------------");
        for (int i = 0; i < names.length; i++) {
            System.out.printf("%-10s %4d %8.2f%n", names[i], ages[i], grades[i]);
        }
        double total = 0;
        int passed = 0;
        int oldest = 0;
        for (int i = 0; i < grades.length; i++) {
            total += grades[i];
            if (grades[i] >= 60) passed++;
            if (ages[i] > ages[oldest]) oldest = i;
        }
        System.out.println("--------------------------");
        System.out.printf("%-10s %4s %8.2f%n", "Average", "", total / grades.length);
        System.out.printf("Passed: %d of %d%n", passed, names.length);
        System.out.printf("Oldest: %s (%d)%n", names[oldest], ages[oldest]);
    }
}
