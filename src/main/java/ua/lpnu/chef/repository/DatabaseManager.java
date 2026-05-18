package ua.lpnu.chef.repository;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DatabaseManager {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseManager.class);
    private static String DB_URL = "jdbc:sqlite:chef_salad.db";

    // REPLACE THIS URL WITH YOUR ACTUAL HEALTHCHECKS.IO PING URL
    private static final String HC_FAIL_URL = "https://hc-ping.com/8aed3637-056b-4d18-8551-752ed72de3e3/fail";

    /**
     * Establishes a connection to the SQLite database.
     * Triggers an asynchronous alert to Healthchecks.io if connection fails.
     */
    public static Connection getConnection() throws SQLException {
        try {
            return DriverManager.getConnection(DB_URL);
        } catch (SQLException e) {
            logger.error("Critical database access error: {}", e.getMessage());

            // Trigger the alert immediately when OS access or file issues occur
            sendAlertNotification(e.getMessage());

            throw e;
        }
    }

    public static void setDatabaseUrl(String newUrl) {
        DB_URL = newUrl;
    }

    /**
     * Sends an asynchronous HTTP POST request to Healthchecks.io signaling a failure.
     * Uses Java standard HttpClient in a non-blocking background thread.
     */
    private static void sendAlertNotification(String errorMessage) {
        try {
            HttpClient client = HttpClient.newHttpClient();

            // Build the request pointing to the /fail endpoint
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(HC_FAIL_URL))
                    .header("Content-Type", "text/plain")
                    // Pass the actual SQL error message in the body so you can read it in the alert
                    .POST(HttpRequest.BodyPublishers.ofString("Database Crash Alert: " + errorMessage))
                    .build();

            // .sendAsync executes in the background without freezing the JavaFX GUI
            client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenRun(() -> System.out.println("[DevOps] Failure notification successfully dispatched to Healthchecks.io"))
                    .exceptionally(ex -> {
                        System.err.println("[DevOps] Failed to route alert packet: " + ex.getMessage());
                        return null;
                    });

        } catch (Exception ex) {
            System.err.println("[DevOps] Internal HTTP Client initialization failure: " + ex.getMessage());
        }
    }
}