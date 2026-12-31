#include <WiFi.h>
#include <MQTT.h>

const char* WIFI_NOMBRE = "TU_RED_WIFI";   // cambiar
const char* WIFI_CLAVE  = "TU_CLAVE_WIFI";     // cambiar
const char* IP_LAPTOP   = "IP_DE_TU_LAPTOP";  // cambiar
const char* TEMA = "jempe/vueltas";

const int PIN_BOTON = 4;
const int PIN_LED = 2;
const unsigned long MINIMO_MS = 7000;

WiFiClient red;
MQTTClient mqtt(256);

String cola[50];          // vueltas pendientes de enviar
int pendientes = 0;
long sesion;              // distingue un arranque de otro
unsigned long ultimoIntento = 0;

bool anterior = HIGH;
bool enCarrera = false;
unsigned long inicio = 0, ultimoCruce = 0, ledDesde = 0;
int vueltas = 0;

void setup() {
  Serial.begin(115200);
  pinMode(PIN_BOTON, INPUT_PULLUP);
  pinMode(PIN_LED, OUTPUT);
  sesion = random(1000, 1000000);
  WiFi.begin(WIFI_NOMBRE, WIFI_CLAVE);
  mqtt.begin(IP_LAPTOP, red);
  Serial.println("Listo. Presiona para la SALIDA.");
}

void enviarPendientes() {
  if (WiFi.status() != WL_CONNECTED) {
  if (millis() - ultimoIntento >= 5000) {
    ultimoIntento = millis();
    Serial.println("sin WiFi");
  }
  return;
}

  if (!mqtt.connected()) {
    if (millis() - ultimoIntento < 5000) return;
    ultimoIntento = millis();
    if (mqtt.connect("esp32-jempe")) Serial.println("MQTT conectado");
    else Serial.println("hay WiFi, pero Mosquitto no responde");
    return;
  }

  // Solo se borra de la cola si el broker confirma (QoS 1)
  if (pendientes > 0 && mqtt.publish(TEMA, cola[0].c_str(), false, 1)) {
    Serial.println("enviado: " + cola[0]);
    for (int i = 1; i < pendientes; i++) cola[i - 1] = cola[i];
    pendientes--;
  }
}

void loop() {
  mqtt.loop();
  bool ahora = digitalRead(PIN_BOTON);
  unsigned long t = millis();

  if (anterior == HIGH && ahora == LOW) {
    if (!enCarrera) {
      enCarrera = true;
      inicio = ultimoCruce = ledDesde = t;
      digitalWrite(PIN_LED, HIGH);
      Serial.println("SALIDA");
    } else if (t - ultimoCruce >= MINIMO_MS) {
      vueltas++;
      float tiempo = (t - ultimoCruce) / 1000.0;
      float total = (t - inicio) / 1000.0;
      Serial.print(vueltas);
      Serial.print(",");
      Serial.println(tiempo, 2);
      if (pendientes < 50) {
        cola[pendientes] = "{\"id\":\"" + String(sesion) + "-" + String(vueltas) +
                           "\",\"vuelta\":" + String(vueltas) +
                           ",\"tiempo_s\":" + String(tiempo, 2) +
                           ",\"total_s\":" + String(total, 2) + "}";
        pendientes++;
      }
      ultimoCruce = ledDesde = t;
      digitalWrite(PIN_LED, HIGH);
    } else {
      Serial.println("ignorado (menos de 7 s)");
    }
  }

  if (t - ledDesde >= 200) digitalWrite(PIN_LED, LOW);

  enviarPendientes();
  anterior = ahora;
  delay(10);
}
