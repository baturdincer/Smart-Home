package com.example.smarthomeapp.api
import com.example.smarthomeapp.model.*
import retrofit2.Response
import retrofit2.http.*

interface SmartHomeApi {
    // --- GENEL LİSTELEME ---
    @GET("/api/rooms")
    suspend fun getRooms(): List<Room>

    @GET("/api/lights")
    suspend fun getLights(): List<Device>

    @GET("/api/locks")
    suspend fun getLocks(): List<Device>

    @GET("/api/thermostats")
    suspend fun getThermostats(): List<Device>

    @GET("/api/cameras")
    suspend fun getCameras(): List<Device>

    // --- YARATMA & SİLME & ATAMA ---
    @POST("/api/rooms")
    suspend fun createRoom(@Body req: CreateRoomRequest): Room

    @DELETE("/api/rooms/{id}")
    suspend fun deleteRoom(@Path("id") id: String): Response<Void>

    @POST("/api/rooms/{roomId}/devices/{deviceId}")
    suspend fun assignDeviceToRoom(@Path("roomId") r: String, @Path("deviceId") d: String): Response<Void>

    @POST("/api/lights")
    suspend fun createLight(@Body req: CreateDeviceRequest): Device

    @POST("/api/locks")
    suspend fun createLock(@Body req: CreateDeviceRequest): Device

    @POST("/api/thermostats")
    suspend fun createThermostat(@Body req: CreateDeviceRequest): Device

    @POST("/api/cameras")
    suspend fun createCamera(@Body req: CreateDeviceRequest): Device

    @DELETE("/api/lights/{id}")
    suspend fun deleteLight(@Path("id") id: String): Response<Void>
    // Diğer delete endpointleri backendde varsa eklenebilir, yoksa bu örnek yeterli.

    // --- AKSİYON KOMUTLARI (Backend Command Pattern Tetikleyicileri) ---

    // Işıklar
    @POST("/api/lights/{id}/turn-on")
    suspend fun turnOnLight(@Path("id") id: String): Response<Void>

    @POST("/api/lights/{id}/turn-off")
    suspend fun turnOffLight(@Path("id") id: String): Response<Void>

    // Kilitler
    @POST("/api/locks/{id}/lock")
    suspend fun lockDevice(@Path("id") id: String): Response<Void>

    @POST("/api/locks/{id}/unlock")
    suspend fun unlockDevice(@Path("id") id: String): Response<Void>

    // Termostatlar
    @POST("/api/thermostats/{id}/increase-target-heat")
    suspend fun increaseHeat(@Path("id") id: String): Response<Void>

    @POST("/api/thermostats/{id}/decrease-target-heat")
    suspend fun decreaseHeat(@Path("id") id: String): Response<Void>

    // Kameralar
    @POST("/api/cameras/{id}/start-recording")
    suspend fun startRecording(@Path("id") id: String): Response<Void>

    @POST("/api/cameras/{id}/stop-recording")
    suspend fun stopRecording(@Path("id") id: String): Response<Void>
}