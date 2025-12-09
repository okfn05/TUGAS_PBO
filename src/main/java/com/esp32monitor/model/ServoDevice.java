package com.esp32monitor.model;

/**
 * INHERITANCE: ServoDevice extends Device
 * POLYMORPHISM: Implementasi method abstract dengan cara spesifik untuk Servo
 * Enhanced with AUTO mode support
 */
public class ServoDevice extends Device {
    private int angle;
    private int minAngle;
    private int maxAngle;
    private String mode; // MANUAL or AUTO

    public ServoDevice(String deviceId, String deviceName) {
        super(deviceId, deviceName);
        this.angle = 0;
        this.minAngle = 0;
        this.maxAngle = 180;
        this.mode = "MANUAL";
    }

    @Override
    public String getDeviceType() {
        return "SERVO";
    }

    @Override
    public boolean validateCommand(String command) {
        return command.equals("ON") || command.equals("OFF") ||
               command.equals("AUTO") || command.startsWith("ANGLE:");
    }

    @Override
    public String getStatus() {
        return String.format("🔧 Servo [%s] - Status: %s, Mode: %s, Angle: %d°, Last Command: %s",
                deviceName,
                isActive ? "ACTIVE" : "INACTIVE",
                mode,
                angle,
                lastCommand);
    }

    @Override
    public void control(String command) {
        switch (command) {
            case "ON":
                setAngle(90);
                setMode("MANUAL");
                activate();
                break;
            case "OFF":
                setAngle(0);
                setMode("MANUAL");
                deactivate();
                break;
            case "AUTO":
                setMode("AUTO");
                System.out.println("   → Servo set to AUTO mode (temperature-based control)");
                break;
            default:
                if (command.startsWith("ANGLE:")) {
                    try {
                        int newAngle = Integer.parseInt(command.substring(6));
                        setAngle(newAngle);
                        setMode("MANUAL");
                    } catch (NumberFormatException e) {
                        System.err.println("✗ Invalid angle format");
                    }
                }
        }
    }

    /**
     * Auto-adjust servo based on temperature
     * Example: Open (90°) when hot, Close (0°) when cold
     */
    public void autoAdjust(float temperature) {
        if (mode.equals("AUTO")) {
            if (temperature > 30) {
                setAngle(90);
                activate();
                System.out.println("   → AUTO: Servo opened (Temp: " + temperature + "°C)");
            } else if (temperature < 25) {
                setAngle(0);
                deactivate();
                System.out.println("   → AUTO: Servo closed (Temp: " + temperature + "°C)");
            }
        }
    }

    public void setAngle(int angle) {
        if (angle >= minAngle && angle <= maxAngle) {
            this.angle = angle;
            this.isActive = (angle > 0);
            System.out.println("   → Servo angle set to: " + angle + "°");
        } else {
            System.err.println("✗ Angle must be between " + minAngle + " and " + maxAngle);
        }
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getMode() {
        return mode;
    }

    public int getAngle() {
        return angle;
    }

    public int getMinAngle() {
        return minAngle;
    }

    public int getMaxAngle() {
        return maxAngle;
    }
}