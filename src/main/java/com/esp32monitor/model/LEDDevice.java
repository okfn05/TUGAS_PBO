package com.esp32monitor.model;

/**
 * INHERITANCE: LEDDevice extends Device
 * POLYMORPHISM: Implementasi method abstract dengan cara spesifik untuk LED
 */
public class LEDDevice extends Device {
    private String mode; 
    private int brightness;
    private int ldrThreshold;
    
    public LEDDevice(String deviceId, String deviceName) {
        super(deviceId, deviceName);
        this.mode = "AUTO";
        this.brightness = 0;
        this.ldrThreshold = 2000;
    }
    
    @Override
    public String getDeviceType() {
        return "LED";
    }
    
    @Override
    public boolean validateCommand(String command) {
        return command.equals("ON") || command.equals("OFF") || 
               command.equals("AUTO") || command.startsWith("BRIGHTNESS:");
    }
    
    @Override
    public String getStatus() {
        return String.format("💡 LED [%s] - Status: %s, Mode: %s, Brightness: %d%%, Last Command: %s",
                deviceName,
                isActive ? "ON" : "OFF",
                mode,
                brightness,
                lastCommand);
    }
    
    @Override
    public void control(String command) {
        switch (command) {
            case "ON":
                setBrightness(100);
                setMode("MANUAL");
                activate();
                break;
            case "OFF":
                setBrightness(0);
                setMode("MANUAL");
                deactivate();
                break;
            case "AUTO":
                setMode("AUTO");
                System.out.println("  → LED set to AUTO mode (controlled by LDR)");
                break;
            default:
                if (command.startsWith("BRIGHTNESS:")) {
                    try {
                        int newBrightness = Integer.parseInt(command.substring(11));
                        setBrightness(newBrightness);
                        setMode("MANUAL");
                    } catch (NumberFormatException e) {
                        System.err.println("✗ Invalid brightness format");
                    }
                }
        }
    }
    
    // Method khusus untuk auto mode based on LDR
    public void autoAdjust(int ldrValue) {
        if (mode.equals("AUTO")) {
            if (ldrValue < ldrThreshold) {
                setBrightness(100);
                activate();
                System.out.println("  → AUTO: LED turned ON (LDR: " + ldrValue + ")");
            } else {
                setBrightness(0);
                deactivate();
                System.out.println("  → AUTO: LED turned OFF (LDR: " + ldrValue + ")");
            }
        }
    }
    
    public void setBrightness(int brightness) {
        if (brightness >= 0 && brightness <= 100) {
            this.brightness = brightness;
            this.isActive = (brightness > 0);
            System.out.println("  → LED brightness set to: " + brightness + "%");
        } else {
            System.err.println("✗ Brightness must be between 0 and 100");
        }
    }
    
    public void setMode(String mode) {
        this.mode = mode;
    }
    
    public String getMode() {
        return mode;
    }
    
    public int getBrightness() {
        return brightness;
    }
    
    public void setLdrThreshold(int threshold) {
        this.ldrThreshold = threshold;
    }
    
    public int getLdrThreshold() {
        return ldrThreshold;
    }
}