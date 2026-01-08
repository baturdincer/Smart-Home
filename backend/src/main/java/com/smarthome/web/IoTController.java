package com.smarthome.web;

import com.smarthome.service.MqttService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/iot")
@CrossOrigin(origins = "*")
public class IoTController {

    private final MqttService mqttService = MqttService.getInstance();
    private final String API_SECRET = "SizinGizliSifreniz123";

    /**
     * MQTT Test Endpoint'i
     * Manuel olarak bir cihaza komut göndermek için kullanılır.
     * Kullanım: POST /api/iot/send/living_room_light/ON
     */
    @PostMapping("/send/{deviceId}/{action}")
    public ResponseEntity<String> sendCommand(
            @PathVariable("deviceId") String deviceId,
            @PathVariable("action") String action,
            @RequestHeader(value = "X-API-KEY", required = false) String apiKey) {

        // Güvenlik Kontrolü
        if (apiKey == null || !API_SECRET.equals(apiKey)) {
            return ResponseEntity.status(401).body("Hatalı API Key");
        }

        // Doğrudan MQTT mesajı yayınla
        String topic = "ev/salon/" + deviceId;
        String payload = "{\"device\":\"" + deviceId + "\", \"action\":\"" + action + "\"}";

        mqttService.publish(topic, payload);
        
        return ResponseEntity.ok("MQTT Mesajı Gönderildi -> Topic: " + topic + ", Action: " + action);
    }
    
    // Not: Polling (/poll) metodunu silebilirsiniz, artık ESP8266 MQTT ile dinliyor.
}