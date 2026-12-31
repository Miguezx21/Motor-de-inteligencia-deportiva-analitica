"""
main.py — Orquestador principal de jempe-vision
Uso:
    python src/main.py                        # modo mock (sin cámara)
    python src/main.py --mode real            # cámara Orbbec real
    python src/main.py --sesion SESION-001    # ID de sesión personalizado
"""

import argparse
import logging
import time
import yaml
import os
import sys

# Permitir imports relativos desde src/
sys.path.insert(0, os.path.dirname(__file__))

from detector import CrossingDetector
from mqtt_publisher import MqttPublisher

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s — %(message)s",
    datefmt="%H:%M:%S",
)
logger = logging.getLogger("jempe-vision")

CONFIG_PATH = os.path.join(os.path.dirname(__file__), "..", "config", "cameras.yaml")


def load_config(path: str) -> dict:
    with open(path, "r", encoding="utf-8") as f:
        return yaml.safe_load(f)


def main():
    parser = argparse.ArgumentParser(description="jempe-vision — detector de cruces")
    parser.add_argument("--mode", choices=["mock", "real"], default=None,
                        help="Sobrescribe el modo del config (mock|real)")
    parser.add_argument("--sesion", default=None,
                        help="ID de sesión (sobrescribe mock.sesion_id del config)")
    args = parser.parse_args()

    config = load_config(CONFIG_PATH)

    mode = args.mode or config.get("mode", "mock")
    sesion_id = args.sesion or config.get("mock", {}).get("sesion_id", "SESION-001")

    logger.info("=" * 50)
    logger.info("jempe-vision arrancando")
    logger.info("  Modo:    %s", mode)
    logger.info("  Sesión:  %s", sesion_id)
    logger.info("=" * 50)

    # Inicializar MQTT
    mqtt_cfg = config["mqtt"]
    publisher = MqttPublisher(
        broker=mqtt_cfg["broker"],
        port=mqtt_cfg["port"],
        topic=mqtt_cfg["topic_crossing"],
        client_id=mqtt_cfg["client_id"],
    )

    # Inicializar detectores (uno por cámara configurada)
    detectors = []
    for cam_cfg in config["cameras"]:
        try:
            det = CrossingDetector(cam_cfg, mode=mode)
            detectors.append(det)
            logger.info("Cámara lista: %s — %s", cam_cfg["id"], cam_cfg["description"])
        except Exception as e:
            logger.error("No se pudo inicializar cámara %s: %s", cam_cfg["id"], e)

    if not detectors:
        logger.error("Sin cámaras disponibles. Abortando.")
        publisher.disconnect()
        sys.exit(1)

    fps_target = config.get("mock", {}).get("fps", 30)
    frame_interval = 1.0 / fps_target

    logger.info("Iniciando loop de detección. Ctrl+C para detener.")

    try:
        while True:
            frame_start = time.time()

            for detector in detectors:
                event = detector.check_frame(sesion_id)
                if event:
                    publisher.publish_crossing(
                        camara_id=event["camara_id"],
                        sesion_id=event["sesion_id"],
                        timestamp_ms=event["timestamp_ms"],
                    )

            # Mantener FPS objetivo
            elapsed = time.time() - frame_start
            sleep_time = frame_interval - elapsed
            if sleep_time > 0:
                time.sleep(sleep_time)

    except KeyboardInterrupt:
        logger.info("Detenido por el usuario.")
    finally:
        for detector in detectors:
            detector.stop()
        publisher.disconnect()
        logger.info("jempe-vision cerrado limpiamente.")


if __name__ == "__main__":
    main()
