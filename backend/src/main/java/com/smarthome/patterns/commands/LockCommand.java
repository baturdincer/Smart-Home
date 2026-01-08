package com.smarthome.patterns.commands;

import com.smarthome.config.InMemoryStateStore;
import com.smarthome.domain.Lock;
import com.smarthome.service.MqttService;

public class LockCommand implements SmartHomeCommand {

    private final String deviceId;
    private final InMemoryStateStore store = InMemoryStateStore.getInstance();
    private final MqttService mqttService = MqttService.getInstance();

    public LockCommand(String deviceId) {
        this.deviceId = deviceId;
    }

    @Override
    public void execute() {
        store.getDevice(deviceId).ifPresent(device -> {
            if (device instanceof Lock) {
                Lock lock = (Lock) device;
                lock.setLocked(true);
                store.updateDevice(lock);
            }
        });

        String topic = "ev/salon/" + deviceId;
        String payload = "{\"device\":\"" + deviceId + "\", \"action\":\"LOCK\"}";
        mqttService.publish(topic, payload);
    }
}