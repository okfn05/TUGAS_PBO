package com.esp32monitor.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

import com.esp32monitor.controller.DeviceManager;
import com.esp32monitor.dao.SensorDataDAO;
import com.esp32monitor.model.Device;
import com.esp32monitor.model.LEDDevice;
import com.esp32monitor.model.SensorData;
import com.esp32monitor.model.SensorDevice;
import com.esp32monitor.model.ServoDevice;
import com.esp32monitor.mqtt.MQTTPublisher;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

public class WebServer {
    private HttpServer server;
    private SensorDataDAO sensorDAO;
    private MQTTPublisher mqttPublisher;
    private DeviceManager deviceManager;
    
    public WebServer(int port, MQTTPublisher publisher, DeviceManager deviceManager) throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.sensorDAO = new SensorDataDAO();
        this.mqttPublisher = publisher;
        this.deviceManager = deviceManager;
        
        // Setup endpoints
        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/data", new DataHandler());
        server.createContext("/api/latest", new LatestDataHandler());
        server.createContext("/api/devices", new DevicesHandler());
        server.createContext("/api/device/control", new DeviceControlHandler());
        server.createContext("/api/servo", new ServoHandler());
        server.createContext("/api/led", new LEDHandler());
        
        server.setExecutor(null);
    }
    
    public void start() {
        server.start();
        System.out.println("✓ Web server started on port " + server.getAddress().getPort());
    }
    
    public void stop() {
        server.stop(0);
        System.out.println("✓ Web server stopped");
    }
    
    /**
     * Handler untuk mendapatkan semua devices via POLYMORPHISM
     */
    class DevicesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            JSONArray jsonArray = new JSONArray();
            
            // POLYMORPHISM: Iterate semua devices dengan tipe Device
            for (Device device : deviceManager.getAllDevices()) {
                JSONObject json = new JSONObject();
                json.put("id", device.getDeviceId());
                json.put("name", device.getDeviceName());
                json.put("type", device.getDeviceType());
                json.put("active", device.isActive());
                json.put("status", device.getStatus());
                json.put("lastCommand", device.getLastCommand());
                
                // Type-specific data
                if (device instanceof ServoDevice) {
                    ServoDevice servo = (ServoDevice) device;
                    json.put("angle", servo.getAngle());
                    json.put("minAngle", servo.getMinAngle());
                    json.put("maxAngle", servo.getMaxAngle());
                } else if (device instanceof LEDDevice) {
                    LEDDevice led = (LEDDevice) device;
                    json.put("mode", led.getMode());
                    json.put("brightness", led.getBrightness());
                } else if (device instanceof SensorDevice) {
                    SensorDevice sensor = (SensorDevice) device;
                    json.put("sensorType", sensor.getSensorType());
                    json.put("currentValue", sensor.getCurrentValue());
                    json.put("minValue", sensor.getMinValue());
                    json.put("maxValue", sensor.getMaxValue());
                }
                
                jsonArray.put(json);
            }
            
            sendJSONResponse(exchange, jsonArray.toString());
        }
    }
    
    /**
     * Universal device control handler using POLYMORPHISM
     */
    class DeviceControlHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                handleCORS(exchange);
                return;
            }
            
            if ("POST".equals(exchange.getRequestMethod())) {
                String body = readRequestBody(exchange);
                
                try {
                    JSONObject json = new JSONObject(body);
                    String deviceKey = json.getString("device");
                    String command = json.getString("command");
                    
                    System.out.println("\n📨 Web Control Request:");
                    System.out.println("   Device: " + deviceKey);
                    System.out.println("   Command: " + command);
                    
                    // POLYMORPHISM: Single method untuk control semua device
                    boolean success = deviceManager.controlDevice(deviceKey, command);
                    
                    JSONObject response = new JSONObject();
                    response.put("success", success);
                    response.put("device", deviceKey);
                    response.put("command", command);
                    response.put("message", success ? "Command executed successfully" : "Failed to execute command");
                    
                    sendJSONResponse(exchange, response.toString());
                    
                } catch (Exception e) {
                    JSONObject error = new JSONObject();
                    error.put("success", false);
                    error.put("message", "Error: " + e.getMessage());
                    sendJSONResponse(exchange, error.toString());
                }
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        }
    }
    
    // Existing handlers...
    class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String html = getHTMLContent();
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, html.getBytes().length);
            OutputStream os = exchange.getResponseBody();
            os.write(html.getBytes());
            os.close();
        }
    }
    
    class DataHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            List<SensorData> dataList = sensorDAO.getAllSensorData();
            JSONArray jsonArray = new JSONArray();
            
            for (SensorData data : dataList) {
                JSONObject json = new JSONObject();
                json.put("id", data.getId());
                json.put("temperature", data.getTemperature());
                json.put("humidity", data.getHumidity());
                json.put("ldrValue", data.getLdrValue());
                json.put("ledStatus", data.getLedStatus());
                json.put("ledMode", data.getLedMode());
                json.put("servoStatus", data.getServoStatus());
                json.put("timestamp", data.getTimestamp().toString());
                jsonArray.put(json);
            }
            
            sendJSONResponse(exchange, jsonArray.toString());
        }
    }
    
    class LatestDataHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            SensorData data = sensorDAO.getLatestSensorData();
            JSONObject json = new JSONObject();
            
            if (data != null) {
                json.put("temperature", data.getTemperature());
                json.put("humidity", data.getHumidity());
                json.put("ldrValue", data.getLdrValue());
                json.put("ledStatus", data.getLedStatus());
                json.put("ledMode", data.getLedMode());
                json.put("servoStatus", data.getServoStatus());
                json.put("servoMode", data.getServoMode());  // TAMBAHKAN INI
                json.put("timestamp", data.getTimestamp().toString());
            } else {
                json.put("temperature", 0);
                json.put("humidity", 0);
                json.put("ldrValue", 0);
                json.put("ledStatus", "OFF");
                json.put("ledMode", "AUTO");
                json.put("servoStatus", "OFF");
                json.put("servoMode", "MANUAL");  // TAMBAHKAN INI
                json.put("timestamp", "");
            }
        
        sendJSONResponse(exchange, json.toString());
    }
}
    
    class ServoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                handleCORS(exchange);
                return;
            }
            
            if ("POST".equals(exchange.getRequestMethod())) {
                String command = readRequestBody(exchange);
                System.out.println("📨 Servo command from web: " + command);
                
                // Use DeviceManager
                boolean success = deviceManager.controlDevice("servo", command);
                
                JSONObject response = new JSONObject();
                response.put("success", success);
                response.put("command", command);
                response.put("message", success ? "Command sent successfully" : "Failed to send command");
                
                sendJSONResponse(exchange, response.toString());
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        }
    }
    
    class LEDHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                handleCORS(exchange);
                return;
            }
            
            if ("POST".equals(exchange.getRequestMethod())) {
                String command = readRequestBody(exchange);
                System.out.println("📨 LED command from web: " + command);
                
                // Use DeviceManager
                boolean success = deviceManager.controlDevice("led", command);
                
                JSONObject response = new JSONObject();
                response.put("success", success);
                response.put("command", command);
                response.put("message", success ? "LED command sent successfully" : "Failed to send LED command");
                
                sendJSONResponse(exchange, response.toString());
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        }
    }
    
    // Helper methods
    private void sendJSONResponse(HttpExchange exchange, String json) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(200, json.getBytes().length);
        OutputStream os = exchange.getResponseBody();
        os.write(json.getBytes());
        os.close();
    }
    
    private void handleCORS(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, OPTIONS, GET");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        exchange.sendResponseHeaders(204, -1);
    }
    
    private String readRequestBody(HttpExchange exchange) throws IOException {
        InputStreamReader isr = new InputStreamReader(exchange.getRequestBody());
        BufferedReader br = new BufferedReader(isr);
        StringBuilder body = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            body.append(line);
        }
        return body.toString().trim();
    }
    
    
    // Generate konten HTML untuk halaman web
