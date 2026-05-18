package ua.lpnu.chef.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.lpnu.chef.model.Ingredient;
import ua.lpnu.chef.model.Vegetable;
import ua.lpnu.chef.model.Salad;
import ua.lpnu.chef.repository.DatabaseManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Service class responsible for managing the vegetable catalog and handling business logic.
 * Integrates SQLite database interaction and logging as per requirements.
 */
public class ChefService {
    private static final Logger logger = LoggerFactory.getLogger(ChefService.class);
    private static final String DB_URL = "jdbc:sqlite:chef_salad.db";

    /**
     * Loads the catalog of available vegetables from the SQLite database.
     * @return List of vegetables available for salad making.
     */
    public List<Vegetable> loadVegetableCatalog() {
        List<Vegetable> catalog = new ArrayList<>();
        String sql = "SELECT id, name, category, calories_per_100g, price_per_kg FROM vegetables";

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Vegetable veg = new Vegetable(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("category"),
                        rs.getDouble("calories_per_100g"),
                        rs.getDouble("price_per_kg")
                );
                catalog.add(veg);
            }
            logger.info("Successfully loaded {} vegetables from the catalog.", catalog.size());

        } catch (SQLException e) {
            logger.error("Critical database error while loading catalog: {}", e.getMessage());
            sendCriticalErrorEmail(e.getMessage());
        }

        return catalog;
    }

    /**
     * Sends an email notification when a critical system error occurs.
     * Requirement: Critical errors must be sent to email.
     */
    private void sendCriticalErrorEmail(String errorMessage) {
        // This is a placeholder for JavaMail API implementation
        // It will be triggered when the database is unreachable or corrupted
        logger.warn("Simulating email notification: Critical error detected - {}", errorMessage);
    }

    /**
     * Initializes the database with a table structure if it doesn't exist.
     */
    public void initializeDatabase() {
        // Enable foreign key support in SQLite
        String enableForeignKeys = "PRAGMA foreign_keys = ON;";

        String createVegetablesTable = """
            CREATE TABLE IF NOT EXISTS vegetables (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                calories_per_100g REAL NOT NULL,
                price_per_kg REAL NOT NULL
            );
            """;

        String createSaladsTable = """
            CREATE TABLE IF NOT EXISTS salads (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL
            );
            """;

        String createIngredientsTable = """
            CREATE TABLE IF NOT EXISTS salad_ingredients (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                salad_id INTEGER NOT NULL,
                vegetable_id INTEGER NOT NULL,
                weight REAL NOT NULL,
                FOREIGN KEY (salad_id) REFERENCES salads(id) ON DELETE CASCADE,
                FOREIGN KEY (vegetable_id) REFERENCES vegetables(id)
            );
            """;

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement()) {

            // Execute table creation scripts
            stmt.execute(enableForeignKeys);
            stmt.execute(createVegetablesTable);
            stmt.execute(createSaladsTable);
            stmt.execute(createIngredientsTable);

            logger.info("Database schema initialized successfully with all tables.");
        } catch (SQLException e) {
            logger.error("Failed to initialize database schema: {}", e.getMessage());
        }
    }

    public void addVegetable(Vegetable vegetable) {
        String sql = "INSERT INTO vegetables(name, category, calories_per_100g, price_per_kg) VALUES(?,?,?,?)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // Setting parameters for the query
            pstmt.setString(1, vegetable.getName());
            pstmt.setString(2, vegetable.getCategory());
            pstmt.setDouble(3, vegetable.getCaloriesPer100g());
            pstmt.setDouble(4, vegetable.getPricePerKg());

            pstmt.executeUpdate();

            // Requirement: Log main actions
            logger.info("Successfully added vegetable to database: {}", vegetable.getName());

        } catch (SQLException e) {
            // Requirement: Log exceptional situations
            logger.error("Error occurred while adding vegetable: {}", e.getMessage());
            sendCriticalErrorEmail(e.getMessage());
        }
    }

    public void deleteVegetable(int id) {
        String sql = "DELETE FROM vegetables WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                // Requirement: Log main actions
                logger.info("Successfully deleted vegetable with ID: {}", id);
            } else {
                logger.warn("Attempted to delete non-existent vegetable with ID: {}", id);
            }

        } catch (SQLException e) {
            // Requirement: Log exceptional situations
            logger.error("Error occurred while deleting vegetable: {}", e.getMessage());
            sendCriticalErrorEmail(e.getMessage());
        }
    }

    public void updateVegetable(Vegetable vegetable) {
        String sql = """
            UPDATE vegetables 
            SET name = ?, category = ?, calories_per_100g = ?, price_per_kg = ? 
            WHERE id = ?
            """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // Setting new values
            pstmt.setString(1, vegetable.getName());
            pstmt.setString(2, vegetable.getCategory());
            pstmt.setDouble(3, vegetable.getCaloriesPer100g());
            pstmt.setDouble(4, vegetable.getPricePerKg());

            // Specifying which row to update
            pstmt.setInt(5, vegetable.getId());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                // Requirement: Log main actions
                logger.info("Successfully updated vegetable with ID: {}", vegetable.getId());
            } else {
                logger.warn("No vegetable found with ID: {} to update", vegetable.getId());
            }

        } catch (SQLException e) {
            // Requirement: Log exceptional situations
            logger.error("Error occurred while updating vegetable: {}", e.getMessage());
            sendCriticalErrorEmail(e.getMessage());
        }
    }

    /**
     * Saves the salad and its ingredients into the database.
     * @return true if saved successfully, false if a database error occurs.
     */
    public boolean saveSalad(Salad salad) {
        String insertSaladQuery = "INSERT INTO salads (name) VALUES (?)";
        String insertIngredientQuery = "INSERT INTO salad_ingredients (salad_id, vegetable_id, weight) VALUES (?, ?, ?)";

        // Using try-with-resources for automatic connection management
        try (Connection conn = DatabaseManager.getConnection()) {
            // Disable auto-commit to run this as a single transaction
            conn.setAutoCommit(false);

            try (PreparedStatement saladStmt = conn.prepareStatement(insertSaladQuery, Statement.RETURN_GENERATED_KEYS)) {
                saladStmt.setString(1, salad.getName());
                saladStmt.executeUpdate();

                try (ResultSet generatedKeys = saladStmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        long saladId = generatedKeys.getLong(1);
                        salad.setId((int) saladId);

                        try (PreparedStatement ingStmt = conn.prepareStatement(insertIngredientQuery)) {
                            for (Ingredient ing : salad.getIngredients()) {
                                ingStmt.setLong(1, saladId);
                                ingStmt.setLong(2, ing.getVegetable().getId());
                                ingStmt.setDouble(3, ing.getWeight());
                                ingStmt.addBatch();
                            }
                            ingStmt.executeBatch();
                        }
                    }
                }

                conn.commit(); // Transaction success
                logger.info("Successfully saved salad '{}' to the database.", salad.getName());
                return true;

            } catch (SQLException e) {
                conn.rollback(); // Undo changes if batch execution fails
                throw e;
            }

        } catch (SQLException e) {
            logger.error("Failed to complete salad save transaction: {}", e.getMessage());
            // Return false so the UI layer knows that the database write failed
            return false;
        }
    }

    public List<Salad> loadSalads() {
        List<Salad> salads = new ArrayList<>();
        String sql = """
            SELECT s.id AS salad_id, s.name AS salad_name, 
                   v.id AS veg_id, v.name AS veg_name, v.category, 
                   v.calories_per_100g, v.price_per_kg, si.weight 
            FROM salads s
            LEFT JOIN salad_ingredients si ON s.id = si.salad_id
            LEFT JOIN vegetables v ON si.vegetable_id = v.id
            """;

        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            Salad currentSalad = null;
            while (rs.next()) {
                int saladId = rs.getInt("salad_id");

                // If it's a new salad ID, create a new Salad object
                if (currentSalad == null || currentSalad.getId() != saladId) {
                    currentSalad = new Salad(saladId, rs.getString("salad_name"));
                    salads.add(currentSalad);
                }

                // If there is an ingredient linked, reconstruct it and add to the salad
                int vegId = rs.getInt("veg_id");
                if (vegId != 0) {
                    Vegetable veg = new Vegetable(
                            vegId,
                            rs.getString("veg_name"),
                            rs.getString("category"),
                            rs.getDouble("calories_per_100g"),
                            rs.getDouble("price_per_kg")
                    );
                    Ingredient ingredient = new Ingredient(veg, rs.getDouble("weight"));
                    currentSalad.addIngredient(ingredient);
                }
            }
            logger.info("Successfully loaded {} salads from the database.", salads.size());

        } catch (SQLException e) {
            logger.error("Error occurred while loading salads: {}", e.getMessage());
            sendCriticalErrorEmail(e.getMessage());
        }
        return salads;
    }

    public void deleteSalad(int id) {
        String sql = "DELETE FROM salads WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                logger.info("Successfully deleted salad with ID: {}", id);
            } else {
                logger.warn("No salad found with ID: {} to delete", id);
            }

        } catch (SQLException e) {
            logger.error("Error occurred while deleting salad: {}", e.getMessage());
            sendCriticalErrorEmail(e.getMessage());
        }
    }
}