package ua.lpnu.chef.model;

public class Ingredient {
    private final Vegetable vegetable;
    private double weight; // Weight in grams

    public Ingredient(Vegetable vegetable, double weight) {
        this.vegetable = vegetable;
        this.weight = weight;
    }

    /**
     * Calculates the calorie content for this specific portion.
     */
    public double calculateCalories() {
        return (weight * vegetable.getCaloriesPer100g()) / 100.0;
    }

    /**
     * Calculates the price for this specific portion based on the price per kilogram.
     */
    public double calculatePrice() {
        return (weight * vegetable.getPricePerKg()) / 1000.0;
    }

    // Getters and Setters
    public Vegetable getVegetable() {
        return vegetable;
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        // Can be used to update weight via GUI
        this.weight = weight;
    }

    @Override
    public String toString() {
        return String.format("%s (%.1fg) - %.1f kcal | Cost: %.2f UAH",
                vegetable.getName(), weight, calculateCalories(), calculatePrice());
    }
}