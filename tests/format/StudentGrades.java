// A grade report from fixed scores.
class StudentGrades {
    static String letter(int score) {
        if (score >= 90) return "A";
        if (score >= 80) return "B";
        if (score >= 70) return "C";
        if (score >= 60) return "D";
        return "F";
    }

    public static void main(String[] args) {
        String[] names = {"Alpha", "Beta", "Gamma", "Delta", "Epsilon", "Zeta"};
        int[] scores = {95, 82, 74, 61, 58, 88};
        int sum = 0;
        int best = 0;
        int passes = 0;
        System.out.println("Student   Score  Grade");
        System.out.println("----------------------");
        for (int i = 0; i < names.length; i++) {
            String grade = letter(scores[i]);
            System.out.printf("%-9s %5d  %5s%n", names[i], scores[i], grade);
            sum += scores[i];
            if (scores[i] > scores[best]) best = i;
            if (scores[i] >= 60) passes++;
        }
        double average = (double) sum / names.length;
        System.out.printf("Average: %.2f%n", average);
        System.out.println("Best: " + names[best] + " (" + scores[best] + ")");
        System.out.println("Passed: " + passes + " of " + names.length);
        System.out.printf("Class average: %5.1f%%%n", average);
    }
}
