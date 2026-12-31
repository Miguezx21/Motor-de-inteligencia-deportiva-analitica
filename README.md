# JEMPE - Sistemas Distribuidos

Prototipo de banco del cronometro de vueltas.

```
boton -> ESP32 -> WiFi/MQTT (QoS 1) -> Mosquitto -> servicio/recibir.py -> vueltas.json
```

| Carpeta | Contenido |
|---|---|
| esp32/ | Firmware: cuenta vueltas y las guarda en cola si no hay red (libreria "MQTT" de Joel Gaehwiler) |
| broker/ | Configuracion de Mosquitto |
| servicio/ | Consumidor en Python (paho-mqtt 2), sin duplicados |
| jempe-vision/ | Modulo de vision (con modo simulado) |

## Uso
1. Completar WiFi e IP en `esp32/contar_mqtt/contar_mqtt.ino`. No subir esos valores al repositorio.
2. `mosquitto -c broker/mosquitto.conf -v`
3. `pip install "paho-mqtt>=2"` y `python servicio/recibir.py`

## Limitaciones
- `allow_anonymous true` es solo para pruebas en una red propia.
- Mosquitto aun no guarda en disco: un reinicio del broker pierde lo retenido.
- El boton simula el cruce; no valida la precision de los tiempos.
