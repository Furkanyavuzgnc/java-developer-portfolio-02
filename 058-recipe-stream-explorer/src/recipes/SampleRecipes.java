// 058-SampleRecipes.java
// Author: Furkan Yavuz Genç
// Description: The example data of the application.

package recipes;

import java.util.List;

public final class SampleRecipes {

    private SampleRecipes() {
    }

    public static List<Recipe> all() {

        return List.of(
                recipe("Menemen", Category.BREAKFAST, 20, 480, 2, "egg, tomato, pepper, oil, salt"),
                recipe("Pancakes", Category.BREAKFAST, 25, 1200, 4, "flour, milk, egg, sugar, butter"),
                recipe("Oatmeal", Category.BREAKFAST, 10, 350, 1, "oats, milk, honey, banana"),
                recipe("Lentil Soup", Category.SOUP, 40, 900, 4, "lentil, onion, carrot, oil, salt"),
                recipe("Tomato Soup", Category.SOUP, 30, 640, 4, "tomato, onion, butter, flour, salt"),
                recipe("Yogurt Soup", Category.SOUP, 35, 800, 4, "yogurt, rice, egg, flour, mint"),
                recipe("Karniyarik", Category.MAIN, 70, 1800, 4, "eggplant, beef, tomato, onion, oil"),
                recipe("Chicken Rice", Category.MAIN, 50, 2100, 4, "chicken, rice, butter, salt"),
                recipe("Pasta Pomodoro", Category.MAIN, 25, 1300, 3, "pasta, tomato, garlic, oil, basil"),
                recipe("Vegetable Omelette", Category.MAIN, 15, 520, 2, "egg, pepper, onion, oil, salt"),
                recipe("Shepherd Salad", Category.SALAD, 15, 300, 3, "tomato, cucumber, pepper, onion, oil"),
                recipe("Chickpea Salad", Category.SALAD, 15, 750, 3, "chickpea, onion, lemon, oil, parsley"),
                recipe("Rice Pudding", Category.DESSERT, 45, 1500, 6, "rice, milk, sugar"),
                recipe("Banana Bread", Category.DESSERT, 65, 2400, 8, "banana, flour, egg, sugar, butter"),
                recipe("Baked Apple", Category.DESSERT, 35, 600, 4, "apple, honey, walnut, cinnamon"));
    }

    private static Recipe recipe(String name, Category category, int minutes,
                                 int calories, int servings, String ingredients) {
        return new Recipe(name, category, minutes, calories, servings,
                List.of(ingredients.split(", ")));
    }
}
