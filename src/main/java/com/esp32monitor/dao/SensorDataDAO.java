package com.esp32monitor.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.esp32monitor.database.DatabaseConnection;
import com.esp32monitor.model.SensorData;

/**
 * SensorDataDAO - Updated dengan servo_mode support
 */
public class SensorDataDAO {

    /**
     * Insert data sensor dengan servo_mode
     */
    public boolean insertSensorData(SensorData data) {
        String query = """
            INSERT INTO sensor_data
            (temperature, humidity, ldr_value, led_status, led_mode, servo_status, servo_mode)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query, 
                 Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setFloat(1, data.getTemperature());
            stmt.setFloat(2, data.getHumidity());
            stmt.setInt(3, data.getLdrValue());
            stmt.setString(4, data.getLedStatus());
            stmt.setString(5, data.getLedMode());
            stmt.setString(6, data.getServoStatus());
            stmt.setString(7, data.getServoMode());  // TAMBAHAN BARU
            
            int rowsAffected = stmt.executeUpdate();
            
            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    data.setId(generatedKeys.getInt(1));
                }
                System.out.println("  Data saved [ID:" + data.getId() + "]: " + data.getSummary());
                
                if (data.hasWarning()) {
                    System.out.println(data.getWarningMessage());
                }
                return true;
            }
            return false;
            
        } catch (SQLException e) {
            System.err.println("✗ Error inserting sensor data: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Batch insert dengan servo_mode
     */
    public int insertBatchSensorData(List<SensorData> dataList) {
        String query = """
            INSERT INTO sensor_data
            (temperature, humidity, ldr_value, led_status, led_mode, servo_status, servo_mode)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        
        int successCount = 0;
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            conn.setAutoCommit(false);
            
            for (SensorData data : dataList) {
                stmt.setFloat(1, data.getTemperature());
                stmt.setFloat(2, data.getHumidity());
                stmt.setInt(3, data.getLdrValue());
                stmt.setString(4, data.getLedStatus());
                stmt.setString(5, data.getLedMode());
                stmt.setString(6, data.getServoStatus());
                stmt.setString(7, data.getServoMode());
                stmt.addBatch();
            }
            
            int[] results = stmt.executeBatch();
            conn.commit();
            
            for (int result : results) {
                if (result > 0) successCount++;
            }
            
            System.out.println("  Batch insert: " + successCount + "/" + dataList.size() + " records saved");
            conn.setAutoCommit(true);
            
        } catch (SQLException e) {
            System.err.println("✗ Error in batch insert: " + e.getMessage());
            e.printStackTrace();
        }
        
