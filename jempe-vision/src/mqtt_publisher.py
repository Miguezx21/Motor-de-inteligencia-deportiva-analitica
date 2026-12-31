"""
mqtt_publisher.py — Publicador de eventos de cruce al broker MQTT
Independiente del hardware: funciona con mock y con cámara real.
"""

import json
import time
import logging
import paho.mqtt.client as mqtt

logger = logging.getLogger(__name__)


class MqttPublisher:
    def __init__(self, broker: str, port: int, topic: str, client_id: str):
        self.topic = topic
        self.client = mqtt.Client(client_id=client_id)
        self.client.on_connect = self._on_connect
        self.client.on_disconnect = self._on_disconnect
        self._connected = False

        try:
            self.client.connect(broker, port, keepalive=60)
            self.client.loop_start()
            # Esperar conexión (máx 3 segundos)
            timeout = 3.0
            start = time.time()
            while not self._connected and (time.time() - start) < timeout:
                time.sleep(0.1)
            if not self._connected:
                logger.warning("MQTT: no se pudo conectar en %ss — eventos se descartarán", timeout)
        except Exception as e:
            logger.error("MQTT: error al conectar: %s", e)

    def _on_connect(self, client, userdata, flags, rc):
        if rc == 0:
            self._connected = True
            logger.info("MQTT: conectado al broker")
        else:
            logger.error("MQTT: fallo de conexión, código %s", rc)

    def _on_disconnect(self, client, userdata, rc):
        self._connected = False
        logger.warning("MQTT: desconectado (rc=%s)", rc)

    def publish_crossing(self, camara_id: str, sesion_id: str, timestamp_ms: int = None):
        """
        Publica un evento de cruce.
        Payload: { atleta_id, timestamp_ms, camara_id, sesion_id }
        atleta_id es None en MVP v1 (sin OCR); se agrega en v1.1
        """
        if timestamp_ms is None:
            timestamp_ms = int(time.time() * 1000)

        payload = {
            "atleta_id": None,       # MVP v1: sin OCR — se asigna manualmente post-sesión
            "timestamp_ms": timestamp_ms,
            "camara_id": camara_id,
            "sesion_id": sesion_id,
        }

        message = json.dumps(payload)

        if self._connected:
            result = self.client.publish(self.topic, message, qos=1)
            if result.rc == mqtt.MQTT_ERR_SUCCESS:
                logger.info("MQTT: cruce publicado → %s", message)
            else:
                logger.error("MQTT: fallo al publicar (rc=%s)", result.rc)
        else:
            logger.warning("MQTT: sin conexión — evento descartado: %s", message)

        return payload

    def disconnect(self):
        self.client.loop_stop()
        self.client.disconnect()
        logger.info("MQTT: desconectado limpiamente")
