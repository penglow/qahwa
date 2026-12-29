// A Celsius to Fahrenheit table and a few sample conversions.
class StudentTemperature {
    static double toFahrenheit(double celsius) {
        return celsius * 9.0 / 5.0 + 32.0;
    }

    public static void main(String[] args) {
        System.out.printf("%8s %10s%n", "Celsius", "Fahrenheit");
        System.out.println("---------------------");
        for (int c = -40; c <= 100; c += 20) {
            System.out.printf("%8d %10.1f%n", c, toFahrenheit(c));
        }
        System.out.println();
        double[] samples = {-17.8, 0.0, 20.0, 36.6, 37.0, 100.0};
        for (int i = 0; i < samples.length; i++) {
            double c = samples[i];
            System.out.printf("%6.1f C = %6.2f F%n", c, toFahrenheit(c));
        }
        double average = 0;
        for (int i = 0; i < samples.length; i++) average += samples[i];
        average /= samples.length;
        System.out.printf("Average Celsius: %.2f, Fahrenheit: %.2f%n", average, toFahrenheit(average));
    }
}
