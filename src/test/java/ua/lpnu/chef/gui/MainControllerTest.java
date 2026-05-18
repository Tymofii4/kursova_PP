package ua.lpnu.chef.gui;

import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;
import ua.lpnu.chef.App;
import ua.lpnu.chef.model.Vegetable;
import ua.lpnu.chef.repository.DatabaseManager;
import ua.lpnu.chef.service.ChefService;

import java.io.File;

import static org.testfx.api.FxAssert.verifyThat;
import static org.testfx.matcher.base.NodeMatchers.isVisible;

public class MainControllerTest extends ApplicationTest {

    private static final String TEST_DB_FILE = "chef_salad_gui_test.db";
    private static final String TEST_DB_URL = "jdbc:sqlite:" + TEST_DB_FILE;
    private ChefService chefService;

    /**
     * Runs BEFORE the JavaFX window initializes.
     * Forces the configuration manager to target the clean sandbox database file.
     */
    @BeforeEach
    public void configureTestEnvironment() {
        DatabaseManager.setDatabaseUrl(TEST_DB_URL);
        chefService = new ChefService();

        // Ensure we wipe and recreate tables so old test data doesn't accumulate
        chefService.initializeDatabase();

        // SEED DATA: Manually insert a guaranteed Tomato so our GUI test always has an item to click on
        Vegetable seedTomato = new Vegetable(0, "Tomato", "Fruit", 18.0, 120.0);
        chefService.addVegetable(seedTomato);
    }

    /**
     * Automatically triggered by TestFX to spin up the real graphical user interface layout.
     */
    @Override
    public void start(Stage stage) throws Exception {
        new App().start(stage);
    }

    /**
     * Runs AFTER each individual test case finishes execution. Closes connections and deletes the temporary file.
     */
    @AfterEach
    public void cleanUpSandbox() {
        File testDb = new File(TEST_DB_FILE);
        if (testDb.exists()) {
            System.gc(); // Hint Linux OS to drop active SQLite file descriptors safely
            testDb.delete();
        }
        // Restore standard operating parameters for everyday runs
        DatabaseManager.setDatabaseUrl("jdbc:sqlite:chef_salad.db");
    }

    // ==========================================
    // GRAPHICAL TEST CASES
    // ==========================================

    @Test
    public void shouldAddIngredientToSaladSuccessfully() {
        String targetVegetable = "Tomato";

        // Act: Robot interacts with the fresh sandbox data rendered inside the table
        clickOn(targetVegetable);
        clickOn("#weightField").write("200");
        clickOn("Add to Salad");

        // Assert: Confirm UI state transitioned properly
        verifyThat("#saladTable", isVisible());
        verifyThat("#saladTable", (javafx.scene.control.TableView<?> table) -> {
            return !table.getItems().isEmpty();
        });
    }

    @Test
    public void shouldShowErrorAlertWhenCalorieFilterInputIsInvalid() {
        // Arrange & Act
        clickOn("#minCalorieField").write("abc");
        clickOn("#maxCalorieField").write("100");
        clickOn("Filter");

        // Assert: Ensure the dialog layer popped up over the main application screen
        verifyThat(".dialog-pane", isVisible());
        verifyThat(".dialog-pane", (javafx.scene.control.DialogPane pane) -> {
            return pane.getContentText().contains("Please supply valid numeric values");
        });

        // Dismiss alert to release execution focus
        clickOn(".dialog-pane .button");
    }

    /**
     * Tests the creation of a new vegetable through the left-side input form.
     * Verifies that entering details and clicking the add button properly
     * updates the UI catalog TableView using the sandbox database.
     */
    @Test
    public void shouldCreateNewVegetableViaGuiSuccessfully() {
        // Arrange: Define the unique parameters of our test target
        String vegetableName = "Avocado";

        // Act: Robot types data into the text fields one by one using their fx:id
        clickOn("#newNameField").write(vegetableName);
        clickOn("#newCategoryField").write("Exotic Fruit");
        clickOn("#newCalorieField").write("160");
        clickOn("#newPriceField").write("350");

        // Click the button responsible for adding the item to the database.
        // (Make sure this text matches your button exactly, e.g., "Add Vegetable" or "Create")
        clickOn("Save New");

        // Assert: Check if the left catalog table layout processed the operation
        verifyThat("#catalogTable", isVisible());

        // Check if our freshly created Avocado object is now visible inside the TableView cells
        verifyThat("#catalogTable", (javafx.scene.control.TableView<Vegetable> table) -> {
            return table.getItems().stream()
                    .anyMatch(veg -> veg.getName().equals(vegetableName));
        });
    }

