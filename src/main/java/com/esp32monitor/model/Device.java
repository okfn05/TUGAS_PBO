package com.esp32monitor.model;

/**
 * INHERITANCE & POLYMORPHISM - PARENT CLASS
 * Abstract class Device sebagai blueprint untuk semua device
 */
public abstract class Device {
    protected String deviceId;
    protected String deviceName;
    protected boolean isActive;
    protected String lastCommand;
    
    public Device(String deviceId, String deviceName) {
        this.deviceId = deviceId;
        this.deviceName = deviceName;
        this.isActive = false;
        this.lastCommand = "NONE";
    }
    
    public abstract String getStatus();
    public abstract void control(String command);
    public abstract String getDeviceType();
    public abstract boolean validateCommand(String command);
    
    // Template Method Pattern: Alur kontrol yang sama untuk semua device
    public final boolean executeCommand(String command) {
        System.out.println("\n[" + deviceName + "] Executing command: " + command);
        
        // 1. Validasi command
        if (!validateCommand(command)) {
            System.err.println("✗ Invalid command: " + command);
            return false;
        }
        
        // 2. Log command
        this.lastCommand = command;
        
        // 3. Execute (POLYMORPHISM - implementasi berbeda per child)
        control(command);
        
        // 4. Konfirmasi
        System.out.println("✓ Command executed successfully");
        return true;
    }
    
    // Concrete methods
    public void activate() {
        this.isActive = true;
        System.out.println("  → " + deviceName + " activated");
    }
    
    public void deactivate() {
        this.isActive = false;
        System.out.println("  → " + deviceName + " deactivated");
    }
    
    // Getters & Setters
    public String getDeviceId() { return deviceId; }
    public String getDeviceName() { return deviceName; }
    public boolean isActive() { return isActive; }
    public String getLastCommand() { return lastCommand; }
    public void setActive(boolean active) { this.isActive = active; }
}