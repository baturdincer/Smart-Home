package com.smarthome.patterns.commands;

import com.smarthome.config.InMemoryStateStore;
import com.smarthome.domain.Light;
import com.smarthome.service.MqttService;

public class TurnOnLightCommand implements SmartHomeCommand {

    private final String deviceId;
    private final InMemoryStateStore store = InMemoryStateStore.getInstance();
    private final MqttService mqttService = MqttService.getInstance(); // MQTT Servisi

    public TurnOnLightCommand(String deviceId) {
        this.deviceId = deviceId;
    }

    @Override
    public void execute() {
        // 1. Backend'deki RAM verisini güncelle (Sanal Durum)
        store.getDevice(deviceId).ifPresent(device -> {
            if (device instanceof Light) {
                device.setOn(true);
                store.updateDevice(device);
            }
        });

        // 2. MQTT ile Gerçek Cihaza Emir Gönder
        // Topic yapısı: ev/salon/{deviceId}
        // Payload: JSON formatında
        String topic = "ev/salon/" + deviceId;
        String payload = "{\"device\":\"" + deviceId + "\", \"action\":\"ON\"}";
        
        mqttService.publish(topic, payload);
    }
}