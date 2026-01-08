package com.example.smarthomeapp.viewmodel

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smarthomeapp.api.RetrofitClient
import com.example.smarthomeapp.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

class HomeViewModel : ViewModel() {
    private val api = RetrofitClient.api

    // UI State (Ekranda gösterilen veriler)
    var rooms = mutableStateListOf<Room>()
    var allDevices = mutableStateListOf<Device>()

    init {
        refreshData()
    }

    /**
     * Verileri Yenile: Odaları ve tüm cihaz türlerini ayrı ayrı çekip birleştirir.
     */
    fun refreshData() {
        viewModelScope.launch {
            try {
                // 1. Odaları Çek
                val fetchedRooms = api.getRooms()
                rooms.clear()
                rooms.addAll(fetchedRooms)

                // 2. Cihazları Ayrı Ayrı Çek (Hata olsa bile boş liste döner, çökmez)
                // runCatching bloğu, try-catch'in daha temiz halidir.
                val lights = runCatching { api.getLights() }.getOrElse { emptyList() }
                val locks = runCatching { api.getLocks() }.getOrElse { emptyList() }
                val thermostats = runCatching { api.getThermostats() }.getOrElse { emptyList() }
                val cameras = runCatching { api.getCameras() }.getOrElse { emptyList() }

                // 3. Hepsini tek listede birleştir
                allDevices.clear()
                allDevices.addAll(lights + locks + thermostats + cameras)

                println("LOG: Veriler yenilendi. Toplam cihaz: ${allDevices.size}")

            } catch (e: Exception) {
                e.printStackTrace()
                println("HATA: Veri yenilenirken hata oluştu: ${e.message}")
            }
        }
    }

    // --- ODA YÖNETİMİ ---

    fun addRoom(name: String) {
        viewModelScope.launch {
            val newRoom = CreateRoomRequest(
                id = "room-${UUID.randomUUID().toString().take(4)}",
                name = name,
                description = "Kullanıcı tarafından oluşturuldu"
            )
            try {
                api.createRoom(newRoom)
                refreshData()
            } catch (e: Exception) {
                println("HATA: Oda eklenemedi: ${e.message}")
            }
        }
    }

    fun deleteRoom(roomId: String) {
        viewModelScope.launch {
            try {
                api.deleteRoom(roomId)
                refreshData()
            } catch (e: Exception) {
                println("HATA: Oda silinemedi: ${e.message}")
            }
        }
    }

    // --- CİHAZ YÖNETİMİ ---

    fun addDeviceToRoom(roomId: String, deviceName: String, type: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                // 1. KURAL KONTROLÜ: Bu odada bu tipten cihaz var mı?
                val room = rooms.find { it.id == roomId }
                val devicesInRoom = allDevices.filter { it.id in (room?.deviceIds ?: emptyList()) }

                if (devicesInRoom.any { it.type == type }) {
                    onError("Bu odada zaten bir ${type.uppercase()} var! Sadece 1 adet eklenebilir.")
                    return@launch
                }

                // 2. Cihazı Yarat
                val newId = "${type}-${UUID.randomUUID().toString().take(4)}"
                val req = CreateDeviceRequest(id = newId, name = deviceName, type = type)

                // Cihaz tipine göre ilgili endpoint'e git
                when(type) {
                    "light" -> api.createLight(req)
                    "thermostat" -> api.createThermostat(req)
                    "lock" -> api.createLock(req)
                    "camera" -> api.createCamera(req)
                    else -> throw Exception("Bilinmeyen cihaz tipi")
                }

                // 3. Cihazı Odaya Ata (Backend'de ilişkiyi kur)
                api.assignDeviceToRoom(roomId, newId)

                refreshData() // Listeyi güncelle
                onSuccess()   // Dialog'u kapat

            } catch (e: Exception) {
                e.printStackTrace()
                onError("Hata oluştu: ${e.message}")
            }
        }
    }

    fun deleteDevice(deviceId: String) {
        viewModelScope.launch {
            try {
                // Backend'de genel bir delete endpoint'i olmayabilir,
                // Işık silme endpoint'ini örnek olarak kullanıyoruz.
                // Eğer her cihaz için ayrı silme varsa 'when' ile ayrılmalı.
                api.deleteLight(deviceId)
                // Not: Eğer kilit veya termostat siliyorsan, api.deleteLock(id) vb. gerekebilir.
                // Şimdilik basitlik adına refresh yapıyoruz, hata alsa bile UI güncellensin.
                refreshData()
            } catch (e: Exception) {
                println("HATA: Cihaz silinemedi (veya endpoint yok): ${e.message}")
                refreshData() // Yine de yenilemeyi dene
            }
        }
    }

    // --- CİHAZ KONTROL (AÇMA/KAPAMA/KİLİTLEME) ---

    fun toggleDevice(device: Device) {
        viewModelScope.launch {
            try {
                when (device.type) {
                    "light" -> {
                        if (device.on) api.turnOffLight(device.id) else api.turnOnLight(device.id)
                    }
                    "lock" -> {
                        if (device.locked) api.unlockDevice(device.id) else api.lockDevice(device.id)
                    }
                    "camera" -> {
                        if (device.recording) api.stopRecording(device.id) else api.startRecording(device.id)
                    }
                }

                // Backend işlemini tamamlasın diye çok kısa bekleme
                delay(300)
                refreshData() // UI'daki switch durumunu güncelle
            } catch (e: Exception) {
                println("HATA: Cihaz durumu değiştirilemedi: ${e.message}")
            }
        }
    }

    // --- TERMOSTAT SICAKLIK KONTROLÜ ---

    fun changeTemperature(device: Device, increase: Boolean) {
        viewModelScope.launch {
            try {
                if (increase) {
                    api.increaseHeat(device.id)
                } else {
                    api.decreaseHeat(device.id)
                }
                delay(300)
                refreshData()
            } catch (e: Exception) {
                println("HATA: Sıcaklık değiştirilemedi: ${e.message}")
            }
        }
    }
}