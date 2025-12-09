package com.esp32monitor.mqtt;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

import com.esp32monitor.model.Device;
import com.esp32monitor.model.LEDDevice;
import com.esp32monitor.model.ServoDevice;

/**
 * MQTTPublisher - Terintegrasi dengan Device Model
 * Menggunakan polymorphism untuk publish device commands
 */
public class MQTTPublisher {
    private static final String BROKER = "tcp://broker.hivemq.com:1883";
    private static final String TOPIC_SERVO = "esp32/servo";
    private static final String TOPIC_LED = "esp32/led";
    
    private MqttClient client;
    
    public MQTTPublisher(MqttClient existingClient) {
        this.client = existingClient;
    }
    
    /**
     * POLYMORPHISM: Publish command based on Device type
     * Automatically determines topic based on device
     */
    public boolean publishDeviceCommand(Device device, String command) {
        if (device == null) {
            System.err.println("✗ Device is null");
            return false;
        }
        
        String topic = getTopicForDevice(device);
        if (topic == null) {
            System.err.println("✗ No MQTT topic for device type: " + device.getDeviceType());
            return false;
        }
        
        return publishCommand(topic, command, device.getDeviceName());
    }
    
    /**
     * POLYMORPHISM: Determine topic based on device type
     */
    private String getTopicForDevice(Device device) {
        if (device instanceof ServoDevice) {
            return TOPIC_SERVO;
        } else if (device instanceof LEDDevice) {
            return TOPIC_LED;
        }
        // Sensors don't publish commands, only receive data
        return null;
    }
    
    /**
     * Legacy methods for backward compatibility
     */
    public boolean publishServoCommand(String command) {
        return publishCommand(TOPIC_SERVO, command, "Servo");
    }
    
    public boolean publishLEDCommand(String command) {
        return publishCommand(TOPIC_LED, command, "LED");
    }
    
    /**
     * Core publish method with validation
     */
    private boolean publishCommand(String topic, String command, String deviceName) {
        try {
            if (client == null) {
                System.err.println("✗ MQTT client is null");
                return false;
            }
            
            if (!client.isConnected()) {
                System.err.println("✗ MQTT client not connected");
                return false;
            }
            
            // Validate command based on topic
            if (!validateCommand(topic, command)) {
                System.err.println("✗ Invalid command for topic: " + command);
                return false;
            }
            
            MqttMessage message = new MqttMessage(command.getBytes());
            message.setQos(1);
            message.setRetained(false);
            
            client.publish(topic, message);
            System.out.println("📡 Published to '" + topic + "': " + command + " [" + deviceName + "]");
            
            return true;
            
        } catch (MqttException e) {
            System.err.println("✗ Error publishing message: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Validate command based on topic
     */
    private boolean validateCommand(String topic, String command) {
        if (topic.equals(TOPIC_SERVO)) {
            return command.equals("ON") || 
                   command.equals("OFF") ||
                   command.equals("AUTO") ||  
                   command.startsWith("ANGLE:");
        } else if (topic.equals(TOPIC_LED)) {
            return command.equals("ON") || 
                   command.equals("OFF") ||
                   command.equals("AUTO") ||  
                   command.startsWith("BRIGHTNESS:");
        }
        return true;
    }
    /**
     * Publish dengan retry mechanism
     */
    public boolean publishCommandWithRetry(String topic, String command, int maxRetries) {
        int attempts = 0;
        while (attempts < maxRetries) {
            if (publishCommand(topic, command, "Unknown")) {
                return true;
            }
            attempts++;
            System.out.println("⟳ Retry attempt " + attempts + " of " + maxRetries);
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        System.err.println("✗ Failed to publish after " + maxRetries + " attempts");
        return false;
    }
    
    /**
     * POLYMORPHISM: Publish with retry using Device object
     */
    public boolean publishDeviceCommandWithRetry(Device device, String command, int maxRetries) {
        int attempts = 0;
        while (attempts < maxRetries) {
            if (publishDeviceCommand(device, command)) {
                return true;
            }
            attempts++;
            System.out.println("⟳ Retry attempt " + attempts + " of " + maxRetries);
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        System.err.println("✗ Failed to publish after " + maxRetries + " attempts");
        return false;
    }
    
    // Status check methods
    public boolean isReady() {
        return client != null && client.isConnected();
    }
    
    public String getServoTopic() {
        return TOPIC_SERVO;
    }
    
    public String getLEDTopic() {
        return TOPIC_LED;
    }
}