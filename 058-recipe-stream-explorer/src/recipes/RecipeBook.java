// 058-RecipeBook.java
// Author: Furkan Yavuz Genç
// Description: Answers questions about recipes. Every method is one stream
// pipeline without any loops.

package recipes;

import java.util.Collection;
import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class RecipeBook {

    // A recipe together with the ingredients that are still missing.
    public record Match(Recipe recipe, List<String> missing) {
    }

    private final List<Recipe> recipes;

    public RecipeBook(List<Recipe> recipes) {
        this.recipes = List.copyOf(recipes);
    }

    // Predicates can be combined by the caller with and(), or() and negate().
    public List<Recipe> find(Predicate<Recipe> condition, Comparator<Recipe> order) {

        return recipes.stream()
                .filter(condition)
                .sorted(order)
                .toList();
    }

    public Optional<Recipe> findByName(String name) {

        return recipes.stream()
                .filter(recipe -> recipe.name().equalsIgnoreCase(name))
                .findFirst();
    }

    // flatMap turns "a stream of lists" into "one stream of ingredients".
    public Collection<String> allIngredients() {

        return recipes.stream()
                .flatMap(recipe -> recipe.ingredients().stream())
                .collect(Collectors.toCollection(TreeSet::new));
    }

    // Count how often each ingredient is used and return the most common ones.
    public List<Map.Entry<String, Long>> popularIngredients(int limit) {

        return recipes.stream()
                .flatMap(recipe -> recipe.ingredients().stream())
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .toList();
    }

    public Map<Category, List<String>> namesByCategory() {

        return recipes.stream()
                .collect(Collectors.groupingBy(Recipe::category, TreeMap::new,
                        Collectors.mapping(Recipe::name, Collectors.toList())));
    }

    // Split all recipes into two groups: quick (true) and slow (false).
    public Map<Boolean, List<String>> splitByTime(int maxMinutes) {

        return recipes.stream()
                .collect(Collectors.partitioningBy(recipe -> recipe.minutes() <= maxMinutes,
                        Collectors.mapping(Recipe::name, Collectors.toList())));
    }

    // Minimum, maximum and average in a single pass.
    public IntSummaryStatistics calorieStatistics() {

        return recipes.stream()
                .mapToInt(Recipe::caloriesPerServing)
                .summaryStatistics();
    }

    // Sort recipes by how few ingredients are missing from the kitchen.
    public List<Match> whatCanICook(Collection<String> available) {

        return recipes.stream()
                .map(recipe -> new Match(recipe, recipe.ingredients().stream()
                        .filter(item -> available.stream().noneMatch(item::equalsIgnoreCase))
                        .toList()))
                .filter(match -> match.missing().size() < match.recipe().ingredients().size())
                .sorted(Comparator.comparingInt((Match match) -> match.missing().size())
                        .thenComparing(match -> match.recipe().name()))
                .limit(5)
                .toList();
    }
}
