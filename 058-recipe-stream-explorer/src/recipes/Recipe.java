// 058-Recipe.java
// Author: Furkan Yavuz Genç
// Description: An immutable recipe with its ingredients, cooking time,
// calories and number of servings.

package recipes;

import java.util.List;

public record Recipe(String name, Category category, int minutes, int calories,
                     int servings, List<String> ingredients) {

    public Recipe {
        // Copy the list, so that a recipe can never change.
        ingredients = List.copyOf(ingredients);
    }

    public int caloriesPerServing() {
        return calories / servings;
    }

    public boolean uses(String ingredient) {
        return ingredients.stream().anyMatch(item -> item.equalsIgnoreCase(ingredient));
    }
}
