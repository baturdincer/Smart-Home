package com.smarthome.patterns.commands;

import com.smarthome.config.InMemoryStateStore;
import com.smarthome.domain.Light;
import com.smarthome.service.MqttService;

public class TurnOffLightCommand implements SmartHomeCommand {

    private final String deviceId;
    private final InMemoryStateStore store = InMemoryStateStore.getInstance();
    private final MqttService mqttService = MqttService.getInstance();

    public TurnOffLightCommand(String deviceId) {
        this.deviceId = deviceId;
    }

    @Override
    public void execute() {
        store.getDevice(deviceId).ifPresent(device -> {
            if (device instanceof Light) {
                device.setOn(false);
                store.updateDevice(device);
            }
        });

        String topic = "ev/salon/" + deviceId;
        String payload = "{\"device\":\"" + deviceId + "\", \"action\":\"OFF\"}";
        mqttService.publish(topic, payload);
    }
}