package com.smarthome.patterns.commands;

import com.smarthome.config.InMemoryStateStore;
import com.smarthome.service.MqttService;

public class ToggleDeviceCommand implements SmartHomeCommand {

    private final String deviceId;
    private final InMemoryStateStore store = InMemoryStateStore.getInstance();
    private final MqttService mqttService = MqttService.getInstance();

    public ToggleDeviceCommand(String deviceId) {
        this.deviceId = deviceId;
    }

    @Override
    public void execute() {
        store.getDevice(deviceId).ifPresent(device -> {
            // 1. Durumu Tersine Çevir
            boolean newState = !device.isOn();
            device.setOn(newState);
            store.updateDevice(device);

            // 2. MQTT ile Bildir (ON veya OFF)
            String action = newState ? "ON" : "OFF";
            String topic = "ev/salon/" + deviceId;
            String payload = "{\"device\":\"" + deviceId + "\", \"action\":\"" + action + "\"}";
            
            mqttService.publish(topic, payload);
        });
    }
}