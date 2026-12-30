import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class RecipeScaler {
    enum Unit {
        GRAM("g", 1.0),
        KILOGRAM("kg", 1000.0),
        MILLILITRE("ml", 1.0),
        LITRE("l", 1000.0),
        PIECE("pc", 1.0);

        final String symbol;
        final double base;

        Unit(String symbol, double base) {
            this.symbol = symbol;
            this.base = base;
        }

        double toBase(double amount) {
            return amount * base;
        }

        double fromBase(double baseAmount) {
            return baseAmount / base;
        }

        boolean weight() {
            return this == GRAM || this == KILOGRAM;
        }

        String format(double amount) {
            if (Math.abs(amount - Math.rint(amount)) < 0.000001) {
                return String.format("%.0f %s", amount, symbol);
            }
            return String.format("%.2f %s", amount, symbol);
        }
    }

    enum Course {
        STARTER("starter", 15),
        MAIN("main", 40),
        DESSERT("dessert", 20);

        final String label;
        final int prepMinutes;

        Course(String label, int prepMinutes) {
            this.label = label;
            this.prepMinutes = prepMinutes;
        }

        String summary() {
            return label + " (" + prepMinutes + " min)";
        }
    }

    record Ingredient(String name, double amount, Unit unit) {
        Ingredient {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("ingredient needs a name");
            }
            if (amount <= 0) {
                throw new IllegalArgumentException("amount must be positive: " + amount);
            }
            if (unit == null) {
                throw new IllegalArgumentException("unit missing for " + name);
            }
        }

        Ingredient scaled(double factor) {
            if (factor <= 0) {
                throw new IllegalArgumentException("factor must be positive");
            }
            double value = Math.round(amount * factor * 100.0) / 100.0;
            return new Ingredient(name, value, unit);
        }

        String render() {
            return String.format("%-12s %12s", name, unit.format(amount));
        }
    }

    record Recipe(String title, Course course, int servings, List<Ingredient> ingredients) {
        Recipe {
            if (title == null || title.isBlank()) {
                throw new IllegalArgumentException("recipe needs a title");
            }
            if (servings <= 0) {
                throw new IllegalArgumentException("servings must be positive");
            }
            ingredients = List.copyOf(ingredients);
        }

        Recipe scaledTo(int newServings) {
            double factor = (double) newServings / servings;
            List<Ingredient> scaled = new ArrayList<>();
            for (Ingredient ingredient : ingredients) {
                scaled.add(ingredient.scaled(factor));
            }
            return new Recipe(title, course, newServings, scaled);
        }

        double totalBase() {
            return ingredients.stream().mapToDouble(i -> i.unit().toBase(i.amount())).sum();
        }

        int totalPrep() {
            return course.prepMinutes + ingredients.size() * 3;
        }
    }

    record Summary(String title, int servings, double baseTotal, int prep) {
    }

    public static void main(String[] args) {
        List<Recipe> recipes = new ArrayList<>(List.of(
                new Recipe("Harbor soup", Course.MAIN, 4, List.of(
                        new Ingredient("water", 1.2, Unit.LITRE),
                        new Ingredient("lentils", 250, Unit.GRAM),
                        new Ingredient("salt", 8, Unit.GRAM),
                        new Ingredient("carrots", 3, Unit.PIECE),
                        new Ingredient("herbs", 0.25, Unit.KILOGRAM))),
                new Recipe("Oat bowl", Course.STARTER, 2, List.of(
                        new Ingredient("oats", 120, Unit.GRAM),
                        new Ingredient("milk", 400, Unit.MILLILITRE),
                        new Ingredient("honey", 0.5, Unit.LITRE),
                        new Ingredient("nuts", 2, Unit.PIECE))),
                new Recipe("Berry cup", Course.DESSERT, 3, List.of(
                        new Ingredient("berries", 300, Unit.GRAM),
                        new Ingredient("cream", 200, Unit.MILLILITRE),
                        new Ingredient("sugar", 45, Unit.GRAM)))));
        try {
            recipes.add(new Recipe("Broken", Course.MAIN, 2,
                    List.of(new Ingredient("salt", 0, Unit.GRAM))));
        } catch (IllegalArgumentException e) {
            System.out.println("rejected ingredient: " + e.getMessage());
        }
        System.out.println("recipe classes: Recipe, Ingredient, Unit");
        System.out.println("units: " + List.of(Unit.values()));
        System.out.println("courses: " + List.of(Course.values()));

        for (Recipe recipe : recipes) {
            System.out.println();
            System.out.println(recipe.title() + " [" + recipe.course().summary() + "] serves " + recipe.servings());
            System.out.printf("  %-12s %12s%n", "ingredient", "amount");
            for (Ingredient ingredient : recipe.ingredients()) {
                System.out.printf("  %-12s %12s%n", ingredient.name(), ingredient.unit().format(ingredient.amount()));
            }
            System.out.printf("  total base units=%.2f prep=%d min%n", recipe.totalBase(), recipe.totalPrep());
            Recipe doubled = recipe.scaledTo(recipe.servings() * 2);
            System.out.println("  doubled:");
            for (Ingredient ingredient : doubled.ingredients()) {
                System.out.printf("    %-12s %12s%n", ingredient.name(), ingredient.unit().format(ingredient.amount()));
            }
            System.out.println("  halves: " + recipe.scaledTo(Math.max(1, recipe.servings() / 2)).ingredients().stream()
                    .map(Ingredient::render)
                    .collect(Collectors.joining(" | ")));
        }

        Map<Unit, Double> baseByUnit = new LinkedHashMap<>();
        for (Unit unit : Unit.values()) {
            baseByUnit.put(unit, 0.0);
        }
        Map<Unit, Long> countByUnit = new LinkedHashMap<>();
        for (Recipe recipe : recipes) {
            for (Ingredient ingredient : recipe.ingredients()) {
                baseByUnit.merge(ingredient.unit(), ingredient.unit().toBase(ingredient.amount()), Double::sum);
                countByUnit.merge(ingredient.unit(), 1L, Long::sum);
            }
        }
        System.out.println();
        System.out.println("amounts by unit:");
        for (Unit unit : Unit.values()) {
            System.out.printf("  %-12s count=%d base=%.2f%n", unit, countByUnit.getOrDefault(unit, 0L),
                    baseByUnit.get(unit));
        }
        Map<String, Long> ingredientsByName = recipes.stream()
                .flatMap(r -> r.ingredients().stream())
                .collect(Collectors.groupingBy(Ingredient::name, Collectors.counting()));
        System.out.println("ingredients reused: " + ingredientsByName);
        List<Summary> summaries = recipes.stream()
                .map(r -> new Summary(r.title(), r.servings(), r.totalBase(), r.totalPrep()))
                .sorted((a, b) -> Double.compare(b.baseTotal(), a.baseTotal()))
                .collect(Collectors.toList());
        System.out.println("summaries by base total: " + summaries);
        System.out.println("total prep: " + recipes.stream().mapToInt(Recipe::totalPrep).sum() + " min");
        try {
            recipes.get(0).scaledTo(0);
            System.out.println("never reached");
        } catch (IllegalArgumentException e) {
            System.out.println("bad scaling: " + e.getMessage());
        }
        var weights = Unit.values();
        int weightUnits = 0;
        for (Unit unit : weights) {
            if (unit.weight()) {
                weightUnits++;
            }
        }
        System.out.println("weight units: " + weightUnits + ", valueOf compare: "
                + Unit.KILOGRAM.compareTo(Unit.GRAM) + ", piece ordinal=" + Unit.PIECE.ordinal());
    }
}
