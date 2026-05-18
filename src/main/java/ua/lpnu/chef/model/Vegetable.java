package ua.lpnu.chef.model;

/**
 * Represents a vegetable template in the catalog with a unique database identifier.
 */
public class Vegetable {
    private int id;
    private String name;
    private String category;
    private double caloriesPer100g;
    private double pricePerKg;

    /**
     * Constructor for objects loaded from the database (includes an existing ID).
     */
    public Vegetable(int id, String name, String category, double caloriesPer100g, double pricePerKg) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.caloriesPer100g = caloriesPer100g;
        this.pricePerKg = pricePerKg;
    }

    /**
     * Constructor for creating new objects before saving them to the database.
     */
    public Vegetable(String name, String category, double caloriesPer100g, double pricePerKg) {
        this.name = name;
        this.category = category;
        this.caloriesPer100g = caloriesPer100g;
        this.pricePerKg = pricePerKg;
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public double getCaloriesPer100g() {
        return caloriesPer100g;
    }

    public double getPricePerKg() {
        return pricePerKg;
    }

    @Override
    public String toString() {
        return String.format("Vegetable{id=%d, name='%s', category='%s', cal=%.1f}",
                id, name, category, caloriesPer100g);
    }
}