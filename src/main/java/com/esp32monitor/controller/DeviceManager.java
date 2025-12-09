package com.esp32monitor.controller;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.esp32monitor.model.Device;
import com.esp32monitor.model.LEDDevice;
import com.esp32monitor.model.SensorDevice;
import com.esp32monitor.model.ServoDevice;
import com.esp32monitor.mqtt.MQTTPublisher;

/**
 * DeviceManager - CORE SISTEM dengan INHERITANCE & POLYMORPHISM
 * Enhanced with auto-adjustment for both LED and Servo
 */
public class DeviceManager {
    private Map<String, Device> devices;
    private MQTTPublisher mqttPublisher;

    public DeviceManager(MQTTPublisher publisher) {
        this.devices = new HashMap<>();
        this.mqttPublisher = publisher;
        initializeDevices();
    }

    private void initializeDevices() {
        System.out.println("\n=== Initializing Devices (POLYMORPHISM) ===");
        
        addDevice("servo", new ServoDevice("SRV01", "Main Servo Motor"));
        addDevice("led", new LEDDevice("LED01", "Status LED"));
        addDevice("temp", new SensorDevice("DHT01", "DHT22 Temperature", "Temperature"));
        addDevice("humid", new SensorDevice("DHT02", "DHT22 Humidity", "Humidity"));
        addDevice("ldr", new SensorDevice("LDR01", "LDR Light Sensor", "Light"));
        
        System.out.println("✓ Initialized " + devices.size() + " devices");
        System.out.println("==========================================\n");
    }

    private void addDevice(String key, Device device) {
        devices.put(key, device);
        System.out.println("   ✓ Added: " + device.getDeviceType() + " - " + device.getDeviceName());
    }

    public boolean controlDevice(String deviceKey, String command) {
        Device device = devices.get(deviceKey);
        if (device == null) {
            System.err.println("✗ Device not found: " + deviceKey);
            return false;
        }

        boolean success = device.executeCommand(command);

        if (success) {
            publishToMQTT(device, command);
        }
        return success;
    }

    public void updateSensorValue(String sensorKey, float value) {
        Device device = devices.get(sensorKey);
        
        if (device instanceof SensorDevice) {
            SensorDevice sensor = (SensorDevice) device;
            sensor.updateValue(value);
            
            // Auto-adjust LED based on LDR
            autoAdjustLED();
            
            // Auto-adjust Servo based on temperature
            if (sensorKey.equals("temp")) {
                autoAdjustServo(value);
            }
        } else {
            System.err.println("✗ Device is not a sensor: " + sensorKey);
        }
    }

    /**
     * LED auto-adjust based on LDR sensor
     */
    private void autoAdjustLED() {
        Device ledDevice = devices.get("led");
        Device ldrDevice = devices.get("ldr");
        
        if (ledDevice instanceof LEDDevice && ldrDevice instanceof SensorDevice) {
            LEDDevice led = (LEDDevice) ledDevice;
            SensorDevice ldr = (SensorDevice) ldrDevice;
            
            if (led.getMode().equals("AUTO")) {
                led.autoAdjust((int) ldr.getCurrentValue());
            }
        }
    }

    /**
     * Servo auto-adjust based on temperature sensor
     */
    private void autoAdjustServo(float temperature) {
        Device servoDevice = devices.get("servo");
        
        if (servoDevice instanceof ServoDevice) {
            ServoDevice servo = (ServoDevice) servoDevice;
            
            if (servo.getMode().equals("AUTO")) {
                servo.autoAdjust(temperature);
            }
        }
    }

    public void printAllDeviceStatus() {
        System.out.println("\n╔════════════════════════════════════════════════╗");
        System.out.println("║           DEVICE STATUS (POLYMORPHISM)         ║");
        System.out.println("╚════════════════════════════════════════════════╝");
        
        for (Device device : devices.values()) {
            System.out.println(device.getStatus());
        }
        
        System.out.println("════════════════════════════════════════════════\n");
    }

    public List<Device> getDevicesByType(String type) {
        List<Device> result = new ArrayList<>();
        for (Device device : devices.values()) {
            if (device.getDeviceType().equals(type)) {
                result.add(device);
            }
        }
        return result;
    }

    public ServoDevice getServoDevice(String key) {
        Device device = devices.get(key);
        return (device instanceof ServoDevice) ? (ServoDevice) device : null;
    }

    public LEDDevice getLEDDevice(String key) {
        Device device = devices.get(key);
        return (device instanceof LEDDevice) ? (LEDDevice) device : null;
    }

    public SensorDevice getSensorDevice(String key) {
        Device device = devices.get(key);
        return (device instanceof SensorDevice) ? (SensorDevice) device : null;
    }

    public Device getDevice(String key) {
        return devices.get(key);
    }

    private void publishToMQTT(Device device, String command) {
        if (mqttPublisher == null || !mqttPublisher.isReady()) {
            return;
        }
        
        try {
            switch (device.getDeviceType()) {
                case "SERVO":
                    mqttPublisher.publishServoCommand(command);
                    break;
                case "LED":
                    mqttPublisher.publishLEDCommand(command);
                    break;
            }
        } catch (Exception e) {
            System.err.println("✗ Error publishing to MQTT: " + e.getMessage());
        }
    }

    public Collection<Device> getAllDevices() {
        return devices.values();
    }

    public void demonstratePolymorphism() {
        System.out.println("\n╔════════════════════════════════════════════════╗");
        System.out.println("║         POLYMORPHISM DEMONSTRATION             ║");
        System.out.println("╚════════════════════════════════════════════════╝\n");
        
        System.out.println("📝 Same Interface, Different Behavior:\n");
        
        Device[] testDevices = {
            devices.get("servo"),
            devices.get("led"),
            devices.get("temp")
        };
        
        for (Device device : testDevices) {
            System.out.println("→ Calling control('ON') on " + device.getDeviceType() + ":");
            device.executeCommand("ON");
            System.out.println();
        }
        
        System.out.println("\n📊 Dynamic Method Dispatch:\n");
        for (Device device : testDevices) {
            System.out.println(device.getStatus());
        }
        
        System.out.println("\n════════════════════════════════════════════════\n");
    }
}