package ua.lpnu.chef.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class IngredientTest {
    private Vegetable tomato;

    @BeforeEach
    public void setUp() {
        // Arrange: Create a standard vegetable blueprint using 'int' for the ID field
        // Parameters: int id, String name, String category, double caloriesPer100g, double pricePerKg
        tomato = new Vegetable(1, "Tomato", "Fruit Vegetable", 18.0, 120.0);
    }

    /**
     * Verifies that the calorie calculation scales correctly based on portion weight in grams.
     * Formula: weight * (caloriesPer100g / 100.0)
     */
    @Test
    public void shouldCalculateCaloriesBasedOnPortionWeight() {
        // Arrange: 150g of Tomato
        Ingredient ingredient = new Ingredient(tomato, 150.0);

        // Act: Calculate calories
        double actualCalories = ingredient.calculateCalories();

        // Assert: 18.0 kcal * (150g / 100g) = 27.0 kcal
        assertEquals(27.0, actualCalories, 0.001, "Ingredient calorie computation math mismatch.");
    }

    /**
     * Verifies that the cost calculation scales correctly based on weight relative to price per Kg.
     * Formula: weight * (pricePerKg / 1000.0)
     */
    @Test
    public void shouldCalculatePriceBasedOnPortionWeight() {
        // Arrange: 250g of Tomato (which is exactly 0.25 kg)
        Ingredient ingredient = new Ingredient(tomato, 250.0);

        // Act: Calculate total cost
        double actualPrice = ingredient.calculatePrice();

        // Assert: 120.0 UAH/kg * 0.25 kg = 30.0 UAH
        assertEquals(30.0, actualPrice, 0.001, "Ingredient price computation math mismatch.");
    }

    /**
     * Edge Case Test: Checks if the component handles an empty weight boundary condition safely.
     */
    @Test
    public void shouldHandleZeroWeightPortionGracefully() {
        // Arrange: 0 grams
        Ingredient zeroIngredient = new Ingredient(tomato, 0.0);

        // Assert: Output metrics must evaluate to zero without exceptions
        assertEquals(0.0, zeroIngredient.calculateCalories(), 0.001, "Zero weight should result in 0 calories.");
        assertEquals(0.0, zeroIngredient.calculatePrice(), 0.001, "Zero weight should result in 0 cost.");
    }
}