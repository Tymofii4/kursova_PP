package ua.lpnu.chef.gui;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.lpnu.chef.model.Ingredient;
import ua.lpnu.chef.model.Salad;
import ua.lpnu.chef.model.Vegetable;
import ua.lpnu.chef.service.ChefService;

import java.util.List;

/**
 * Controller class that binds the main_view.fxml UI components with the core business logic.
 * Handles user interactions, data binding, and input verification.
 */
public class MainController {
    private static final Logger logger = LoggerFactory.getLogger(MainController.class);

    private final ChefService chefService = new ChefService();
    private final Salad currentSalad = new Salad("Chef's Choice Salad");

    // ObservableLists automatically update the UI components when data changes
    private final ObservableList<Vegetable> catalogList = FXCollections.observableArrayList();
    private final ObservableList<Ingredient> saladList = FXCollections.observableArrayList();

    // FXML UI Elements binding
    @FXML private TableView<Vegetable> catalogTable;
    @FXML private TableColumn<Vegetable, String> catNameCol;
    @FXML private TableColumn<Vegetable, String> catCategoryCol;
    @FXML private TableColumn<Vegetable, Double> catCalorieCol;
    @FXML private TableColumn<Vegetable, Double> catPriceCol;

    @FXML private TableView<Ingredient> saladTable;
    @FXML private TableColumn<Ingredient, String> saladNameCol;
    @FXML private TableColumn<Ingredient, Double> saladWeightCol;
    @FXML private TableColumn<Ingredient, Double> saladCalorieCol;
    @FXML private TableColumn<Ingredient, Double> saladPriceCol;

    @FXML private TextField weightField;
    @FXML private Label totalCaloriesLabel;
    @FXML private Label totalCostLabel;

    @FXML private TextField newNameField;
    @FXML private TextField newCategoryField;
    @FXML private TextField newCalorieField;
    @FXML private TextField newPriceField;
    @FXML private ComboBox<Salad> savedSaladsCombo;
    private final ObservableList<Salad> savedSaladsList = FXCollections.observableArrayList();
    @FXML private TextField minCalorieField;
    @FXML private TextField maxCalorieField;

