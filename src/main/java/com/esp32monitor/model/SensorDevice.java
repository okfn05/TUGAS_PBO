package com.esp32monitor.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * INHERITANCE: SensorDevice extends Device
 * POLYMORPHISM: Implementasi method abstract dengan cara spesifik untuk Sensor
 */
public class SensorDevice extends Device {
    private String sensorType;
    private float currentValue;
    private float minValue;
    private float maxValue;
    private LocalDateTime lastReadTime;
    
    public SensorDevice(String deviceId, String deviceName, String sensorType) {
        super(deviceId, deviceName);
        this.sensorType = sensorType;
        this.currentValue = 0.0f;
        this.minValue = Float.MAX_VALUE;
        this.maxValue = Float.MIN_VALUE;
        this.lastReadTime = LocalDateTime.now();
    }
    
    @Override
    public String getDeviceType() {
        return "SENSOR";
    }
    
    @Override
    public boolean validateCommand(String command) {
        return command.equals("RESET") || command.equals("READ") || 
               command.startsWith("UPDATE:");
    }
    
    @Override
    public String getStatus() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
        return String.format("📊 Sensor [%s] - Type: %s, Value: %.2f, Range: [%.2f - %.2f], Last Read: %s",
                deviceName,
                sensorType,
                currentValue,
                minValue == Float.MAX_VALUE ? 0 : minValue,
                maxValue == Float.MIN_VALUE ? 0 : maxValue,
                lastReadTime.format(formatter));
    }
    
    @Override
    public void control(String command) {
        switch (command) {
            case "RESET":
                reset();
                break;
            case "READ":
                System.out.println("  → Reading sensor: " + currentValue);
                break;
            default:
                if (command.startsWith("UPDATE:")) {
                    try {
                        float newValue = Float.parseFloat(command.substring(7));
                        updateValue(newValue);
                    } catch (NumberFormatException e) {
                        System.err.println("✗ Invalid value format");
                    }
                }
        }
    }
    
    public void updateValue(float value) {
        this.currentValue = value;
        this.lastReadTime = LocalDateTime.now();
        this.isActive = true;
        
        // Update min/max
        if (value < minValue) minValue = value;
        if (value > maxValue) maxValue = value;
        
        System.out.println("  → Sensor updated: " + value + " " + getSensorUnit());
    }
    
    public void reset() {
        this.currentValue = 0.0f;
        this.minValue = Float.MAX_VALUE;
        this.maxValue = Float.MIN_VALUE;
        System.out.println("  → Sensor " + deviceName + " reset");
    }
    
    public float getCurrentValue() {
        return currentValue;
    }
    
    public String getSensorType() {
        return sensorType;
    }
    
    public float getMinValue() {
        return minValue == Float.MAX_VALUE ? 0 : minValue;
    }
    
    public float getMaxValue() {
        return maxValue == Float.MIN_VALUE ? 0 : maxValue;
    }
    
    public LocalDateTime getLastReadTime() {
        return lastReadTime;
    }
    
    private String getSensorUnit() {
        if (sensorType.contains("Temperature")) return "°C";
        if (sensorType.contains("Humidity")) return "%";
        if (sensorType.contains("Light")) return "lux";
        return "";
    }
}