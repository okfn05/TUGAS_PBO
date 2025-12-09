package com.esp32monitor.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * SensorData - Model class dengan servo_mode support
 */
public class SensorData {
    private int id;
    private float temperature;
    private float humidity;
    private int ldrValue;
    private String ledStatus;
    private String ledMode;
    private String servoStatus;
    private String servoMode;  // TAMBAHAN BARU
    private LocalDateTime timestamp;
    
    private int servoAngle;
    private int ledBrightness;

    public SensorData() {
        this.timestamp = LocalDateTime.now();
        this.servoAngle = 0;
        this.ledBrightness = 0;
        this.servoMode = "MANUAL";  // Default
    }

    public SensorData(float temperature, float humidity) {
        this.temperature = temperature;
        this.humidity = humidity;
        this.ldrValue = 0;
        this.ledStatus = "OFF";
        this.ledMode = "AUTO";
        this.servoStatus = "OFF";
        this.servoMode = "MANUAL";  // Default
        this.timestamp = LocalDateTime.now();
        this.servoAngle = 0;
        this.ledBrightness = 0;
    }

    /**
     * Constructor lengkap dengan semua field termasuk servo_mode
     */
    public SensorData(float temperature, float humidity, int ldrValue,
                      String ledStatus, String ledMode, 
                      String servoStatus, String servoMode) {
        this.temperature = temperature;
        this.humidity = humidity;
        this.ldrValue = ldrValue;
        this.ledStatus = ledStatus;
        this.ledMode = ledMode;
        this.servoStatus = servoStatus;
        this.servoMode = servoMode;
        this.timestamp = LocalDateTime.now();
        this.servoAngle = 0;
        this.ledBrightness = 0;
    }

    /**
     * Constructor dari database dengan ID
     */
    public SensorData(int id, float temperature, float humidity, int ldrValue,
                      String ledStatus, String ledMode, 
                      String servoStatus, String servoMode,
                      LocalDateTime timestamp) {
        this.id = id;
        this.temperature = temperature;
        this.humidity = humidity;
        this.ldrValue = ldrValue;
        this.ledStatus = ledStatus;
        this.ledMode = ledMode;
        this.servoStatus = servoStatus;
        this.servoMode = servoMode;
        this.timestamp = timestamp;
        this.servoAngle = 0;
        this.ledBrightness = 0;
    }

    // Getters dan Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public float getTemperature() { return temperature; }
    public void setTemperature(float temperature) { this.temperature = temperature; }
    
    public float getHumidity() { return humidity; }
    public void setHumidity(float humidity) { this.humidity = humidity; }
    
    public int getLdrValue() { return ldrValue; }
    public void setLdrValue(int ldrValue) { this.ldrValue = ldrValue; }
    
    public String getLedStatus() { return ledStatus; }
    public void setLedStatus(String ledStatus) { this.ledStatus = ledStatus; }
    
    public String getLedMode() { return ledMode; }
    public void setLedMode(String ledMode) { this.ledMode = ledMode; }
    
    public String getServoStatus() { return servoStatus; }
    public void setServoStatus(String servoStatus) { this.servoStatus = servoStatus; }
    
    public String getServoMode() { return servoMode; }
    public void setServoMode(String servoMode) { this.servoMode = servoMode; }
    
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    
    public int getServoAngle() { return servoAngle; }
    public void setServoAngle(int servoAngle) { this.servoAngle = servoAngle; }
    
    public int getLedBrightness() { return ledBrightness; }
    public void setLedBrightness(int ledBrightness) { this.ledBrightness = ledBrightness; }

    public String getFormattedTimestamp() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return timestamp.format(formatter);
    }

    public boolean isValid() {
        return temperature >= -50 && temperature <= 100 &&
               humidity >= 0 && humidity <= 100 &&
               ldrValue >= 0 && ldrValue <= 4095 &&
               servoAngle >= 0 && servoAngle <= 180 &&
               ledBrightness >= 0 && ledBrightness <= 100;
    }

    public boolean hasWarning() {
        return temperature > 35 || temperature < 10 ||
               humidity > 80 || humidity < 20;
    }

    public String getWarningMessage() {
        if (temperature > 35) return "⚠ Temperature too high!";
        if (temperature < 10) return "⚠ Temperature too low!";
        if (humidity > 80) return "⚠ Humidity too high!";
        if (humidity < 20) return "⚠ Humidity too low!";
        return "";
    }

    public boolean shouldLEDBeOn() {
        return ldrValue < 2000;
    }

    public String getLightLevelDescription() {
        if (ldrValue < 500) return "Very Dark";
        if (ldrValue < 1500) return "Dark";
        if (ldrValue < 2500) return "Dim";
        if (ldrValue < 3500) return "Bright";
        return "Very Bright";
    }

    public String getSummary() {
        return String.format(
            "Temp: %.1f°C, Humid: %.1f%%, LDR: %d (%s), LED: %s (%s), Servo: %s (%s)",
            temperature, humidity, ldrValue, getLightLevelDescription(),
            ledStatus, ledMode, servoStatus, servoMode
        );
    }

    @Override
    public String toString() {
        return "SensorData{" +
                "id=" + id +
                ", temperature=" + String.format("%.2f", temperature) + "°C" +
                ", humidity=" + String.format("%.2f", humidity) + "%" +
                ", ldrValue=" + ldrValue +
                ", ledStatus='" + ledStatus + '\'' +
                ", ledMode='" + ledMode + '\'' +
                ", ledBrightness=" + ledBrightness + "%" +
                ", servoStatus='" + servoStatus + '\'' +
                ", servoMode='" + servoMode + '\'' +
                ", servoAngle=" + servoAngle + "°" +
                ", timestamp=" + getFormattedTimestamp() +
                '}';
    }

    public String toJSON() {
        return String.format(
            "{\"temperature\":%.2f,\"humidity\":%.2f,\"ldrValue\":%d," +
            "\"ledStatus\":\"%s\",\"ledMode\":\"%s\",\"ledBrightness\":%d," +
            "\"servoStatus\":\"%s\",\"servoMode\":\"%s\",\"servoAngle\":%d," +
            "\"timestamp\":\"%s\"}",
            temperature, humidity, ldrValue,
            ledStatus, ledMode, ledBrightness,
            servoStatus, servoMode, servoAngle, 
            getFormattedTimestamp()
        );
    }
}