    /**
     * Tests the removal of a vegetable from the catalog layout.
     * Selects the pre-seeded item, triggers the deletion action via its fx:id,
     * and asserts that the row disappears from the TableView collection map.
     */
    @Test
    public void shouldDeleteVegetableViaGuiSuccessfully() {
        // Arrange: "Tomato" is automatically injected by the configureTestEnvironment() setup method
        String targetVegetable = "Tomato";

        // Act: Click directly on the "Tomato" cell to select that row in the catalog
        clickOn(targetVegetable);

        // Click the delete action button using its unique internal fx:id identifier.
        // (Verify your main.fxml to ensure the button's fx:id matches #deleteVegetableButton)
        clickOn("Delete Selected");

        // Assert: Verify that the catalog table completely updated its content list
        verifyThat("#catalogTable", isVisible());

        // Ensure that "Tomato" can no longer be found inside any TableView item container
        verifyThat("#catalogTable", (javafx.scene.control.TableView<Vegetable> table) -> {
            return table.getItems().stream()
                    .noneMatch(veg -> veg.getName().equals(targetVegetable));
        });
    }

    /**
     * Tests the modification of an existing vegetable record within the catalog.
     * Selects the item, clears the auto-populated text fields, inputs updated metrics,
     * fires the update action button, and asserts that the changes reflect inside the TableView.
     */
    @Test
    public void shouldUpdateVegetableViaGuiSuccessfully() {
        // Arrange: "Tomato" is seeded. We will transform it into "Cherry Tomato"
        String initialVegetable = "Tomato";
        String updatedName = "Cherry Tomato";

        // Act: Click on the seeded Tomato row to select it and trigger field population
        clickOn(initialVegetable);

        // Target the name field, erase 20 characters of pre-populated text, and write the new name
        clickOn("#newNameField").eraseText(20).write(updatedName);

        // Target the price field, clear the old price, and set a new premium price tag
        clickOn("#newPriceField").eraseText(20).write("150");

        // Click the update button using its internal structural fx:id.
        // (Make sure to verify your main.fxml to ensure the button has fx:id="updateVegetableButton")
        clickOn("Update Selected");

        // Assert: Verify that the table view component correctly re-rendered the items
        verifyThat("#catalogTable", isVisible());

        // Assert that the old name "Tomato" is completely gone from the dataset
        verifyThat("#catalogTable", (javafx.scene.control.TableView<Vegetable> table) -> {
            return table.getItems().stream()
                    .noneMatch(veg -> veg.getName().equals(initialVegetable));
        });

        // Assert that the new name "Cherry Tomato" with its updated price successfully exists
        verifyThat("#catalogTable", (javafx.scene.control.TableView<Vegetable> table) -> {
            return table.getItems().stream()
                    .anyMatch(veg -> veg.getName().equals(updatedName) && veg.getPricePerKg() == 150.0);
        });
    }

    @Test
    public void shouldSaveSaladToSandboxDatabaseSuccessfully() {
        // Arrange: готуємо салат, щоб він не був порожнім
        clickOn("Tomato");
        clickOn("#weightField").write("150");
        clickOn("Add to Salad");

        // Act: відкриваємо вікно збереження
        clickOn("Save Recipe");

        // Перевіряємо наявність діалогу за його внутрішнім Header-текстом
        verifyThat("Give a unique name to your creation:", isVisible());

        // ОНОВЛЕННЯ 1: клікаємо в поле, стираємо дефолтний текст (із запасом на 30 символів)
        // і впевнено пишемо нашу чисту назву "test2"
        clickOn(".text-input").eraseText(30).write("test2");
        clickOn("OK");

        // ОНОВЛЕННЯ 2: перевіряємо РЕАЛЬНИЙ текст повідомлення, який рендериться всередині сцени
        verifyThat("Salad recipe 'test2' saved successfully!", isVisible());

        // Фінальний клік по кнопці OK у вікні успіху, щоб закрити його
        clickOn("OK");
    }
}