        return successCount;
    }

    public List<SensorData> getAllSensorData() {
        return getSensorDataWithLimit(100);
    }

    public List<SensorData> getSensorDataWithLimit(int limit) {
        List<SensorData> dataList = new ArrayList<>();
        String query = "SELECT * FROM sensor_data ORDER BY timestamp DESC LIMIT ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                SensorData data = mapResultSetToSensorData(rs);
                dataList.add(data);
            }
            
            System.out.println("  Retrieved " + dataList.size() + " records from database");
            
        } catch (SQLException e) {
            System.err.println("✗ Error retrieving sensor data: " + e.getMessage());
            e.printStackTrace();
        }
        
        return dataList;
    }

    public SensorData getLatestSensorData() {
        String query = "SELECT * FROM sensor_data ORDER BY timestamp DESC LIMIT 1";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            if (rs.next()) {
                return mapResultSetToSensorData(rs);
            }
            
        } catch (SQLException e) {
            System.err.println("✗ Error retrieving latest sensor data: " + e.getMessage());
            e.printStackTrace();
        }
        
        return null;
    }

    public List<SensorData> getSensorDataByDateRange(LocalDateTime start, LocalDateTime end) {
        List<SensorData> dataList = new ArrayList<>();
        String query = "SELECT * FROM sensor_data WHERE timestamp BETWEEN ? AND ? ORDER BY timestamp DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setTimestamp(1, Timestamp.valueOf(start));
            stmt.setTimestamp(2, Timestamp.valueOf(end));
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                SensorData data = mapResultSetToSensorData(rs);
                dataList.add(data);
            }
            
            System.out.println("  Retrieved " + dataList.size() + " records for date range");
            
        } catch (SQLException e) {
            System.err.println("✗ Error retrieving data by date range: " + e.getMessage());
            e.printStackTrace();
        }
        
        return dataList;
    }

    public SensorData getAverageValues(int lastNRecords) {
        String query = """
            SELECT
                AVG(temperature) as avg_temp,
                AVG(humidity) as avg_humid,
                AVG(ldr_value) as avg_ldr
            FROM (
                SELECT temperature, humidity, ldr_value
                FROM sensor_data
                ORDER BY timestamp DESC
                LIMIT ?
            ) AS recent_data
            """;
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setInt(1, lastNRecords);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                SensorData avgData = new SensorData();
                avgData.setTemperature(rs.getFloat("avg_temp"));
                avgData.setHumidity(rs.getFloat("avg_humid"));
                avgData.setLdrValue(rs.getInt("avg_ldr"));
                return avgData;
            }
            
        } catch (SQLException e) {
            System.err.println("✗ Error calculating averages: " + e.getMessage());
        }
        
        return null;
    }

    public int deleteOldData(int days) {
        String query = "DELETE FROM sensor_data WHERE timestamp < DATE_SUB(NOW(), INTERVAL ? DAY)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setInt(1, days);
            int rowsDeleted = stmt.executeUpdate();
            System.out.println("  Deleted " + rowsDeleted + " old records (older than " + days + " days)");
            return rowsDeleted;
            
        } catch (SQLException e) {
            System.err.println("✗ Error deleting old data: " + e.getMessage());
            e.printStackTrace();
            return 0;
        }
    }

    public int getTotalDataCount() {
        String query = "SELECT COUNT(*) as total FROM sensor_data";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            if (rs.next()) {
                return rs.getInt("total");
            }
            
        } catch (SQLException e) {
            System.err.println("✗ Error counting data: " + e.getMessage());
        }
        
        return 0;
    }

    public void printStatistics() {
        String query = """
            SELECT
                COUNT(*) as total_records,
                MIN(temperature) as min_temp,
                MAX(temperature) as max_temp,
                AVG(temperature) as avg_temp,
                MIN(humidity) as min_humid,
                MAX(humidity) as max_humid,
                AVG(humidity) as avg_humid,
                MIN(timestamp) as first_record,
                MAX(timestamp) as last_record
            FROM sensor_data
            """;
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            if (rs.next()) {
                System.out.println("\n╔════════════════════════════════════════════════╗");
                System.out.println("║           DATABASE STATISTICS                  ║");
                System.out.println("╚════════════════════════════════════════════════╝");
                System.out.printf("  Total Records: %d%n", rs.getInt("total_records"));
                System.out.printf("  Temperature: %.1f°C - %.1f°C (Avg: %.1f°C)%n",
                    rs.getFloat("min_temp"),
                    rs.getFloat("max_temp"),
                    rs.getFloat("avg_temp"));
                System.out.printf("  Humidity: %.1f%% - %.1f%% (Avg: %.1f%%)%n",
                    rs.getFloat("min_humid"),
                    rs.getFloat("max_humid"),
                    rs.getFloat("avg_humid"));
                System.out.printf("  First Record: %s%n", rs.getTimestamp("first_record"));
                System.out.printf("  Last Record: %s%n", rs.getTimestamp("last_record"));
                System.out.println("════════════════════════════════════════════════\n");
            }
            
        } catch (SQLException e) {
            System.err.println("✗ Error getting statistics: " + e.getMessage());
        }
    }

    /**
     * Map ResultSet to SensorData dengan servo_mode
     */
    private SensorData mapResultSetToSensorData(ResultSet rs) throws SQLException {
        return new SensorData(
            rs.getInt("id"),
            rs.getFloat("temperature"),
            rs.getFloat("humidity"),
            rs.getInt("ldr_value"),
            rs.getString("led_status"),
            rs.getString("led_mode"),
            rs.getString("servo_status"),
            rs.getString("servo_mode"),  // TAMBAHAN BARU
            rs.getTimestamp("timestamp").toLocalDateTime()
        );
    }
}