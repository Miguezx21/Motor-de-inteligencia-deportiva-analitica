# jempe-vision

Módulo de visión computacional para detección de cruces de atletas.
Parte del sistema JEMPE — Sistemas Distribuidos (UDLA).

## Arquitectura

```
Orbbec Astra Pro (depth) → detector.py → mqtt_publisher.py → broker MQTT → Spring Boot
```

## Requisitos

- Python 3.10+
- Windows 10/11 (OMEN HP para desarrollo, ASUS ROG para campo)

## Instalación

```bash
pip install -r requirements.txt
```

Para modo **real** (cámara Orbbec), instalar además:
1. Descargar OpenNI2 SDK: https://structure.io/openni
2. Instalar driver Orbbec Astra para Windows
3. `pip install primesense`
4. En `config/cameras.yaml`, cambiar `mode: "mock"` → `mode: "real"`

## Uso

```bash
# Modo mock (desarrollo sin cámara) — corre en cualquier Windows
python src/main.py

# Modo real (Orbbec Astra Pro conectada por USB 3.0)
python src/main.py --mode real

# ID de sesión personalizado
python src/main.py --sesion ENTRENAMIENTO-2024-001
```

## Tests

```bash
python -m pytest tests/ -v
```

Los tests corren **sin hardware** gracias al modo mock.

## Evento MQTT publicado

Topic: `jempe/crossing`

```json
{
  "atleta_id": null,
  "timestamp_ms": 1700000000000,
  "camara_id": "CAM-A",
  "sesion_id": "SESION-001"
}
```

> `atleta_id` es `null` en MVP v1. Se agrega con OCR en v1.1.

## Estructura

```
jempe-vision/
├── config/
│   └── cameras.yaml      ← configuración de cámaras y MQTT
├── src/
│   ├── detector.py       ← detección de cruce por profundidad
│   ├── mqtt_publisher.py ← publicación de eventos
│   └── main.py           ← punto de entrada
├── tests/
│   └── test_crossing.py  ← tests sin hardware
├── requirements.txt
└── README.md
```
