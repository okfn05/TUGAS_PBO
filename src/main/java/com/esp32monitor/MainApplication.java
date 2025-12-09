package com.esp32monitor;

import com.esp32monitor.controller.DeviceManager;
import com.esp32monitor.mqtt.MQTTPublisher;
import com.esp32monitor.mqtt.MQTTSubscriber;
import com.esp32monitor.server.WebServer;

public class MainApplication {
    
    public static void main(String[] args) {
        printHeader();
        
        try {
            // [1] Initialize MQTT Subscriber
            System.out.println("[1/4] 🔌 Initializing MQTT Subscriber...");
            MQTTSubscriber subscriber = new MQTTSubscriber();
            subscriber.connect();
            
            if (!subscriber.isConnected()) {
                throw new Exception("MQTT Subscriber failed to connect");
            }
            
            // [2] Initialize MQTT Publisher
            System.out.println("\n[2/4] 📡 Initializing MQTT Publisher...");
            MQTTPublisher publisher = new MQTTPublisher(subscriber.getClient());
            
            // [3] Initialize DeviceManager - CORE SISTEM dengan POLYMORPHISM
            System.out.println("\n[3/4] 🎛️  Initializing Device Manager (OOP Core)...");
            DeviceManager deviceManager = new DeviceManager(publisher);
            
            // Set DeviceManager ke subscriber agar bisa update sensors
            subscriber.setDeviceManager(deviceManager);
            
            // [4] Initialize Web Server dengan DeviceManager
            System.out.println("\n[4/4] 🌐 Starting Web Server...");
            WebServer webServer = new WebServer(8080, publisher, deviceManager);
            webServer.start();
            
            // System ready
            printSuccess();
            
            // Demo polymorphism (optional - comment jika tidak perlu)
            demonstrateSystem(deviceManager);
            
            // Shutdown hook
            setupShutdownHook(subscriber, webServer);
            
        } catch (Exception e) {
            System.err.println("\n✗ Error starting system: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
    
    private static void printHeader() {
        System.out.println("\n╔════════════════════════════════════════════════╗");
        System.out.println("║   ESP32 Monitoring System v2.0                 ║");
        System.out.println("║   INHERITANCE & POLYMORPHISM as CORE           ║");
        System.out.println("╚════════════════════════════════════════════════╝\n");
    }
    
    private static void printSuccess() {
        System.out.println("\n╔════════════════════════════════════════════════╗");
        System.out.println("║  ✓ SYSTEM STARTED SUCCESSFULLY!               ║");
        System.out.println("╚════════════════════════════════════════════════╝");
        System.out.println("\n📍 Web Interface: http://localhost:8080");
        System.out.println("📊 All devices managed via POLYMORPHISM");
        System.out.println("🛑 Press Ctrl+C to stop the server");
        System.out.println("\n══════════════════════════════════════════════════\n");
    }
    
    /**
     * Demonstrasi POLYMORPHISM sebagai inti sistem
     */
    private static void demonstrateSystem(DeviceManager deviceManager) {
        System.out.println("🔬 Running Polymorphism Demonstration...\n");
        
        // Show all device status
        deviceManager.printAllDeviceStatus();
        
        // Test polymorphic behavior
        System.out.println("Testing device control via POLYMORPHISM:\n");
        
        // Semua menggunakan method yang sama, tapi perilaku berbeda
        deviceManager.controlDevice("servo", "ON");
        deviceManager.controlDevice("led", "AUTO");
        deviceManager.controlDevice("temp", "UPDATE:25.5");
        
        System.out.println();
        deviceManager.printAllDeviceStatus();
        
        // Full demonstration
        deviceManager.demonstratePolymorphism();
    }
    
    private static void setupShutdownHook(MQTTSubscriber subscriber, WebServer webServer) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n╔════════════════════════════════════════════════╗");
            System.out.println("║  🛑 Shutting down gracefully...                ║");
            System.out.println("╚════════════════════════════════════════════════╝\n");
            
            subscriber.disconnect();
            webServer.stop();
            
            System.out.println("\n✓ System stopped successfully");
            System.out.println("══════════════════════════════════════════════════\n");
        }));
    }
}