private String getHTMLContent() {
    return "<!DOCTYPE html>\n" +
            "<html lang=\"en\">\n" +
            "<head>\n" +
            "    <meta charset=\"UTF-8\">\n" +
            "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
            "    <title>ESP32 Monitoring System</title>\n" +
            "    <style>\n" +
            "        * { margin: 0; padding: 0; box-sizing: border-box; }\n" +
            "        body { \n" +
            "            font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; \n" +
            "            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); \n" +
            "            min-height: 100vh; \n" +
            "            padding: 20px; \n" +
            "        }\n" +
            "        .container { max-width: 1200px; margin: 0 auto; }\n" +
            "        h1 { \n" +
            "            color: white; \n" +
            "            text-align: center; \n" +
            "            margin-bottom: 30px; \n" +
            "            font-size: 2.5em; \n" +
            "            text-shadow: 2px 2px 4px rgba(0,0,0,0.3); \n" +
            "        }\n" +
            "        .card { \n" +
            "            background: white; \n" +
            "            border-radius: 15px; \n" +
            "            padding: 25px; \n" +
            "            margin-bottom: 20px; \n" +
            "            box-shadow: 0 10px 30px rgba(0,0,0,0.2); \n" +
            "        }\n" +
            "        .stats { \n" +
            "            display: grid; \n" +
            "            grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); \n" +
            "            gap: 15px; \n" +
            "        }\n" +
            "        .stat-box { \n" +
            "            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); \n" +
            "            color: white; \n" +
            "            padding: 20px; \n" +
            "            border-radius: 10px; \n" +
            "            text-align: center; \n" +
            "            transition: transform 0.3s; \n" +
            "        }\n" +
            "        .stat-box:hover { transform: translateY(-5px); }\n" +
            "        .stat-box.led-on { background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%); }\n" +
            "        .stat-box.led-off { background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%); }\n" +
            "        .stat-box.servo-on { background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%); }\n" +
            "        .stat-box.servo-off { background: linear-gradient(135deg, #fa709a 0%, #fee140 100%); }\n" +
            "        .stat-value { \n" +
            "            font-size: 2em; \n" +
            "            font-weight: bold; \n" +
            "            margin: 10px 0; \n" +
            "        }\n" +
            "        .stat-label { \n" +
            "            font-size: 0.85em; \n" +
            "            opacity: 0.9; \n" +
            "            text-transform: uppercase; \n" +
            "            letter-spacing: 1px; \n" +
            "        }\n" +
            "        .control-panel { \n" +
            "            display: flex; \n" +
            "            gap: 10px; \n" +
            "            justify-content: center; \n" +
            "            flex-wrap: wrap; \n" +
            "        }\n" +
            "        button { \n" +
            "            padding: 15px 30px; \n" +
            "            font-size: 1em; \n" +
            "            border: none; \n" +
            "            border-radius: 8px; \n" +
            "            cursor: pointer; \n" +
            "            transition: all 0.3s; \n" +
            "            font-weight: bold; \n" +
            "        }\n" +
            "        .btn-on { background: #4CAF50; color: white; }\n" +
            "        .btn-on:hover { \n" +
            "            background: #45a049; \n" +
            "            transform: translateY(-2px); \n" +
            "            box-shadow: 0 5px 15px rgba(76, 175, 80, 0.4); \n" +
            "        }\n" +
            "        .btn-off { background: #f44336; color: white; }\n" +
            "        .btn-off:hover { \n" +
            "            background: #da190b; \n" +
            "            transform: translateY(-2px); \n" +
            "            box-shadow: 0 5px 15px rgba(244, 67, 54, 0.4); \n" +
            "        }\n" +
            "        .btn-auto { background: #FF9800; color: white; }\n" +
            "        .btn-auto:hover { \n" +
            "            background: #e68900; \n" +
            "            transform: translateY(-2px); \n" +
            "            box-shadow: 0 5px 15px rgba(255, 152, 0, 0.4); \n" +
            "        }\n" +
            "        .btn-refresh { background: #2196F3; color: white; }\n" +
            "        .btn-refresh:hover { \n" +
            "            background: #0b7dda; \n" +
            "            transform: translateY(-2px); \n" +
            "            box-shadow: 0 5px 15px rgba(33, 150, 243, 0.4); \n" +
            "        }\n" +
            "        button:active { transform: translateY(0); }\n" +
            "        table { \n" +
            "            width: 100%; \n" +
            "            border-collapse: collapse; \n" +
            "            margin-top: 15px; \n" +
            "        }\n" +
            "        th, td { \n" +
            "            padding: 12px; \n" +
            "            text-align: left; \n" +
            "            border-bottom: 1px solid #ddd; \n" +
            "        }\n" +
            "        th { \n" +
            "            background: #667eea; \n" +
            "            color: white; \n" +
            "            font-weight: bold; \n" +
            "        }\n" +
            "        tr:hover { background: #f5f5f5; }\n" +
            "        .timestamp { \n" +
            "            font-size: 0.9em; \n" +
            "            color: #666; \n" +
            "            margin-top: 10px; \n" +
            "        }\n" +
            "        h2 { \n" +
            "            color: #333; \n" +
            "            margin-bottom: 15px; \n" +
            "        }\n" +
            "        .control-section {\n" +
            "            display: grid;\n" +
            "            grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));\n" +
            "            gap: 20px;\n" +
            "        }\n" +
            "        .control-box {\n" +
            "            background: #f8f9fa;\n" +
            "            padding: 20px;\n" +
            "            border-radius: 10px;\n" +
            "            border: 2px solid #e9ecef;\n" +
            "        }\n" +
            "        .control-box h3 {\n" +
            "            margin-bottom: 15px;\n" +
            "            color: #495057;\n" +
            "        }\n" +
            "    </style>\n" +
            "</head>\n" +
            "<body>\n" +
            "    <div class=\"container\">\n" +
            "        <h1>🌡️ Sistem Monitoring Ruangan</h1>\n" +
            "        \n" +
            "        <div class=\"card\">\n" +
            "            <h2>📊 Current Status</h2>\n" +
            "            <div class=\"stats\">\n" +
            "                <div class=\"stat-box\">\n" +
            "                    <div class=\"stat-label\">Temperature</div>\n" +
            "                    <div class=\"stat-value\" id=\"temp\">--</div>\n" +
            "                    <div class=\"stat-label\">°C</div>\n" +
            "                </div>\n" +
            "                <div class=\"stat-box\">\n" +
            "                    <div class=\"stat-label\">Humidity</div>\n" +
            "                    <div class=\"stat-value\" id=\"humid\">--</div>\n" +
            "                    <div class=\"stat-label\">%</div>\n" +
            "                </div>\n" +
            "                <div class=\"stat-box\">\n" +
            "                    <div class=\"stat-label\">Light Intensity</div>\n" +
            "                    <div class=\"stat-value\" id=\"ldr\">--</div>\n" +
            "                    <div class=\"stat-label\">LDR Value</div>\n" +
            "                </div>\n" +
            "                <div class=\"stat-box\" id=\"ledBox\">\n" +
            "                    <div class=\"stat-label\">LED Status</div>\n" +
            "                    <div class=\"stat-value\" id=\"ledStatus\">--</div>\n" +
            "                    <div class=\"stat-label\" id=\"ledMode\">--</div>\n" +
            "                </div>\n" +
            "                <div class=\"stat-box\" id=\"servoBox\">\n" +
            "                    <div class=\"stat-label\">Servo Status</div>\n" +
            "                    <div class=\"stat-value\" id=\"servoStatus\">--</div>\n" +
            "                    <div class=\"stat-label\" id=\"servoMode\">--</div>\n" +
            "                </div>\n" +
            "            </div>\n" +
            "            <div class=\"timestamp\" id=\"lastUpdate\">⏱ Last update: --</div>\n" +
            "        </div>\n" +
            "        \n" +
            "        <div class=\"card\">\n" +
            "            <h2>🎮 Device Control</h2>\n" +
            "            <div class=\"control-section\">\n" +
            "                <div class=\"control-box\">\n" +
            "                    <h3>💡 LED Control</h3>\n" +
            "                    <div class=\"control-panel\">\n" +
            "                        <button class=\"btn-on\" onclick=\"controlLED('ON')\">✅ Turn ON</button>\n" +
            "                        <button class=\"btn-off\" onclick=\"controlLED('OFF')\">❌ Turn OFF</button>\n" +
            "                        <button class=\"btn-auto\" onclick=\"controlLED('AUTO')\">🤖 Auto Mode</button>\n" +
            "                    </div>\n" +
            "                </div>\n" +
            "                <div class=\"control-box\">\n" +
            "                    <h3>🔧 Servo Control</h3>\n" +
            "                    <div class=\"control-panel\">\n" +
            "                        <button class=\"btn-on\" onclick=\"controlServo('ON')\">✅ Turn ON</button>\n" +
            "                        <button class=\"btn-off\" onclick=\"controlServo('OFF')\">❌ Turn OFF</button>\n" +
            "                        <button class=\"btn-auto\" onclick=\"controlServo('AUTO')\">🤖 Auto Mode</button>\n" +
            "                    </div>\n" +
            "                </div>\n" +
            "                <div class=\"control-box\">\n" +
            "                    <h3>🔄 System Control</h3>\n" +
            "                    <div class=\"control-panel\">\n" +
            "                        <button class=\"btn-refresh\" onclick=\"refreshData()\">🔄 Refresh Data</button>\n" +
            "                    </div>\n" +
            "                </div>\n" +
            "            </div>\n" +
            "        </div>\n" +
            "        \n" +
            "        <div class=\"card\">\n" +
            "            <h2>📜 History Data (Last 100 Records)</h2>\n" +
            "            <table id=\"dataTable\">\n" +
            "                <thead>\n" +
            "                    <tr>\n" +
            "                        <th>ID</th>\n" +
            "                        <th>Temp (°C)</th>\n" +
            "                        <th>Humidity (%)</th>\n" +
            "                        <th>LDR</th>\n" +
            "                        <th>LED</th>\n" +
            "                        <th>LED Mode</th>\n" +
            "                        <th>Servo</th>\n" +
            "                        <th>Timestamp</th>\n" +
            "                    </tr>\n" +
            "                </thead>\n" +
            "                <tbody id=\"dataBody\">\n" +
            "                    <tr><td colspan=\"8\" style=\"text-align:center;\">Loading data...</td></tr>\n" +
            "                </tbody>\n" +
            "            </table>\n" +
            "        </div>\n" +
            "    </div>\n" +
            "    \n" +
            "    <script>\n" +
            "        function fetchLatestData() {\n" +
            "            fetch('/api/latest')\n" +
            "                .then(res => res.json())\n" +
            "                .then(data => {\n" +
            "                    document.getElementById('temp').textContent = data.temperature.toFixed(1);\n" +
            "                    document.getElementById('humid').textContent = data.humidity.toFixed(1);\n" +
            "                    document.getElementById('ldr').textContent = data.ldrValue;\n" +
            "                    document.getElementById('ledStatus').textContent = data.ledStatus;\n" +
            "                    document.getElementById('ledMode').textContent = data.ledMode + ' Mode';\n" +
            "                    document.getElementById('servoStatus').textContent = data.servoStatus;\n" +
            "                    \n" +
            "                    // Servo mode dengan default value\n" +
            "                    const servoMode = data.servoMode || 'MANUAL';\n" +
            "                    document.getElementById('servoMode').textContent = servoMode + ' Mode';\n" +
            "                    \n" +
            "                    const ledBox = document.getElementById('ledBox');\n" +
            "                    if (data.ledStatus === 'ON') {\n" +
            "                        ledBox.className = 'stat-box led-on';\n" +
            "                    } else {\n" +
            "                        ledBox.className = 'stat-box led-off';\n" +
            "                    }\n" +
            "                    \n" +
            "                    const servoBox = document.getElementById('servoBox');\n" +
            "                    if (data.servoStatus === 'ON') {\n" +
            "                        servoBox.className = 'stat-box servo-on';\n" +
            "                    } else {\n" +
            "                        servoBox.className = 'stat-box servo-off';\n" +
            "                    }\n" +
            "                    \n" +
            "                    document.getElementById('lastUpdate').textContent = '⏱ Last update: ' + new Date(data.timestamp).toLocaleString();\n" +
            "                })\n" +
            "                .catch(err => console.error('Error fetching latest data:', err));\n" +
            "        }\n" +
            "        \n" +
            "        function fetchAllData() {\n" +
            "            fetch('/api/data')\n" +
            "                .then(res => res.json())\n" +
            "                .then(data => {\n" +
            "                    const tbody = document.getElementById('dataBody');\n" +
            "                    tbody.innerHTML = '';\n" +
            "                    \n" +
            "                    if (data.length === 0) {\n" +
            "                        tbody.innerHTML = '<tr><td colspan=\"8\" style=\"text-align:center;\">No data available</td></tr>';\n" +
            "                        return;\n" +
            "                    }\n" +
            "                    \n" +
            "                    data.forEach(item => {\n" +
            "                        const row = `<tr>\n" +
            "                            <td>${item.id}</td>\n" +
            "                            <td>${item.temperature.toFixed(2)}</td>\n" +
            "                            <td>${item.humidity.toFixed(2)}</td>\n" +
            "                            <td>${item.ldrValue}</td>\n" +
            "                            <td>${item.ledStatus}</td>\n" +
            "                            <td>${item.ledMode}</td>\n" +
            "                            <td>${item.servoStatus}</td>\n" +
            "                            <td>${new Date(item.timestamp).toLocaleString()}</td>\n" +
            "                        </tr>`;\n" +
            "                        tbody.innerHTML += row;\n" +
            "                    });\n" +
            "                })\n" +
            "                .catch(err => console.error('Error fetching data:', err));\n" +
            "        }\n" +
            "        \n" +
            "        function controlLED(command) {\n" +
            "            console.log('Sending LED command:', command);\n" +
            "            \n" +
            "            fetch('/api/led', {\n" +
            "                method: 'POST',\n" +
            "                headers: { 'Content-Type': 'text/plain' },\n" +
            "                body: command\n" +
            "            })\n" +
            "            .then(res => res.json())\n" +
            "            .then(data => {\n" +
            "                if (data.success) {\n" +
            "                    alert('✅ LED command sent: ' + data.command);\n" +
            "                    setTimeout(fetchLatestData, 500);\n" +
            "                } else {\n" +
            "                    alert('❌ Failed to send LED command: ' + data.message);\n" +
            "                }\n" +
            "            })\n" +
            "            .catch(error => {\n" +
            "                console.error('Error:', error);\n" +
            "                alert('❌ Error sending LED command: ' + error.message);\n" +
            "            });\n" +
            "        }\n" +
            "        \n" +
            "        function controlServo(command) {\n" +
            "            console.log('Sending servo command:', command);\n" +
            "            \n" +
            "            fetch('/api/servo', {\n" +
            "                method: 'POST',\n" +
            "                headers: { 'Content-Type': 'text/plain' },\n" +
            "                body: command\n" +
            "            })\n" +
            "            .then(res => res.json())\n" +
            "            .then(data => {\n" +
            "                if (data.success) {\n" +
            "                    alert('✅ Servo command sent: ' + data.command);\n" +
            "                    setTimeout(fetchLatestData, 500);\n" +
            "                } else {\n" +
            "                    alert('❌ Failed to send command: ' + data.message);\n" +
            "                }\n" +
            "            })\n" +
            "            .catch(error => {\n" +
            "                console.error('Error:', error);\n" +
            "                alert('❌ Error sending command: ' + error.message);\n" +
            "            });\n" +
            "        }\n" +
            "        \n" +
            "        function refreshData() {\n" +
            "            fetchLatestData();\n" +
            "            fetchAllData();\n" +
            "            alert('🔄 Data refreshed!');\n" +
            "        }\n" +
            "        \n" +
            "        setInterval(fetchLatestData, 3000);\n" +
            "        setInterval(fetchAllData, 10000);\n" +
            "        refreshData();\n" +
            "    </script>\n" +
            "</body>\n" +
            "</html>";
    }
}