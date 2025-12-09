package com.esp32monitor.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * DatabaseConnection - Enhanced Singleton Pattern
 * Updated schema dengan servo_mode column
 */
public class DatabaseConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/esp32_monitoring";
    private static final String USER = "root";
    private static final String PASSWORD = ""; // Ganti dengan password MySQL Anda

    private static Connection connection = null;
    private static int connectionCount = 0;
    private static LocalDateTime lastConnectionTime = null;

    private DatabaseConnection() {
        // Prevent instantiation
    }

    public static synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                Class.forName("com.mysql.cj.jdbc.Driver");
                
                String fullURL = URL + 
                    "?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
                connection = DriverManager.getConnection(fullURL, USER, PASSWORD);
                
                connectionCount++;
                lastConnectionTime = LocalDateTime.now();
                
                System.out.println("✓ Database connected successfully!");
                System.out.println("  Connection #" + connectionCount + " at " + 
                    formatDateTime(lastConnectionTime));
                
                connection.setAutoCommit(true);
                initializeSchema();
            }
        } catch (SQLException e) {
            System.err.println("✗ Database connection failed: " + e.getMessage());
            e.printStackTrace();
        } catch (ClassNotFoundException e) {
            System.err.println("✗ MySQL JDBC Driver not found: " + e.getMessage());
            System.err.println("  Make sure mysql-connector-java is in your classpath");
            e.printStackTrace();
        }
        return connection;
    }

    /**
     * Initialize database schema dengan servo_mode column
     */
    private static void initializeSchema() {
        try (Statement stmt = connection.createStatement()) {
            String checkTable = "SHOW TABLES LIKE 'sensor_data'";
            var rs = stmt.executeQuery(checkTable);
            
            if (!rs.next()) {
                System.out.println("  Creating sensor_data table...");
                String createTable = """
                    CREATE TABLE sensor_data (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        temperature FLOAT NOT NULL,
                        humidity FLOAT NOT NULL,
                        ldr_value INT NOT NULL DEFAULT 0,
                        led_status VARCHAR(10) DEFAULT 'OFF',
                        led_mode VARCHAR(10) DEFAULT 'AUTO',
                        servo_status VARCHAR(10) DEFAULT 'OFF',
                        servo_mode VARCHAR(10) DEFAULT 'MANUAL',
                        timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        INDEX idx_timestamp (timestamp),
                        INDEX idx_temperature (temperature),
                        INDEX idx_humidity (humidity)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                    """;
                stmt.executeUpdate(createTable);
                System.out.println("✓ Table created successfully");
            } else {
                // Check if servo_mode column exists
                checkAndAddServoModeColumn(stmt);
            }
        } catch (SQLException e) {
            System.err.println("  Schema initialization warning: " + e.getMessage());
        }
    }

    /**
     * Check and add servo_mode column if it doesn't exist
     */
    private static void checkAndAddServoModeColumn(Statement stmt) {
        try {
            String checkColumn = """
                SELECT COLUMN_NAME 
                FROM INFORMATION_SCHEMA.COLUMNS 
                WHERE TABLE_SCHEMA = 'esp32_monitoring' 
                AND TABLE_NAME = 'sensor_data' 
                AND COLUMN_NAME = 'servo_mode'
                """;
            
            var rs = stmt.executeQuery(checkColumn);
            
            if (!rs.next()) {
                System.out.println("  Adding servo_mode column...");
                String addColumn = """
                    ALTER TABLE sensor_data 
                    ADD COLUMN servo_mode VARCHAR(10) DEFAULT 'MANUAL' AFTER servo_status
                    """;
                stmt.executeUpdate(addColumn);
                System.out.println("✓ servo_mode column added successfully");
            }
        } catch (SQLException e) {
            System.err.println("  Error checking/adding servo_mode column: " + e.getMessage());
        }
    }

    public static synchronized void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                connection = null;
                System.out.println("✓ Database connection closed");
                System.out.println("  Total connections made: " + connectionCount);
            }
        } catch (SQLException e) {
            System.err.println("✗ Error closing connection: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static boolean testConnection() {
        try {
            Connection conn = getConnection();
            if (conn != null && !conn.isClosed()) {
                Statement stmt = conn.createStatement();
                stmt.executeQuery("SELECT 1");
                stmt.close();
                System.out.println("✓ Database connection test: SUCCESS");
                return true;
            }
        } catch (SQLException e) {
            System.err.println("✗ Database connection test: FAILED");
            System.err.println("  Error: " + e.getMessage());
        }
        return false;
    }

    public static String getConnectionStats() {
        return String.format(
            "Connection Stats: Total=%d, Last Connected=%s, Status=%s",
            connectionCount,
            lastConnectionTime != null ? formatDateTime(lastConnectionTime) : "Never",
            isConnected() ? "ACTIVE" : "CLOSED"
        );
    }

    public static boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public static void reconnect() {
        System.out.println("⟳ Reconnecting to database...");
        closeConnection();
        getConnection();
    }

    public static void printDatabaseInfo() {
        try (Connection conn = getConnection()) {
            if (conn != null) {
                var metaData = conn.getMetaData();
                System.out.println("\n╔════════════════════════════════════════════════╗");
                System.out.println("║           DATABASE INFORMATION                 ║");
                System.out.println("╚════════════════════════════════════════════════╝");
                System.out.println("  Database Product: " + metaData.getDatabaseProductName());
                System.out.println("  Database Version: " + metaData.getDatabaseProductVersion());
                System.out.println("  Driver Name: " + metaData.getDriverName());
                System.out.println("  Driver Version: " + metaData.getDriverVersion());
                System.out.println("  URL: " + URL);
                System.out.println("  User: " + USER);
                System.out.println("════════════════════════════════════════════════\n");
            }
        } catch (SQLException e) {
            System.err.println("✗ Cannot retrieve database info: " + e.getMessage());
        }
    }

    private static String formatDateTime(LocalDateTime dateTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return dateTime.format(formatter);
    }

    public static String getURL() { return URL; }
    public static String getUser() { return USER; }
    public static int getConnectionCount() { return connectionCount; }
}