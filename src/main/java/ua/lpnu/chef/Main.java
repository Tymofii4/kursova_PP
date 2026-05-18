package ua.lpnu.chef;

/**
 * Visual launcher class required to bypass JavaFX runtime module restrictions.
 */
public class Main {
    public static void main(String[] args) {
        // Redirects the boot sequence to the true JavaFX Application class
        App.main(args);
    }
}