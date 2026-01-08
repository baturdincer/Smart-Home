package com.smarthome.patterns.commands;

import com.smarthome.config.InMemoryStateStore;
import com.smarthome.domain.Camera;
import com.smarthome.service.MqttService; // MQTT Eklendi

public class StopRecordingCommand implements SmartHomeCommand {

    private final String deviceId;
    private final InMemoryStateStore store = InMemoryStateStore.getInstance();
    private final MqttService mqttService = MqttService.getInstance(); // Singleton

    public StopRecordingCommand(String deviceId) {
        this.deviceId = deviceId;
    }

    @Override
    public void execute() {
        // 1. Sanal Durumu Güncelle (RAM)
        store.getDevice(deviceId).ifPresent(device -> {
            if (device instanceof Camera) {
                Camera camera = (Camera) device;
                camera.setRecording(false);
                store.updateDevice(camera);
            }
        });

        // 2. MQTT ile Gerçek Kameraya Emir Gönder
        // Topic: ev/salon/{deviceId}
        // Action: RECORDING_STOP
        String topic = "ev/salon/" + deviceId;
        String payload = "{\"device\":\"" + deviceId + "\", \"action\":\"RECORDING_STOP\"}";
        
        mqttService.publish(topic, payload);
    }
}