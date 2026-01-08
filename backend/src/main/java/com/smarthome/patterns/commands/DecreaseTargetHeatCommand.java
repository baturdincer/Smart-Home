package com.smarthome.patterns.commands;

import com.smarthome.config.InMemoryStateStore;
import com.smarthome.domain.Thermostat;
import com.smarthome.service.MqttService;

public class DecreaseTargetHeatCommand implements SmartHomeCommand {

    private final String deviceId;
    private final double amount;
    private final InMemoryStateStore store = InMemoryStateStore.getInstance();
    private final MqttService mqttService = MqttService.getInstance();

    public DecreaseTargetHeatCommand(String deviceId) {
        this.deviceId = deviceId;
        this.amount = 1.0;
    }

    public DecreaseTargetHeatCommand(String deviceId, double amount) {
        this.deviceId = deviceId;
        this.amount = amount;
    }

    @Override
    public void execute() {
        store.getDevice(deviceId).ifPresent(device -> {
            if (device instanceof Thermostat) {
                Thermostat thermostat = (Thermostat) device;
                
                // 1. Veritabanını Güncelle
                thermostat.decreaseTargetTemperature(amount);
                store.updateDevice(thermostat);

                // 2. MQTT ile Gönder
                double newTarget = thermostat.getTargetTemperature();
                String topic = "ev/salon/" + deviceId;
                String payload = "{\"device\":\"" + deviceId + "\", \"action\":\"TEMP:" + newTarget + "\"}";
                
                mqttService.publish(topic, payload);
            }
        });
    }
}