package com.example.smarthomeapp.model

// Oda Modeli
data class Room(
    val id: String,
    val name: String,
    val description: String,
    val deviceIds: List<String> = emptyList() // Odadaki cihazların ID listesi
)

// Cihaz Modeli (Tüm tipler için ortak)
data class Device(
    val id: String,
    val name: String,
    val type: String, // "light", "thermostat", "lock", "camera"
    val roomId: String?,
    // Durumlar
    val on: Boolean = false,
    val locked: Boolean = false,
    val recording: Boolean = false,
    val targetTemperature: Double? = null,
    val currentTemperature: Double? = null
)

// Cihaz Ekleme İsteği (Backend DTO'suna uygun)
data class CreateDeviceRequest(
    val id: String,
    val name: String,
    val type: String // Backend'e hangi tipte oluşturacağını söylemek için
)

// Oda Ekleme İsteği
data class CreateRoomRequest(
    val id: String,
    val name: String,
    val description: String
)