import paho.mqtt.client as mqtt
import json
import os

SERVIDOR_MQTT = "localhost"  # broker
PUERTO = 1883
TEMA = "jempe/vueltas"
# El archivo queda junto a este script
CARPETA = os.path.dirname(os.path.abspath(__file__))
ARCHIVO_JSON = os.path.join(CARPETA, "vueltas.json")

# Cargar datos previos si el archivo ya existe
if os.path.exists(ARCHIVO_JSON):
    with open(ARCHIVO_JSON, "r", encoding="utf-8") as f:
        try:
            registros = json.load(f)
        except json.JSONDecodeError:
            registros = []
else:
    registros = []

ids_guardados = {item["id"] for item in registros if "id" in item}
cliente = mqtt.Client(mqtt.CallbackAPIVersion.VERSION2, "python-receptor", clean_session=False)

def on_connect(client, userdata, flags, reason_code, properties):
    print(f"Conectado con el código de resultado: {reason_code}")
    client.subscribe(TEMA, qos=1)

def guardar():
    # Escribe en un temporal y luego reemplaza: si algo falla, no se daña el original
    temporal = ARCHIVO_JSON + ".tmp"
    with open(temporal, "w", encoding="utf-8") as f:
        json.dump(registros, f, indent=2)
    os.replace(temporal, ARCHIVO_JSON)

def on_message(client, userdata, msg):
    try:
        vuelta = json.loads(msg.payload.decode())
        id_vuelta = vuelta["id"]
    except (ValueError, KeyError, TypeError):
        print(f"Mensaje inválido, ignorado: {msg.payload}")
        return

    if id_vuelta in ids_guardados:
        print(f"Repetida, ignorada: {id_vuelta}")
        return

    registros.append(vuelta)
    guardar()
    ids_guardados.add(id_vuelta)
    print(f"Guardada: {vuelta}")

cliente.on_connect = on_connect
cliente.on_message = on_message

cliente.connect(SERVIDOR_MQTT, PUERTO, 60)
cliente.loop_forever()