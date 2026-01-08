import serial
import time
import requests
import json

# --- AYARLAR ---
ARDUINO_PORT = 'COM3'  # Windows için COM3, COM4 vb. Mac için /dev/tty...
BAUD_RATE = 9600
BACKEND_URL = "http://localhost:8085/api/iot/poll"
API_KEY = "SizinGizliSifreniz123"

# Dinlenecek Cihazlar
DEVICES = ["living_room_light", "door_lock", "main_thermostat"]

try:
    ser = serial.Serial(ARDUINO_PORT, BAUD_RATE, timeout=1)
    print(f"Baglanti basarili: {ARDUINO_PORT}")
    time.sleep(2) # Arduino reset atar, bekle
except Exception as e:
    print(f"Seri port hatasi: {e}")
    exit()

def poll_backend():
    headers = {"X-API-KEY": API_KEY}
    
    for device_id in DEVICES:
        try:
            # Backend'e sor: Bu cihaz için emir var mı?
            response = requests.get(f"{BACKEND_URL}/{device_id}", headers=headers)
            
            if response.status_code == 200:
                data = response.json()
                # Gelen JSON: {"device": "living_room_light", "action": "ON"}
                
                # JSON'ı String'e çevir ve Arduino'ya gönder
                json_str = json.dumps(data) + "\n"
                ser.write(json_str.encode('utf-8'))
                print(f"ARDUINO'YA GONDERILDI: {json_str.strip()}")
                
        except Exception as e:
            print(f"Backend hatasi: {e}")

def read_from_arduino():
    if ser.in_waiting > 0:
        try:
            line = ser.readline().decode('utf-8').strip()
            if line:
                print(f"[ARDUINO LOG]: {line}")
        except:
            pass

print("--- BRIDGE BASLATILDI (Ctrl+C ile durdur) ---")

while True:
    poll_backend()      # 1. Backend'i kontrol et ve varsa Arduino'ya yaz
    read_from_arduino() # 2. Arduino'dan gelen logları oku
    time.sleep(1)       # 3. Sistemi yormamak için bekle