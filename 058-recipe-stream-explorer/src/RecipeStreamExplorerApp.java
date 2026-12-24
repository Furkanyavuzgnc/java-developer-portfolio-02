// 058-RecipeStreamExplorerApp.java
// Author: Furkan Yavuz Genç
// Description: A console menu that explores a recipe collection with streams
// and lambda expressions.

import recipes.Category;
import recipes.Recipe;
import recipes.RecipeBook;
import recipes.SampleRecipes;

import java.util.Arrays;
import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.function.Predicate;

public class RecipeStreamExplorerApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final RecipeBook book = new RecipeBook(SampleRecipes.all());

    public static void main(String[] args) {

        try {
            boolean running = true;

            while (running) {
                showMenu();
                running = runChoice(readLine("Enter your choice: "));
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Enjoy your meal!");
    }

    private static void showMenu() {

        System.out.println("\n===== RECIPE STREAM EXPLORER =====");
        System.out.println("1. Show Recipes by Category");
        System.out.println("2. Search with Filters");
        System.out.println("3. Show Recipe Details");
        System.out.println("4. What Can I Cook?");
        System.out.println("5. Most Popular Ingredients");
        System.out.println("6. Quick and Slow Recipes");
        System.out.println("7. Calorie Statistics");
        System.out.println("8. Exit");
    }

    private static boolean runChoice(String choice) {

        try {
            switch (choice) {
                case "1" -> book.namesByCategory().forEach((category, names) ->
                        System.out.printf("%-10s %s%n", category, String.join(", ", names)));
                case "2" -> search();
                case "3" -> showDetails();
                case "4" -> suggest();
                case "5" -> book.popularIngredients(8).forEach(entry ->
                        System.out.printf("%-10s %s%n", entry.getKey(),
                                "*".repeat(entry.getValue().intValue())));
                case "6" -> splitByTime();
                case "7" -> showStatistics();
                case "8" -> {
                    return false;
                }
                default -> System.out.println("Invalid choice! Please select 1-8.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter a whole number.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }

        return true;
    }

    // Start with a condition that is always true and add a filter
    // only for the questions that the user answers.
    private static void search() {

        Predicate<Recipe> condition = recipe -> true;

        System.out.println("Press Enter to skip a filter.");

        String category = readLine("Category " + Arrays.toString(Category.values()) + ": ");
        if (!category.isEmpty()) {
            Category wanted = parseCategory(category);
            condition = condition.and(recipe -> recipe.category() == wanted);
        }

        String minutes = readLine("Maximum minutes: ");
        if (!minutes.isEmpty()) {
            int limit = Integer.parseInt(minutes);
            condition = condition.and(recipe -> recipe.minutes() <= limit);
        }

        String calories = readLine("Maximum calories per serving: ");
        if (!calories.isEmpty()) {
            int limit = Integer.parseInt(calories);
            condition = condition.and(recipe -> recipe.caloriesPerServing() <= limit);
        }

        String with = readLine("Must contain ingredient: ");
        if (!with.isEmpty()) {
            condition = condition.and(recipe -> recipe.uses(with));
        }

        String without = readLine("Must NOT contain ingredient: ");
        if (!without.isEmpty()) {
            condition = condition.and(Predicate.not(recipe -> recipe.uses(without)));
        }

        printTable(book.find(condition, readOrder()));
    }

    private static Comparator<Recipe> readOrder() {

        return switch (readLine("Sort by (name/time/calories): ").toLowerCase(Locale.ROOT)) {
            case "time" -> Comparator.comparingInt(Recipe::minutes).thenComparing(Recipe::name);
            case "calories" -> Comparator.comparingInt(Recipe::caloriesPerServing)
                    .thenComparing(Recipe::name);
            default -> Comparator.comparing(Recipe::name);
        };
    }

    private static Category parseCategory(String text) {

        return Arrays.stream(Category.values())
                .filter(category -> category.name().equalsIgnoreCase(text))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown category: " + text));
    }

    private static void printTable(List<Recipe> recipes) {

        System.out.printf("%n%-20s %-10s %5s %9s%n", "Name", "Category", "Min", "Cal/serv");
        recipes.forEach(recipe -> System.out.printf("%-20s %-10s %5d %9d%n", recipe.name(),
                recipe.category(), recipe.minutes(), recipe.caloriesPerServing()));
        System.out.println(recipes.size() + " recipe(s) found.");
    }

    private static void showDetails() {

        // An Optional forces us to think about the "not found" case.
        book.findByName(readLine("Recipe name: ")).ifPresentOrElse(recipe -> {
            System.out.println(recipe.name() + ": " + recipe.minutes() + " minutes, "
                    + recipe.servings() + " serving(s), "
                    + recipe.caloriesPerServing() + " calories each");
            recipe.ingredients().stream().sorted().forEach(item -> System.out.println("  - " + item));
        }, () -> System.out.println("This recipe was not found."));
    }

    private static void suggest() {

        System.out.println("Known ingredients: " + String.join(", ", book.allIngredients()));

        List<String> available = Arrays.stream(readLine("What do you have (with commas): ").split(","))
                .map(String::trim)
                .filter(Predicate.not(String::isEmpty))
                .toList();

        List<RecipeBook.Match> matches = book.whatCanICook(available);

        if (matches.isEmpty()) {
            System.out.println("No recipe uses these ingredients.");
        }

        matches.forEach(match -> System.out.printf("%-20s %s%n", match.recipe().name(),
                match.missing().isEmpty() ? "you have everything!"
                        : "missing: " + String.join(", ", match.missing())));
    }

    private static void splitByTime() {

        int minutes = Integer.parseInt(readLine("How many minutes do you have? "));
        var groups = book.splitByTime(minutes);

        System.out.println("In time : " + String.join(", ", groups.get(true)));
        System.out.println("Too slow: " + String.join(", ", groups.get(false)));
    }

    private static void showStatistics() {

        IntSummaryStatistics statistics = book.calorieStatistics();
        System.out.printf(Locale.ROOT, "Calories per serving: min %d, max %d, average %.1f%n",
                statistics.getMin(), statistics.getMax(), statistics.getAverage());
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
