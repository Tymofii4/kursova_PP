package ua.lpnu.chef.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.lpnu.chef.model.Ingredient;
import ua.lpnu.chef.model.Salad;
import ua.lpnu.chef.model.Vegetable;
import ua.lpnu.chef.repository.DatabaseManager;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ChefServiceTest {
    private ChefService chefService;
    private static final String TEST_DB_FILE = "chef_salad_test.db";
    private static final String TEST_DB_URL = "jdbc:sqlite:" + TEST_DB_FILE;

    @BeforeEach
    public void setUp() {
        // Redirect production connections to our sandbox testing file
        DatabaseManager.setDatabaseUrl(TEST_DB_URL);
        chefService = new ChefService();

        // Build tables inside the fresh sandbox database
        chefService.initializeDatabase();
    }

    @AfterEach
    public void tearDown() {
        // Drop file locks and wipe the test database from the disk
        File testDb = new File(TEST_DB_FILE);
        if (testDb.exists()) {
            System.gc(); // Hint JVM to release SQLite file handles in Linux
            testDb.delete();
        }
        // Restore standard production DB fallback string
        DatabaseManager.setDatabaseUrl("jdbc:sqlite:chef_salad.db");
    }

    // ==========================================
    // 1. VEGETABLE CATALOG (CRUD) TESTS
    // ==========================================

    @Test
    public void shouldAddAndLoadVegetablesInCatalog() {
        // Arrange
        Vegetable carrot = new Vegetable(0, "Carrot", "Root", 41.0, 45.0);

        // Act
        chefService.addVegetable(carrot);
        List<Vegetable> catalog = chefService.loadVegetableCatalog();

        // Assert
        assertEquals(1, catalog.size(), "Catalog should contain exactly 1 vegetable.");
        assertEquals("Carrot", catalog.get(0).getName());
        assertEquals("Root", catalog.get(0).getCategory());
    }

    @Test
    public void shouldUpdateVegetableSuccessfully() {
        // Arrange: Insert initial item (SQLite generates ID = 1)
        Vegetable tomato = new Vegetable(0, "Tomato", "Fruit", 18.0, 120.0);
        chefService.addVegetable(tomato);

        // Act: Construct modified model mapping to ID = 1
        Vegetable updatedTomato = new Vegetable(1, "Premium Tomato", "Fruit", 20.0, 150.0);
        chefService.updateVegetable(updatedTomato);

        // Assert
        List<Vegetable> catalog = chefService.loadVegetableCatalog();
        assertEquals(1, catalog.size());
        assertEquals("Premium Tomato", catalog.get(0).getName(), "The vegetable name was not updated.");
        assertEquals(150.0, catalog.get(0).getPricePerKg(), 0.001);
    }

    @Test
    public void shouldDeleteVegetableFromCatalog() {
        // Arrange
        Vegetable onion = new Vegetable(0, "Onion", "Bulb", 40.0, 35.0);
        chefService.addVegetable(onion);

        // Act: Delete the inserted vegetable (ID = 1)
        chefService.deleteVegetable(1);

        // Assert
        List<Vegetable> catalog = chefService.loadVegetableCatalog();
        assertTrue(catalog.isEmpty(), "The vegetable catalog should be empty after deletion.");
    }

    // ==========================================
    // 2. SALAD RECIPES RELATIONAL TESTS
    // ==========================================

    @Test
    public void shouldSaveAndComplexLoadSaladWithIngredients() {
        // Arrange: Insert dependency vegetable first to satisfy foreign key constraints
        Vegetable pepper = new Vegetable(0, "Bell Pepper", "Fruit", 20.0, 180.0);
        chefService.addVegetable(pepper); // Assigned ID = 1

        // Fetch back pepper template from DB to get its verified persistent layout
        Vegetable dbPepper = chefService.loadVegetableCatalog().get(0);

        Salad salad = new Salad("Diet Salad");
        salad.addIngredient(new Ingredient(dbPepper, 250.0));

        // Act
        boolean saveResult = chefService.saveSalad(salad);
        List<Salad> loadedSalads = chefService.loadSalads();

        // Assert
        assertTrue(saveResult, "The multi-table batch transaction transaction failed.");
        assertEquals(1, loadedSalads.size(), "Database must contain exactly 1 salad object record.");

        Salad retrievedSalad = loadedSalads.get(0);
        assertEquals("Diet Salad", retrievedSalad.getName());
        assertEquals(1, retrievedSalad.getIngredients().size(), "The salad ingredients collection map failed to link via LEFT JOIN.");
        assertEquals("Bell Pepper", retrievedSalad.getIngredients().get(0).getVegetable().getName());
        assertEquals(250.0, retrievedSalad.getIngredients().get(0).getWeight(), 0.001);
    }

    @Test
    public void shouldDeleteSaladRecipeAndCascadeIngredients() {
        // Arrange
        Vegetable v = new Vegetable(0, "Cabbage", "Leafy", 25.0, 30.0);
        chefService.addVegetable(v);
        Vegetable dbVeg = chefService.loadVegetableCatalog().get(0);

        Salad salad = new Salad("Spring Salad");
        salad.addIngredient(new Ingredient(dbVeg, 150.0));
        chefService.saveSalad(salad); // Assigned Salad ID = 1

        // Act: Remove the salad recipe
        chefService.deleteSalad(1);

        // Assert
        List<Salad> saladsList = chefService.loadSalads();
        assertTrue(saladsList.isEmpty(), "Salads table should retain 0 records after explicit removal operations.");
    }
}