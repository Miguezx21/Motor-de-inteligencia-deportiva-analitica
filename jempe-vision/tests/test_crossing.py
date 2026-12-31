"""
test_crossing.py — Tests unitarios sin hardware
Ejecutar: python -m pytest tests/ -v
"""

import sys
import os
import time

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "src"))

from detector import CrossingDetector
from mqtt_publisher import MqttPublisher

# Configuración de cámara mock para tests
MOCK_CAM = {
    "id": "CAM-TEST",
    "description": "Cámara de prueba",
    "virtual_line": [0, 240, 640, 240],
    "depth_threshold_mm": 400,
    "depth_min_mm": 300,
    "depth_max_mm": 2500,
}


class TestCrossingDetector:

    def test_mock_mode_initializes(self):
        """El detector en modo mock no requiere hardware."""
        det = CrossingDetector(MOCK_CAM, mode="mock")
        assert det.cam_id == "CAM-TEST"
        assert det.mode == "mock"
        det.stop()

    def test_mock_frame_shape(self):
        """El frame mock tiene las dimensiones correctas."""
        import numpy as np
        det = CrossingDetector(MOCK_CAM, mode="mock")
        frame = det._get_depth_frame()
        assert frame.shape == (480, 640)
        assert frame.dtype == np.float32
        det.stop()

    def test_no_crossing_on_empty_scene(self):
        """Sin atleta, no se detecta cruce."""
        det = CrossingDetector(MOCK_CAM, mode="mock")
        # Los primeros frames del mock no tienen atleta (ciclo empieza en frame 0)
        det._mock_frame_count = 0
        result = det.check_frame("SESION-TEST")
        # Frame 0 no tiene atleta → None
        assert result is None
        det.stop()

    def test_crossing_detected_in_mock_cycle(self):
        """El mock genera un cruce en el frame correcto del ciclo."""
        det = CrossingDetector(MOCK_CAM, mode="mock")
        # Forzar frame justo antes del cruce simulado (frame 9 → 10 es el primer frame con atleta)
        det._mock_frame_count = 9
        result = det.check_frame("SESION-TEST")
        # Frame 10 (9+1 en check_frame) tiene atleta y cumple cooldown → debe detectar
        assert result is not None
        assert result["camara_id"] == "CAM-TEST"
        assert result["sesion_id"] == "SESION-TEST"
        assert "timestamp_ms" in result
        det.stop()

    def test_cooldown_prevents_double_detection(self):
        """El cooldown evita detectar dos cruces en el mismo paso."""
        det = CrossingDetector(MOCK_CAM, mode="mock")
        det._mock_frame_count = 9

        # Primer cruce
        first = det.check_frame("SESION-TEST")
        assert first is not None

        # Segundo check inmediato (persona sigue en zona, cooldown activo)
        det._mock_frame_count = 10  # frame 11 → persona sigue
        second = det.check_frame("SESION-TEST")
        assert second is None   # cooldown bloquea
        det.stop()

    def test_crossing_event_has_required_fields(self):
        """El evento de cruce incluye todos los campos requeridos por el backend."""
        det = CrossingDetector(MOCK_CAM, mode="mock")
        det._mock_frame_count = 9
        event = det.check_frame("SESION-ABC")
        assert event is not None
        assert set(event.keys()) == {"camara_id", "sesion_id", "timestamp_ms"}
        det.stop()


class TestMqttPublisher:

    def test_publish_crossing_returns_payload(self):
        """publish_crossing devuelve el payload correcto aunque no haya broker."""
        # Sin broker real: MqttPublisher intenta conectar, falla silenciosamente
        pub = MqttPublisher("localhost", 1883, "jempe/test", "test-client")
        payload = pub.publish_crossing("CAM-A", "SESION-001", timestamp_ms=1700000000000)
        assert payload["camara_id"] == "CAM-A"
        assert payload["sesion_id"] == "SESION-001"
        assert payload["timestamp_ms"] == 1700000000000
        assert payload["atleta_id"] is None   # MVP v1: sin OCR
        pub.disconnect()

    def test_payload_structure_matches_backend_contract(self):
        """El payload tiene exactamente los campos que espera el Spring Boot."""
        pub = MqttPublisher("localhost", 1883, "jempe/test", "test-client-2")
        payload = pub.publish_crossing("CAM-B", "SESION-XYZ")
        required_keys = {"atleta_id", "timestamp_ms", "camara_id", "sesion_id"}
        assert required_keys.issubset(set(payload.keys()))
        pub.disconnect()
