package ua.lpnu.chef.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class SaladTest {
    private Salad salad;
    private Vegetable tomato;
    private Vegetable cucumber;
    private Vegetable garlic;

    @BeforeEach
    public void setUp() {
        salad = new Salad("Comprehensive Test Salad");

        // Setup standard sample vegetables: ID, Name, Category, Kcal/100g, Price/Kg
        tomato = new Vegetable(1, "Tomato", "Fruit", 18.0, 120.0);
        cucumber = new Vegetable(2, "Cucumber", "Fruit", 15.0, 95.0);
        garlic = new Vegetable(3, "Garlic", "Root", 149.0, 250.0);
    }

    // ==========================================
    // 1. BASIC LIST MANIPULATION TESTS
    // ==========================================

    @Test
    public void shouldManageIngredientsListCorrectly() {
        Ingredient tomatoPortion = new Ingredient(tomato, 200.0);

        salad.addIngredient(tomatoPortion);
        assertEquals(1, salad.getIngredients().size(), "Salad size should be 1 after adding an item.");
        assertTrue(salad.getIngredients().contains(tomatoPortion));

        salad.getIngredients().remove(tomatoPortion);
        assertEquals(0, salad.getIngredients().size(), "Salad should be empty after removing the item.");
    }

    // ==========================================
    // 2. MATHEMATICAL CALCULATION TESTS
    // ==========================================

    @Test
    public void shouldReturnZeroForEmptySalad() {
        assertEquals(0.0, salad.calculateTotalCalories(), 0.001, "Empty salad must have 0 calories.");
        // If you have a total price method, test it here too:
        // assertEquals(0.0, salad.calculateTotalPrice(), 0.001);
    }

    @Test
    public void shouldCalculateTotalCaloriesWithFractionalWeights() {
        // Tomato: 18.0 kcal/100g * 150g = 27.0 kcal
        salad.addIngredient(new Ingredient(tomato, 150.0));
        // Cucumber: 15.0 kcal/100g * 80g = 12.0 kcal
        salad.addIngredient(new Ingredient(cucumber, 80.0));

        double expectedCalories = 27.0 + 12.0; // 39.0
        assertEquals(expectedCalories, salad.calculateTotalCalories(), 0.001, "Total calorie computation math mismatch.");
    }

    // ==========================================
    // 3. SORTING TESTS
    // ==========================================

    @Test
    public void shouldSortIngredientsAscendingByCalories() {
        Ingredient highCal = new Ingredient(garlic, 100.0);   // 149.0 kcal
        Ingredient lowCal = new Ingredient(cucumber, 100.0); // 15.0 kcal
        Ingredient midCal = new Ingredient(tomato, 100.0);   // 18.0 kcal

        // Add out of order intentionally
        salad.addIngredient(highCal);
        salad.addIngredient(salad.getIngredients().size() == 0 ? lowCal : lowCal); // safe add
        salad.addIngredient(midCal);

        // Act: Execute sorting by total portion calories ascending
        salad.sortIngredients((i1, i2) -> Double.compare(i1.calculateCalories(), i2.calculateCalories()));

        List<Ingredient> sortedList = salad.getIngredients();

        // Assert order: Cucumber (15) -> Tomato (18) -> Garlic (149)
        assertEquals("Cucumber", sortedList.get(0).getVegetable().getName());
        assertEquals("Tomato", sortedList.get(1).getVegetable().getName());
        assertEquals("Garlic", sortedList.get(2).getVegetable().getName());
    }

    // ==========================================
    // 4. FILTERING / SEARCH TESTS
    // ==========================================

    @Test
    public void shouldFilterIngredientsByCalorieRangeIncludingBoundaries() {
        Ingredient itemA = new Ingredient(cucumber, 100.0); // 15.0 kcal
        Ingredient itemB = new Ingredient(tomato, 100.0);   // 18.0 kcal
        Ingredient itemC = new Ingredient(garlic, 100.0);   // 149.0 kcal

        salad.addIngredient(itemA);
        salad.addIngredient(itemB);
        salad.addIngredient(itemC);

        // Act: Filter between 15.0 and 50.0 kcal
        // This must include Cucumber (15.0 - exact boundary) and Tomato (18.0), but exclude Garlic (149.0)
        List<Ingredient> result = salad.findIngredientsByCalorieRange(15.0, 50.0);

        assertEquals(2, result.size(), "Filter should capture exactly two ingredients.");
        assertTrue(result.stream().anyMatch(i -> i.getVegetable().getName().equals("Cucumber")), "Boundary value 15.0 kcal was missed.");
        assertTrue(result.stream().anyMatch(i -> i.getVegetable().getName().equals("Tomato")));
        assertFalse(result.stream().anyMatch(i -> i.getVegetable().getName().equals("Garlic")), "Garlic should have been filtered out.");
    }

    @Test
    public void shouldReturnEmptyListWhenNoIngredientsMatchRange() {
        salad.addIngredient(new Ingredient(tomato, 100.0)); // 18.0 kcal

        // Act: Search in a range where nothing exists
        List<Ingredient> result = salad.findIngredientsByCalorieRange(500.0, 600.0);

        assertNotNull(result, "Filter method should return an empty list object, never null.");
        assertTrue(result.isEmpty(), "Result list should contain zero items for unmatched ranges.");
    }
}