    /**
     * Automatically called by JavaFX after the FXML file is loaded.
     * Sets up data factories and populates initial values.
     */
    @FXML
    public void initialize() {
        logger.info("Initializing UI Tables and connecting cell value factories.");

        // 1. Ensure database tables exist
        chefService.initializeDatabase();

        // 2. Populate with initial data if the catalog is empty
        if (chefService.loadVegetableCatalog().isEmpty()) {
            logger.info("Database is empty. Seeding initial vegetable catalog...");
            chefService.addVegetable(new Vegetable("Tomato", "Fruit Vegetable", 18.0, 120.0));
            chefService.addVegetable(new Vegetable("Carrot", "Root Vegetable", 41.0, 30.0));
            chefService.addVegetable(new Vegetable("Cucumber", "Fruit Vegetable", 15.0, 95.0));
            chefService.addVegetable(new Vegetable("Cabbage", "Leafy Green", 25.0, 25.0));
            chefService.addVegetable(new Vegetable("Onion", "Bulb Vegetable", 40.0, 28.0));
        }

        // Map model properties to table columns
        catNameCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getName()));
        catCategoryCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCategory()));
        catCalorieCol.setCellValueFactory(cellData -> new SimpleDoubleProperty(cellData.getValue().getCaloriesPer100g()).asObject());
        catPriceCol.setCellValueFactory(cellData -> new SimpleDoubleProperty(cellData.getValue().getPricePerKg()).asObject());

        saladNameCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getVegetable().getName()));
        saladWeightCol.setCellValueFactory(cellData -> new SimpleDoubleProperty(cellData.getValue().getWeight()).asObject());
        saladCalorieCol.setCellValueFactory(cellData -> new SimpleDoubleProperty(cellData.getValue().calculateCalories()).asObject());
        saladPriceCol.setCellValueFactory(cellData -> new SimpleDoubleProperty(cellData.getValue().calculatePrice()).asObject());

        // Bind data lists to the actual UI tables
        catalogTable.setItems(catalogList);
        saladTable.setItems(saladList);

        // Load content from SQLite database
        refreshCatalog();

        // Listen for selection changes in the catalog table to auto-fill the management form
        catalogTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                newNameField.setText(newValue.getName());
                newCategoryField.setText(newValue.getCategory());
                newCalorieField.setText(String.valueOf(newValue.getCaloriesPer100g()));
                newPriceField.setText(String.valueOf(newValue.getPricePerKg()));
            }
        });

        // Bind the saved salads list to the ComboBox
        savedSaladsCombo.setItems(savedSaladsList);

        // Configure ComboBox to display only the Salad's name property
        savedSaladsCombo.setConverter(new javafx.util.StringConverter<Salad>() {
            @Override
            public String toString(Salad salad) {
                return salad == null ? "" : salad.getName();
            }
            @Override
            public Salad fromString(String string) {
                return null; // Not required for read-only selection
            }
        });

        // Load initial list of saved salads from DB
        refreshSavedSalads();
    }

    /**
     * Triggered when the user clicks the "Add to Salad" button.
     */
    @FXML
    private void handleAddToSalad() {
        Vegetable selectedVegetable = catalogTable.getSelectionModel().getSelectedItem();

        if (selectedVegetable == null) {
            showAlert("Selection Error", "Please select a vegetable from the catalog first.");
            return;
        }

        String weightText = weightField.getText();
        if (weightText == null || weightText.trim().isEmpty()) {
            showAlert("Input Error", "Please enter the weight in grams.");
            return;
        }

        try {
            double weight = Double.parseDouble(weightText);
            if (weight <= 0) {
                showAlert("Input Error", "Weight must be a positive number.");
                return;
            }

            // Create new ingredient and add to business logic object
            Ingredient ingredient = new Ingredient(selectedVegetable, weight);
            currentSalad.addIngredient(ingredient);

            // Sync with UI table list
            saladList.add(ingredient);

            updateSummaryLabels();
            weightField.clear();
            logger.info("Added {} grams of {} to the salad.", weight, selectedVegetable.getName());

        } catch (NumberFormatException e) {
            showAlert("Format Error", "Please enter a valid numeric value for weight.");
        }
    }

    /**
     * Triggered when the user clicks the "Remove Selected" button.
     */
    @FXML
    private void handleRemoveFromSalad() {
        Ingredient selectedIngredient = saladTable.getSelectionModel().getSelectedItem();

        if (selectedIngredient == null) {
            showAlert("Selection Error", "Please select an ingredient from the salad to remove.");
            return;
        }

        currentSalad.getIngredients().remove(selectedIngredient);
        saladList.remove(selectedIngredient);
        updateSummaryLabels();
        logger.info("Removed {} from the current salad layout.", selectedIngredient.getVegetable().getName());
    }

    /**
     * Triggered when clicking "Save Recipe". Prompt user for a custom name via TextInputDialog.
     * Verifies if the database transaction actually succeeded before displaying success prompts.
     */
    @FXML
    private void handleSaveSalad() {
        if (currentSalad.getIngredients().isEmpty()) {
            showAlert("Validation Error", "Cannot save an empty salad recipe.");
            return;
        }

        TextInputDialog dialog = new TextInputDialog("My Custom Salad");
        dialog.setTitle("Save Salad Recipe");
        dialog.setHeaderText("Give a unique name to your creation:");
        dialog.setContentText("Salad Name:");

        java.util.Optional<String> result = dialog.showAndWait();

        if (result.isPresent()) {
            String saladName = result.get().trim();
            if (saladName.isEmpty()) {
                showAlert("Validation Error", "Salad name cannot be empty.");
                return;
            }

            currentSalad.setName(saladName);

            // FIX: Check the boolean response from the business logic layer
            boolean isSaved = chefService.saveSalad(currentSalad);

            if (isSaved) {
                refreshSavedSalads();
                // Show standard informational popup
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Success");
                alert.setHeaderText(null);
                alert.setContentText("Salad recipe '" + saladName + "' saved successfully!");
                alert.showAndWait();
            } else {
                // If database writing failed (e.g. locked file via chmod)
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Database Error");
                alert.setHeaderText("Critical Write Failure");
                alert.setContentText("Could not save the recipe. The database storage is currently unavailable.");
                alert.showAndWait();
            }
        }
    }

    /**
     * Triggered when clicking "Load". Clears current scratchpad and populates it with chosen recipe.
     */
    @FXML
    private void handleLoadSalad() {
        Salad selectedRecipe = savedSaladsCombo.getSelectionModel().getSelectedItem();

        if (selectedRecipe == null) {
            showAlert("Selection Error", "Please select a saved recipe from the dropdown menu.");
            return;
        }

        // Clear existing working instance state
        currentSalad.getIngredients().clear();
        saladList.clear();

        // Transfer database entity variables into active runtime object
        currentSalad.setId(selectedRecipe.getId());
        currentSalad.setName(selectedRecipe.getName());

        for (Ingredient ing : selectedRecipe.getIngredients()) {
            currentSalad.addIngredient(ing);
            saladList.add(ing);
        }

        updateSummaryLabels();
        logger.info("Loaded salad recipe ID: {} into active memory.", selectedRecipe.getId());
    }

    /**
     * Triggered when clicking "Delete Recipe". Removes selected salad from SQLite database.
     */
    @FXML
    private void handleDeleteSalad() {
        Salad selectedRecipe = savedSaladsCombo.getSelectionModel().getSelectedItem();

        if (selectedRecipe == null) {
            showAlert("Selection Error", "Please select a recipe from the dropdown to delete.");
            return;
        }

        chefService.deleteSalad(selectedRecipe.getId());
        logger.info("Deleted salad recipe ID: {} from DB.", selectedRecipe.getId());

        refreshSavedSalads();

        // If the deleted salad was currently open, reset the workspace view
        if (currentSalad.getId() == selectedRecipe.getId()) {
            currentSalad.getIngredients().clear();
            currentSalad.setId(0);
            currentSalad.setName("Chef's Choice Salad");
            saladList.clear();
            updateSummaryLabels();
        }
    }

    /**
     * Helper to reload all recipes from SQLite into the ComboBox selector.
     */
    private void refreshSavedSalads() {
        savedSaladsList.clear();
        List<Salad> dbSalads = chefService.loadSalads();
        savedSaladsList.addAll(dbSalads);
    }

    /**
     * Fetches fresh records from the database and syncs the catalog view.
     */
    private void refreshCatalog() {
        catalogList.clear();
        List<Vegetable> dbVegetables = chefService.loadVegetableCatalog();
        catalogList.addAll(dbVegetables);
    }

    /**
     * Recalculates total values and rewrites bottom summary indicators.
     */
    private void updateSummaryLabels() {
        double totalCalories = currentSalad.calculateTotalCalories();
        double totalCost = saladList.stream().mapToDouble(Ingredient::calculatePrice).sum();

        totalCaloriesLabel.setText(String.format("%.2f kcal", totalCalories));
        totalCostLabel.setText(String.format("%.2f UAH", totalCost));
    }

    /**
     * Utility method for displaying warning alerts to the end-user.
     */
    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    @FXML
    private void handleCreateVegetable() {
        String name = newNameField.getText();
        String category = newCategoryField.getText();
        String calorieText = newCalorieField.getText();
        String priceText = newPriceField.getText();

        // Validate text input inputs are not empty
        if (name == null || name.trim().isEmpty() ||
                category == null || category.trim().isEmpty() ||
                calorieText == null || calorieText.trim().isEmpty() ||
                priceText == null || priceText.trim().isEmpty()) {

            showAlert("Validation Error", "All fields are required to create a new vegetable.");
            return;
        }

        try {
            double calories = Double.parseDouble(calorieText);
            double price = Double.parseDouble(priceText);

            if (calories < 0 || price < 0) {
                showAlert("Validation Error", "Calories and price metrics cannot be negative values.");
                return;
            }

            // Construct new domain model entity without ID (SQLite will generate it automatically)
            Vegetable newVegetable = new Vegetable(name.trim(), category.trim(), calories, price);

            // Execute business logic layer to write into the DB
            chefService.addVegetable(newVegetable);
            logger.info("User created a new catalog item via GUI: {}", name);

            // Sync visual tables with actual database records
            refreshCatalog();

            // Clear input fields for future entries
            newNameField.clear();
            newCategoryField.clear();
            newCalorieField.clear();
            newPriceField.clear();

        } catch (NumberFormatException e) {
            showAlert("Format Error", "Please enter valid numeric parameters for calories and pricing fields.");
        }
    }

    /**
     * Triggered when the user clicks the "Delete Selected" button.
     */
    @FXML
    private void handleDeleteVegetable() {
        Vegetable selectedVegetable = catalogTable.getSelectionModel().getSelectedItem();

        if (selectedVegetable == null) {
            showAlert("Selection Error", "Please select a vegetable from the catalog to delete.");
            return;
        }

        chefService.deleteVegetable(selectedVegetable.getId());
        logger.info("User deleted vegetable item ID: {} via GUI", selectedVegetable.getId());

        // FIX: Force reload everything to update references in memory
        refreshCatalog();
        refreshSavedSalads(); // Re-fetch recipes from DB so deleted items drop out or cause cascades

        newNameField.clear();
        newCategoryField.clear();
        newCalorieField.clear();
        newPriceField.clear();
    }

    /**
     * Triggered when the user clicks the "Update Selected" button.
     */
    @FXML
    private void handleUpdateVegetable() {
        Vegetable selectedVegetable = catalogTable.getSelectionModel().getSelectedItem();

        if (selectedVegetable == null) {
            showAlert("Selection Error", "Please select a vegetable from the table that you wish to update.");
            return;
        }

        String name = newNameField.getText();
        String category = newCategoryField.getText();
        String calorieText = newCalorieField.getText();
        String priceText = newPriceField.getText();

        if (name == null || name.trim().isEmpty() ||
                category == null || category.trim().isEmpty() ||
                calorieText == null || calorieText.trim().isEmpty() ||
                priceText == null || priceText.trim().isEmpty()) {

            showAlert("Validation Error", "All fields must be filled out to execute an update.");
            return;
        }

        try {
            double calories = Double.parseDouble(calorieText);
            double price = Double.parseDouble(priceText);

            if (calories < 0 || price < 0) {
                showAlert("Validation Error", "Metrics cannot be negative.");
                return;
            }

            Vegetable updatedVegetable = new Vegetable(
                    selectedVegetable.getId(),
                    name.trim(),
                    category.trim(),
                    calories,
                    price
            );

            chefService.updateVegetable(updatedVegetable);
            logger.info("User updated vegetable record ID: {}", selectedVegetable.getId());

            // FIX: Refresh both layout components simultaneously
            refreshCatalog();       // Updates left table view
            refreshSavedSalads();   // Updates the ComboBox dropdown with fresh DB entities

            // Optional: If edited item is in the current workspace, update right table visually
            saladTable.refresh();
            updateSummaryLabels();

            newNameField.clear();
            newCategoryField.clear();
            newCalorieField.clear();
            newPriceField.clear();

        } catch (NumberFormatException e) {
            showAlert("Format Error", "Please verify numerical inputs for calories and pricing.");
        }
    }

    /**
     * Triggered when clicking the "Filter" button.
     * Invokes core business logic to filter current salad ingredients within a calorie range.
     * Logs validation failures as WARN and successful operations as INFO.
     */
    @FXML
    private void handleFilterIngredients() {
        String minText = minCalorieField.getText();
        String maxText = maxCalorieField.getText();

        // 1. Validation: Empty fields
        if (minText == null || minText.trim().isEmpty() ||
                maxText == null || maxText.trim().isEmpty()) {

            logger.warn("Calorie filter skipped: one or both input fields are empty.");
            showAlert("Validation Error", "Please input both minimum and maximum calorie thresholds.");
            return;
        }

        try {
            double min = Double.parseDouble(minText);
            double max = Double.parseDouble(maxText);

            // 2. Validation: Negative numbers
            if (min < 0 || max < 0) {
                logger.warn("Validation failure: Calorie bounds cannot be negative (min: {}, max: {}).", min, max);
                showAlert("Validation Error", "Calorie values cannot be negative.");
                return;
            }

            // 3. Validation: Min exceeds Max
            if (min > max) {
                logger.warn("Validation failure: Minimum bound exceeds maximum bound (min: {} > max: {}).", min, max);
                showAlert("Validation Error", "Minimum calorie value cannot exceed maximum calorie value.");
                return;
            }

            // If all checks pass – execute standard flow
            List<Ingredient> filteredResult = currentSalad.findIngredientsByCalorieRange(min, max);

            saladList.clear();
            saladList.addAll(filteredResult);

            logger.info("Applied calorie filter [{} - {} kcal]. Found {} items.", min, max, filteredResult.size());

        } catch (NumberFormatException e) {
            // 4. Validation: Text instead of numbers
            logger.warn("Format error: User entered non-numeric values for calorie range (min: '{}', max: '{}').", minText, maxText);
            showAlert("Format Error", "Please supply valid numeric values for the calorie range.");
        }
    }

    /**
     * Triggered when clicking the "Reset" button.
     * Clears filter text bounds and restores the full composition view.
     */
    @FXML
    private void handleResetFilter() {
        minCalorieField.clear();
        maxCalorieField.clear();

        // Restore all items from the true domain model data state
        saladList.clear();
        saladList.addAll(currentSalad.getIngredients());

        logger.info("Calorie filter cleared by user.");
    }

    /**
     * Triggered when clicking the "Sort by Kcal" button.
     * Sorts ingredients inside the active salad and refreshes the table display.
     */
    @FXML
    private void handleSortIngredients() {
        if (currentSalad.getIngredients().isEmpty()) {
            showAlert("Action Error", "Cannot sort an empty salad structure.");
            return;
        }

        // Use standard lambda comparator based on calculated calories per portion
        currentSalad.sortIngredients((i1, i2) -> Double.compare(i1.calculateCalories(), i2.calculateCalories()));

        // Push sorted array back into the JavaFX ObservableList container
        saladList.clear();
        saladList.addAll(currentSalad.getIngredients());

        logger.info("Active salad layout sorted by total calories ascending.");
    }
}