/*
 * PROJE: Smart Home Node (MQTT Version)
 * DONANIM: NodeMCU v3 / Wemos D1 Mini
 * PROTOKOL: MQTT (Pub/Sub) - Anlık Tepki
 */

#include <ESP8266WiFi.h>
#include <PubSubClient.h>
#include <ArduinoJson.h>
#include <Servo.h>
#include <DHT.h>

// --- KULLANICI AYARLARI (BURALARI DÜZENLEYİN) ---
const char* ssid = "Wifi_Adiniz";        // Wi-Fi Adı
const char* password = "Wifi_Sifreniz";  // Wi-Fi Şifresi
const char* mqtt_server = "192.168.1.35"; // Bilgisayarınızın IPv4 Adresi

// --- DONANIM PINLERİ (NodeMCU) ---
#define PIN_LIGHT D1      // Işık (LED/Röle)
#define PIN_LOCK D2       // Kilit (Servo)
#define PIN_DHT D3        // Termostat (DHT11)
#define PIN_CAMERA_LED D4 // Kamera Kayıt Işığı (Simülasyon için)

// --- NESNELER ---
WiFiClient espClient;
PubSubClient client(espClient);
Servo lockServo;
DHT dht(PIN_DHT, DHT11);

// --- DEĞİŞKENLER ---
float targetTemp = 22.0;

void setup() {
  Serial.begin(115200);
  
  // Donanımları Başlat
  pinMode(PIN_LIGHT, OUTPUT);
  digitalWrite(PIN_LIGHT, LOW); // Başlangıçta Kapalı
  
  pinMode(PIN_CAMERA_LED, OUTPUT);
  digitalWrite(PIN_CAMERA_LED, LOW);

  lockServo.attach(PIN_LOCK);
  lockServo.write(0); // Başlangıçta Kilitli
  
  dht.begin();

  // Bağlantıları Başlat
  setup_wifi();
  client.setServer(mqtt_server, 1883);
  client.setCallback(callback); // Mesaj gelince bu fonksiyon çalışacak
}

void setup_wifi() {
  delay(10);
  Serial.println();
  Serial.print("Wi-Fi Baglaniyor: ");
  Serial.println(ssid);

  WiFi.begin(ssid, password);

  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }

  Serial.println("\nWi-Fi BAGLANDI!");
  Serial.print("IP Adresi: ");
  Serial.println(WiFi.localIP());
}

// *** BU FONKSİYON BACKEND'DEN MESAJ GELDİĞİNDE ÇALIŞIR ***
void callback(char* topic, byte* payload, unsigned int length) {
  // 1. Gelen Mesajı String'e Çevir
  String message = "";
  for (int i = 0; i < length; i++) {
    message += (char)payload[i];
  }
  
  Serial.print("MQTT Mesaj Geldi [");
  Serial.print(topic);
  Serial.print("]: ");
  Serial.println(message);

  // 2. JSON Parse Et
  StaticJsonDocument<200> doc;
  DeserializationError error = deserializeJson(doc, message);

  if (error) {
    Serial.print("JSON Hatasi: ");
    Serial.println(error.c_str());
    return;
  }

  const char* deviceId = doc["device"];
  String action = doc["action"].as<String>();

  // 3. EYLEMLERİ GERÇEKLEŞTİR
  
  // --- IŞIK KONTROLÜ ---
  if (strcmp(deviceId, "living_room_light") == 0) {
    if (action == "ON") {
      digitalWrite(PIN_LIGHT, HIGH);
      Serial.println(">> ISIK ACILDI");
    } else if (action == "OFF") {
      digitalWrite(PIN_LIGHT, LOW);
      Serial.println(">> ISIK KAPANDI");
    }
  }
  
  // --- KAPI KİLİDİ ---
  else if (strcmp(deviceId, "door_lock") == 0) {
    if (action == "UNLOCK") {
      lockServo.write(90); // Açık Pozisyon
      Serial.println(">> KAPI KILIDI ACILDI");
    } else if (action == "LOCK") {
      lockServo.write(0); // Kilitli Pozisyon
      Serial.println(">> KAPI KILITLENDI");
    }
  }

  // --- TERMOSTAT ---
  else if (strcmp(deviceId, "main_thermostat") == 0) {
    if (action.startsWith("TEMP:")) {
      String valStr = action.substring(5); // "TEMP:" kısmını at
      targetTemp = valStr.toFloat();
      Serial.print(">> YENI HEDEF SICAKLIK: ");
      Serial.println(targetTemp);
      // Burada kombi rölesi tetiklenebilir
    }
  }

  // --- KAMERA (SİMÜLASYON) ---
  else if (strcmp(deviceId, "camera-1") == 0) {
    if (action == "RECORDING_START") {
      digitalWrite(PIN_CAMERA_LED, HIGH);
      Serial.println(">> KAMERA KAYDA BASLADI");
    } else if (action == "RECORDING_STOP") {
      digitalWrite(PIN_CAMERA_LED, LOW);
      Serial.println(">> KAMERA KAYDI DURDU");
    }
  }
}

void reconnect() {
  // Bağlantı koparsa tekrar bağlanana kadar döngüde kal
  while (!client.connected()) {
    Serial.print("MQTT Baglantisi deneniyor...");
    String clientId = "ESP8266Client-";
    clientId += String(random(0xffff), HEX);
    
    // Bağlanmayı Dene
    if (client.connect(clientId.c_str())) {
      Serial.println("BAGLANDI!");
      
      // *** ABONELİKLER (Subscribe) ***
      // "ev/salon/#" diyerek o odadaki TÜM cihazların mesajlarını dinliyoruz.
      // # işareti "joker" karakterdir, salon altındaki her şeyi kapsar.
      client.subscribe("ev/salon/#");
      Serial.println("Abone olundu: ev/salon/#");
      
    } else {
      Serial.print("Hata, rc=");
      Serial.print(client.state());
      Serial.println(" 5 saniye bekleniyor...");
      delay(5000);
    }
  }
}

void loop() {
  if (!client.connected()) {
    reconnect();
  }
  client.loop(); // MQTT'yi canlı tutar ve gelen mesajları dinler
}