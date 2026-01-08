package com.smarthome.patterns.commands;

import com.smarthome.config.InMemoryStateStore;
import com.smarthome.domain.Thermostat;
import com.smarthome.service.MqttService;

public class SetTargetHeatCommand implements SmartHomeCommand {

    private final String deviceId;
    private final double targetTemperature;
    private final InMemoryStateStore store = InMemoryStateStore.getInstance();
    private final MqttService mqttService = MqttService.getInstance();

    public SetTargetHeatCommand(String deviceId, double targetTemperature) {
        this.deviceId = deviceId;
        this.targetTemperature = targetTemperature;
    }

    @Override
    public void execute() {
        store.getDevice(deviceId).ifPresent(device -> {
            if (device instanceof Thermostat) {
                Thermostat thermostat = (Thermostat) device;
                thermostat.setTargetTemperature(targetTemperature);
                store.updateDevice(thermostat);
                
                // MQTT Mesajı: TEMP:24.5
                String topic = "ev/salon/" + deviceId;
                String payload = "{\"device\":\"" + deviceId + "\", \"action\":\"TEMP:" + targetTemperature + "\"}";
                mqttService.publish(topic, payload);
            }
        });
    }
}