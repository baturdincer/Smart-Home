package com.smarthome.config;

import com.smarthome.domain.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Singleton pattern example.
 *
 * This class acts as a very simple in-memory "database" shared by all services.
 * It also manages the IoT Command Queue for Arduino communication.
 */
public class InMemoryStateStore {

    // --- Singleton pattern boilerplate ---
    private static volatile InMemoryStateStore INSTANCE;

    private InMemoryStateStore() {
        bootstrap();
    }

    public static InMemoryStateStore getInstance() {
        if (INSTANCE == null) {
            synchronized (InMemoryStateStore.class) {
                if (INSTANCE == null) {
                    INSTANCE = new InMemoryStateStore();
                }
            }
        }
        return INSTANCE;
    }
    // --- end Singleton boilerplate ---

    // --- DATA STORAGE ---
    private final Map<String, Device> devices = new ConcurrentHashMap<>();
    private final Map<String, Scene> scenes = new ConcurrentHashMap<>();
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();

    // --- IOT COMMAND QUEUES (POSTA KUTUSU) ---
    // Buranın "new ConcurrentHashMap<>()" ile başlatılması 500 hatasını önler.
    private final Map<String, Queue<String>> deviceCommandQueues = new ConcurrentHashMap<>();

    private void bootstrap() {
        // Create rooms first
        Room livingRoom = new Room("room-living", "Living Room", "Main living area");
        Room bedroom = new Room("room-bedroom", "Master Bedroom", "Main bedroom");
        Room kitchen = new Room("room-kitchen", "Kitchen", "Kitchen area");
        rooms.put(livingRoom.getId(), livingRoom);
        rooms.put(bedroom.getId(), bedroom);
        rooms.put(kitchen.getId(), kitchen);

        // Create devices using inheritance
        Light livingRoomLight = new Light("living_room_light", "Living Room Light");
        Light bedroomLight = new Light("bedroom_light", "Bedroom Light"); // ID'leri basitleştirdim
        Thermostat livingRoomThermostat = new Thermostat("main_thermostat", "Living Room Thermostat");
        Thermostat bedroomThermostat = new Thermostat("thermostat-2", "Bedroom Thermostat");
        Lock frontDoorLock = new Lock("door_lock", "Front Door Lock", true, livingRoom.getId());
        Lock bedroomLock = new Lock("lock-2", "Bedroom Door Lock", true, bedroom.getId());
        Camera livingRoomCamera = new Camera("camera-1", "Living Room Camera", true, livingRoom.getId());
        Camera kitchenCamera = new Camera("camera-2", "Kitchen Camera", false, kitchen.getId());

        // Store devices
        devices.put(livingRoomLight.getId(), livingRoomLight);
        devices.put(bedroomLight.getId(), bedroomLight);
        devices.put(livingRoomThermostat.getId(), livingRoomThermostat);
        devices.put(bedroomThermostat.getId(), bedroomThermostat);
        devices.put(frontDoorLock.getId(), frontDoorLock);
        devices.put(bedroomLock.getId(), bedroomLock);
        devices.put(livingRoomCamera.getId(), livingRoomCamera);
        devices.put(kitchenCamera.getId(), kitchenCamera);

        // Add devices to rooms
        livingRoom.addDevice(livingRoomLight.getId());
        livingRoom.addDevice(livingRoomThermostat.getId());
        livingRoom.addDevice(frontDoorLock.getId());
        livingRoom.addDevice(livingRoomCamera.getId());
        bedroom.addDevice(bedroomLight.getId());
        bedroom.addDevice(bedroomThermostat.getId());
        bedroom.addDevice(bedroomLock.getId());
        kitchen.addDevice(kitchenCamera.getId());

        // Create scenes
        Scene evening = new Scene("scene-evening", "Evening mode", List.of(livingRoomLight.getId(), livingRoomThermostat.getId()));
        scenes.put(evening.getId(), evening);
    }

    // --- GENERIC DEVICE CRUD ---

