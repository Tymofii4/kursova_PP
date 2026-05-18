package ua.lpnu.chef.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Represents a Salad entity which consists of a collection of ingredients.
 * Implements core functionality for calorie calculation, sorting, and searching.
 */
public class Salad {
    private int id;
    private String name;
    private final List<Ingredient> ingredients;

    /**
     * Constructor for loading an existing salad from the database (includes an existing ID).
     */
    public Salad(int id, String name) {
        this.id = id;
        this.name = name;
        this.ingredients = new ArrayList<>();
    }

    /**
     * Constructor for creating a new salad before saving it to the database.
     */
    public Salad(String name) {
        this.name = name;
        this.ingredients = new ArrayList<>();
    }

    /**
     * Adds a new ingredient to the salad.
     */
    public void addIngredient(Ingredient ingredient) {
        this.ingredients.add(ingredient);
    }

    /**
     * Calculates the total energy value of the salad by summing up all ingredients.
     */
    public double calculateTotalCalories() {
        return ingredients.stream()
                .mapToDouble(Ingredient::calculateCalories)
                .sum();
    }

    /**
     * Sorts the ingredients list based on a custom comparator.
     */
    public void sortIngredients(Comparator<Ingredient> comparator) {
        ingredients.sort(comparator);
    }

    /**
     * Finds and returns ingredients that fall within the specified calorie range.
     */
    public List<Ingredient> findIngredientsByCalorieRange(double min, double max) {
        return ingredients.stream()
                .filter(i -> {
                    double calories = i.calculateCalories();
                    return calories >= min && calories <= max;
                })
                .collect(Collectors.toList());
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Ingredient> getIngredients() {
        return ingredients;
    }

    @Override
    public String toString() {
        return String.format("Salad{id=%d, name='%s', totalCalories=%.2f kcal}", id, name, calculateTotalCalories());
    }
}