-- =============================================================================
-- V9 - Pruebas de salto (Fase 4A)
--  * Nueva capacidad FUERZA para las pruebas de salto.
--  * Squat Jump (SJ): fuerza concentrica.  CMJ: suma la fase excentrica.
--    El indice elastico (CMJ / SJ) se calcula en la aplicacion, no se guarda.
--  * La envergadura deja de usarse en la afinidad de perfiles: se borran sus
--    valores de referencia (las mediciones historicas se conservan).
-- SQL portable: PostgreSQL y H2 (MODE=PostgreSQL).
-- =============================================================================

ALTER TABLE prueba_fisica DROP CONSTRAINT ck_prueba_capacidad;
ALTER TABLE prueba_fisica ADD CONSTRAINT ck_prueba_capacidad
    CHECK (capacidad IN ('AEROBICA', 'ANAEROBICA', 'FUERZA'));

INSERT INTO prueba_fisica (nombre, capacidad, unidad, mayor_es_mejor, protocolo, obligatoria, activa)
SELECT 'Squat Jump (SJ)', 'FUERZA', 'cm', TRUE,
       'Calentamiento de 10 min. Con zapatillas (no patines), sobre piso firme. Manos en la cadera todo el salto. Bajar a media sentadilla (rodillas a 90 grados), quedarse QUIETO 2 segundos y saltar lo más alto posible SIN rebote previo. Aterrizar con las piernas extendidas. 3 intentos con 1 min de pausa; se registra el mejor. Medición: app My Jump (tiempo de vuelo) o cámara de profundidad. Resultado: centímetros.',
       TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM prueba_fisica WHERE nombre = 'Squat Jump (SJ)');

INSERT INTO prueba_fisica (nombre, capacidad, unidad, mayor_es_mejor, protocolo, obligatoria, activa)
SELECT 'Salto con contramovimiento (CMJ)', 'FUERZA', 'cm', TRUE,
       'Calentamiento de 10 min. Con zapatillas (no patines), sobre piso firme. Manos en la cadera todo el salto. De pie, bajar rápido hasta unos 90 grados e inmediatamente saltar lo más alto posible (un solo movimiento continuo). Aterrizar con las piernas extendidas. 3 intentos con 1 min de pausa; se registra el mejor. Medición: app My Jump (tiempo de vuelo) o cámara de profundidad. Resultado: centímetros.',
       TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM prueba_fisica WHERE nombre = 'Salto con contramovimiento (CMJ)');

DELETE FROM perfil_referencia WHERE variable = 'ENVERGADURA_RATIO';
