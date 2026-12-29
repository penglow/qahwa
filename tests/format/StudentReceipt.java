// A receipt with item lines, subtotal, tax and total.
class StudentReceipt {
    public static void main(String[] args) {
        String[] items = {"Coffee beans", "Paper filters", "Mug", "Tea"};
        int[] qty = {2, 1, 1, 3};
        double[] price = {12.50, 4.75, 9.99, 3.20};
        System.out.printf("%-18s %3s %9s %10s%n", "Item", "Qty", "Price", "Total");
        double subtotal = 0;
        for (int i = 0; i < items.length; i++) {
            double line = qty[i] * price[i];
            subtotal += line;
            System.out.printf("%-18s %3d %9.2f %10.2f%n", items[i], qty[i], price[i], line);
        }
        double tax = subtotal * 0.08;
        System.out.println("------------------------------------------");
        System.out.printf("%-18s %3s %9s %10.2f%n", "Subtotal", "", "", subtotal);
        System.out.printf("%-18s %3s %9s %10.2f%n", "Tax (8%)", "", "", tax);
        System.out.printf("%-18s %3s %9s %10.2f%n", "Total", "", "", subtotal + tax);
        System.out.printf("%-18s %3s %9s %10s%n", "Paid", "", "", String.format("$%.2f", subtotal + tax));
    }
}
