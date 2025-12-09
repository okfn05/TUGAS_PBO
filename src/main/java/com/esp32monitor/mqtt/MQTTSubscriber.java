package com.esp32monitor.mqtt;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.json.JSONObject;

import com.esp32monitor.controller.DeviceManager;
import com.esp32monitor.dao.SensorDataDAO;
import com.esp32monitor.model.SensorData;

public class MQTTSubscriber {
    private static final String BROKER = "tcp://broker.hivemq.com:1883";
    private static final String CLIENT_ID = "JavaMQTTClient_" + System.currentTimeMillis();
    private static final String TOPIC_SENSOR = "esp32/sensor";
    
    private MqttClient client;
    private SensorDataDAO sensorDAO;
    private DeviceManager deviceManager;

    public MQTTSubscriber() {
        this.sensorDAO = new SensorDataDAO();
    }

    public void setDeviceManager(DeviceManager manager) {
        this.deviceManager = manager;
    }

    public void connect() {
        try {
            client = new MqttClient(BROKER, CLIENT_ID);
            MqttConnectOptions options = new MqttConnectOptions();
            options.setCleanSession(true);
            options.setAutomaticReconnect(true);
            options.setConnectionTimeout(10);
            options.setKeepAliveInterval(60);
            
            client.setCallback(new MqttCallback() {
                @Override
                public void connectionLost(Throwable cause) {
                    System.err.println("✗ MQTT Connection lost: " + cause.getMessage());
                    System.out.println("⟳ Attempting to reconnect...");
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) throws Exception {
                    String payload = new String(message.getPayload());
                    System.out.println("\n📨 Message received from topic '" + topic + "'");
                    
                    try {
                        JSONObject json = new JSONObject(payload);
                        
                        // Parse data sensor
                        float temperature = json.getFloat("temperature");
                        float humidity = json.getFloat("humidity");
                        int ldrValue = json.optInt("ldr", 0);
                        String ledStatus = json.optString("led", "OFF");
                        String ledMode = json.optString("ledMode", "AUTO");
                        String servoStatus = json.optString("servo", "OFF");
                        String servoMode = json.optString("servoMode", "MANUAL");  // TAMBAHAN BARU
                        
                        // Update DeviceManager (polymorphism)
                        if (deviceManager != null) {
                            deviceManager.updateSensorValue("temp", temperature);
                            deviceManager.updateSensorValue("humid", humidity);
                            deviceManager.updateSensorValue("ldr", ldrValue);
                        }
                        
                        // Save to database dengan servo_mode
                        SensorData data = new SensorData(
                            temperature, humidity, ldrValue,
                            ledStatus, ledMode, servoStatus, servoMode
                        );
                        
                        if (data.isValid()) {
                            boolean success = sensorDAO.insertSensorData(data);
                            if (success) {
                                System.out.println("✓ Data saved to database");
                            }
                        } else {
                            System.err.println("✗ Invalid sensor data received");
                        }
                        
                    } catch (Exception e) {
                        System.err.println("✗ Error parsing JSON: " + e.getMessage());
                        e.printStackTrace();
                    }
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {
                    // Not used in subscriber
                }
            });
            
            System.out.println("📡 Connecting to MQTT broker: " + BROKER);
            client.connect(options);
            client.subscribe(TOPIC_SENSOR, 1);
            
            System.out.println("✓ Connected to MQTT broker");
            System.out.println("✓ Subscribed to topic: " + TOPIC_SENSOR);
            
        } catch (MqttException e) {
            System.err.println("✗ MQTT connection failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void disconnect() {
        try {
            if (client != null && client.isConnected()) {
                client.disconnect();
                client.close();
                System.out.println("✓ Disconnected from MQTT broker");
            }
        } catch (MqttException e) {
            System.err.println("✗ Error disconnecting: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public MqttClient getClient() {
        return client;
    }

    public boolean isConnected() {
        return client != null && client.isConnected();
    }
}