    public Collection<Device> getDevices() {
        return devices.values();
    }

    public Optional<Device> getDevice(String id) {
        return Optional.ofNullable(devices.get(id));
    }

    public void updateDevice(Device device) {
        devices.put(device.getId(), device);
    }

    public void addDevice(Device device) {
        devices.put(device.getId(), device);
        if (device.getRoomId() != null) {
            getRoom(device.getRoomId()).ifPresent(room -> room.addDevice(device.getId()));
        }
    }

    public boolean deleteDevice(String id) {
        Device removed = devices.remove(id);
        if (removed != null) {
            if (removed.getRoomId() != null) {
                getRoom(removed.getRoomId()).ifPresent(room -> room.removeDevice(id));
            }
            scenes.values().forEach(scene -> scene.getDeviceIds().remove(id));
        }
        return removed != null;
    }

    // --- TYPE-SPECIFIC GETTERS (COMMAND SINIFLARI İÇİN GEREKLİ) ---
    // Bu metodlar olmadan Command sınıflarınızdaki "store.getLight(...)" kısımları hata verir.

    public Optional<Light> getLight(String id) {
        return getDevice(id)
                .filter(device -> device instanceof Light)
                .map(device -> (Light) device);
    }

    public Optional<Thermostat> getThermostat(String id) {
        return getDevice(id)
                .filter(device -> device instanceof Thermostat)
                .map(device -> (Thermostat) device);
    }

    public Optional<Lock> getLock(String id) {
        return getDevice(id)
                .filter(device -> device instanceof Lock)
                .map(device -> (Lock) device);
    }

    public Optional<Camera> getCamera(String id) {
        return getDevice(id)
                .filter(device -> device instanceof Camera)
                .map(device -> (Camera) device);
    }

    // --- ROOM CRUD ---

    public Collection<Room> getRooms() {
        return rooms.values();
    }

    public Optional<Room> getRoom(String id) {
        return Optional.ofNullable(rooms.get(id));
    }

    public void addRoom(Room room) {
        rooms.put(room.getId(), room);
    }

    public void updateRoom(Room room) {
        rooms.put(room.getId(), room);
    }

    public boolean deleteRoom(String id) {
        Room removed = rooms.remove(id);
        if (removed != null) {
            devices.values().forEach(device -> {
                if (id.equals(device.getRoomId())) {
                    device.setRoomId(null);
                }
            });
        }
        return removed != null;
    }

    // --- SCENE CRUD ---

    public Collection<Scene> getScenes() {
        return scenes.values();
    }

    public Optional<Scene> getScene(String id) {
        return Optional.ofNullable(scenes.get(id));
    }

    public void addScene(Scene scene) {
        scenes.put(scene.getId(), scene);
    }

    public void updateScene(Scene scene) {
        scenes.put(scene.getId(), scene);
    }

    public boolean deleteScene(String id) {
        return scenes.remove(id) != null;
    }

    // --- IOT COMMAND QUEUE METHODS (ARDUINO İLETİŞİMİ) ---

    // 1. KUTUYA KOMUT ATMA (Command Sınıfları Kullanır)
    public void addCommandForDevice(String deviceId, String action) {
        // computeIfAbsent: Eğer key yoksa yeni kuyruk oluşturur, varsa olanı getirir.
        deviceCommandQueues.computeIfAbsent(deviceId, k -> new ConcurrentLinkedQueue<>()).add(action);
        System.out.println("LOG: Arduino için kuyruğa eklendi: " + deviceId + " -> " + action);
    }

    // 2. KUTUDAN KOMUT ALMA (IoTController Kullanır)
    public String popCommandForDevice(String deviceId) {
        Queue<String> queue = deviceCommandQueues.get(deviceId);
        
        // Kuyruk varsa ve boş değilse
        if (queue != null && !queue.isEmpty()) {
            return queue.poll(); // Komutu al ve kuyruktan sil
        }
        return null; // Komut yok
    }
}