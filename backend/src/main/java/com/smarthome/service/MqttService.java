package com.smarthome.service;

import org.eclipse.paho.client.mqttv3.*;
import java.nio.charset.StandardCharsets;

public class MqttService {

    private static volatile MqttService INSTANCE;
    private MqttClient client;
    private final String BROKER_URL = "tcp://localhost:1883"; // Mosquitto adresi
    private final String CLIENT_ID = "SmartHomeBackend";

    // Singleton Erişimi
    public static MqttService getInstance() {
        if (INSTANCE == null) {
            synchronized (MqttService.class) {
                if (INSTANCE == null) {
                    INSTANCE = new MqttService();
                }
            }
        }
        return INSTANCE;
    }

    private MqttService() {
        connect();
    }

    private void connect() {
        try {
            // Persistence'ı Memory yapıyoruz ki dosya sistemiyle uğraşmasın
            client = new MqttClient(BROKER_URL, CLIENT_ID, new org.eclipse.paho.client.mqttv3.persist.MemoryPersistence());
            MqttConnectOptions options = new MqttConnectOptions();
            options.setCleanSession(true);
            options.setAutomaticReconnect(true);
            options.setConnectionTimeout(10);
            
            client.connect(options);
            System.out.println("LOG: MQTT Broker'a bağlanıldı!");
        } catch (MqttException e) {
            System.err.println("HATA: MQTT Bağlantısı başarısız: " + e.getMessage());
        }
    }

    public void publish(String topic, String payload) {
        if (client != null && client.isConnected()) {
            try {
                MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
                message.setQos(1); // En az bir kere gitmesini garanti et
                client.publish(topic, message);
                System.out.println("MQTT Gönderildi -> Konu: " + topic + " | Mesaj: " + payload);
            } catch (MqttException e) {
                e.printStackTrace();
            }
        } else {
            System.err.println("HATA: MQTT Bağlı değil, mesaj gönderilemedi.");
            // Bağlantı kopmuşsa tekrar denenebilir
            connect();
        }
    }
}
