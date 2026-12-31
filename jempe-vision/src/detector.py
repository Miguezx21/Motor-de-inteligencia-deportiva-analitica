"""
detector.py — Detección de cruce por mapa de profundidad (Orbbec Astra Pro)
Modo MOCK: genera frames sintéticos sin hardware (desarrollo en Windows)
Modo REAL: requiere OpenNI2 + primesense instalado en Windows
"""

import time
import logging
import numpy as np

logger = logging.getLogger(__name__)


class CrossingDetector:
    def __init__(self, camera_config: dict, mode: str = "mock"):
        """
        camera_config: dict con id, virtual_line, depth_threshold_mm, depth_min_mm, depth_max_mm
        mode: "mock" | "real"
        """
        self.cam_id = camera_config["id"]
        self.line = camera_config["virtual_line"]   # [x0, y0, x1, y1]
        self.threshold = camera_config["depth_threshold_mm"]
        self.depth_min = camera_config["depth_min_mm"]
        self.depth_max = camera_config["depth_max_mm"]
        self.mode = mode

        # Estado interno: evita detectar múltiples cruces por el mismo paso
        self._person_in_zone = False
        self._last_crossing_ms = 0
        self._cooldown_ms = 1500   # mínimo 1.5s entre cruces consecutivos

        if mode == "real":
            self._init_real_camera()
        else:
            logger.info("Detector [%s]: modo MOCK activo (sin hardware)", self.cam_id)
            self._mock_frame_count = 0

    # ------------------------------------------------------------------
    # Inicialización cámara real (Orbbec Astra Pro vía OpenNI2)
    # ------------------------------------------------------------------
    def _init_real_camera(self):
        try:
            from openni import openni2
            openni2.initialize()
            self._device = openni2.Device.open_any()
            self._depth_stream = self._device.create_depth_stream()
            self._depth_stream.start()
            logger.info("Detector [%s]: Orbbec Astra Pro inicializada (OpenNI2)", self.cam_id)
        except ImportError:
            logger.error("OpenNI2 no encontrado. Instala: pip install primesense")
            raise
        except Exception as e:
            logger.error("Error al inicializar cámara real: %s", e)
            raise

    # ------------------------------------------------------------------
    # Obtener frame de profundidad
    # ------------------------------------------------------------------
    def _get_depth_frame(self) -> np.ndarray:
        """Retorna un array 2D de profundidades en mm (480x640)."""
        if self.mode == "mock":
            return self._generate_mock_frame()
        else:
            return self._read_real_frame()

    def _read_real_frame(self) -> np.ndarray:
        frame = self._depth_stream.read_frame()
        data = frame.get_buffer_as_uint16()
        depth = np.frombuffer(data, dtype=np.uint16).reshape(480, 640)
        return depth.astype(np.float32)

    def _generate_mock_frame(self) -> np.ndarray:
        """
        Frame sintético: fondo a 1500mm.
        Cada crossing_every_n_frames simula un atleta cruzando (zona < threshold).
        """
        self._mock_frame_count += 1
        frame = np.full((480, 640), 1500.0, dtype=np.float32)

        crossing_period = 90  # cada 90 frames ≈ 3s a 30fps
        frame_in_cycle = self._mock_frame_count % crossing_period

        # Simular atleta cruzando durante 10 frames (≈ 0.3s)
        if 10 <= frame_in_cycle < 20:
            y0, y1 = self.line[1], self.line[3]
            y_mid = (y0 + y1) // 2
            # Atleta en zona: profundidad baja cerca de la línea virtual
            frame[y_mid - 20:y_mid + 20, 280:360] = 800.0

        return frame

    # ------------------------------------------------------------------
    # Lógica de detección de cruce
    # ------------------------------------------------------------------
    def _person_crossing_line(self, depth_frame: np.ndarray) -> bool:
        """
        Extrae la franja de profundidad sobre la línea virtual y detecta
        si hay un objeto dentro del rango válido (persona cruzando).
        """
        x0, y0, x1, y1 = self.line

        # Franja de ±10px alrededor de la línea virtual
        band_y_start = max(0, min(y0, y1) - 10)
        band_y_end   = min(depth_frame.shape[0], max(y0, y1) + 10)

        band = depth_frame[band_y_start:band_y_end, x0:x1]

        # Filtrar píxeles válidos (dentro del rango de la cámara)
        valid = band[(band > self.depth_min) & (band < self.depth_max)]

        if valid.size == 0:
            return False

        # Si la profundidad mínima en la banda cae por debajo del umbral → cruce
        return float(np.min(valid)) < self.threshold

    def check_frame(self, sesion_id: str) -> dict | None:
        """
        Llama a este método por cada frame.
        Retorna dict con datos del cruce si se detectó uno, None si no.
        """
        depth_frame = self._get_depth_frame()
        person_present = self._person_crossing_line(depth_frame)

        now_ms = int(time.time() * 1000)
        cooldown_ok = (now_ms - self._last_crossing_ms) > self._cooldown_ms

        if person_present and not self._person_in_zone and cooldown_ok:
            # Flanco de subida: primera detección del cruce
            self._person_in_zone = True
            self._last_crossing_ms = now_ms
            logger.info("CRUCE detectado [%s] @ %sms (sesion=%s)", self.cam_id, now_ms, sesion_id)
            return {
                "camara_id": self.cam_id,
                "sesion_id": sesion_id,
                "timestamp_ms": now_ms,
            }

        if not person_present:
            self._person_in_zone = False

        return None

    # ------------------------------------------------------------------
    # Limpieza
    # ------------------------------------------------------------------
    def stop(self):
        if self.mode == "real":
            try:
                self._depth_stream.stop()
                from openni import openni2
                openni2.unload()
                logger.info("Detector [%s]: cámara cerrada", self.cam_id)
            except Exception as e:
                logger.warning("Error al cerrar cámara: %s", e)
