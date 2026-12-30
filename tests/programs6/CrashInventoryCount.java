import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CrashInventoryCount {
    enum Category {
        DRY("dry goods", 180),
        COLD("chilled", 14),
        FROZEN("frozen", 90),
        FARM("fresh produce", 5);

        final String label;
        final int shelfDays;

        Category(String label, int shelfDays) {
            this.label = label;
            this.shelfDays = shelfDays;
        }

        boolean fragileShelf() {
            return shelfDays <= 14;
        }

        String describe() {
            return label + " (" + shelfDays + "d)";
        }
    }

    record Batch(String sku, String name, Category category, int units, int ageDays, boolean damaged) {
        Batch {
            if (sku == null || sku.length() < 4) {
                throw new IllegalArgumentException("bad sku " + sku);
            }
            if (units < 0) {
                throw new IllegalArgumentException("units negative");
            }
            if (ageDays < 0) {
                throw new IllegalArgumentException("age negative");
            }
        }

        boolean expired() {
            return ageDays > category.shelfDays;
        }

        int usable() {
            return damaged || expired() ? 0 : units;
        }
    }

    record Report(String category, int batches, int units, int usable, boolean fragile) {
    }

    static List<Report> summarize(List<Batch> batches) {
        Map<Category, int[]> byCategory = new LinkedHashMap<>();
        for (Category category : Category.values()) {
            byCategory.put(category, new int[] {0, 0, 0});
        }
        for (Batch batch : batches) {
            int[] sums = byCategory.get(batch.category());
            sums[0]++;
            sums[1] += batch.units();
            sums[2] += batch.usable();
        }
        List<Report> reports = new ArrayList<>();
        for (Category category : Category.values()) {
            int[] sums = byCategory.get(category);
            reports.add(new Report(category.name(), sums[0], sums[1], sums[2], category.fragileShelf()));
        }
        return reports;
    }

    static int lossRate(List<Batch> batches) {
        int total = 0;
        int empty = 0;
        for (Batch batch : batches) {
            total += batch.units();
            if (batch.units() == 0) {
                empty++;
            }
        }
        return total / empty;
    }

    public static void main(String[] args) {
        List<Batch> batches = new ArrayList<>(List.of(
                new Batch("DRY100", "rice sack", Category.DRY, 40, 30, false),
                new Batch("DRY101", "flour box", Category.DRY, 25, 200, true),
                new Batch("CLD200", "milk crate", Category.COLD, 12, 4, false),
                new Batch("CLD201", "cheese wheel", Category.COLD, 8, 20, false),
                new Batch("FRZ300", "pea bag", Category.FROZEN, 30, 60, false),
                new Batch("FRZ301", "ice pack", Category.FROZEN, 15, 100, true),
                new Batch("FRM400", "apple bin", Category.FARM, 50, 3, false),
                new Batch("FRM401", "leafy tray", Category.FARM, 18, 7, false)));
        System.out.println("category classes: Category, Batch");
        System.out.printf("%-8s %-14s %-8s %5s %5s %-7s%n", "sku", "name", "category", "units", "age", "status");
        for (Batch batch : batches) {
            String status = batch.damaged() ? "damaged" : batch.expired() ? "expired" : "ok";
            System.out.printf("%-8s %-14s %-8s %5d %5d %-7s%n",
                    batch.sku(), batch.name(), batch.category(), batch.units(), batch.ageDays(), status);
        }
        System.out.println();
        List<Report> reports = summarize(batches);
        for (Report report : reports) {
            System.out.printf("  %-8s batches=%d units=%3d usable=%3d fragile=%s%n",
                    report.category(), report.batches(), report.units(), report.usable(), report.fragile());
        }
        List<Report> sorted = new ArrayList<>(reports);
        sorted.sort(Comparator.comparingInt(Report::usable).reversed().thenComparing(Report::category));
        System.out.println("most usable first: " + sorted);
        int usableTotal = reports.stream().mapToInt(Report::usable).sum();
        int unitsTotal = reports.stream().mapToInt(Report::units).sum();
        System.out.println("usable " + usableTotal + " of " + unitsTotal);
        long damagedBatches = batches.stream().filter(Batch::damaged).count();
        System.out.println("damaged batches: " + damagedBatches);
        System.out.println("computing loss index");
        int lossIndex = lossRate(batches);
        System.out.println("loss index: " + lossIndex);
        System.out.println("never printed");
    }
}
