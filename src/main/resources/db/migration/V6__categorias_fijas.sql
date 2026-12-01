-- =============================================================================
-- V6 - Categorias fijas del club (catalogo). Nadie las crea, edita ni borra
-- desde la app: solo se consultan y se ven los atletas de cada una.
-- Si una ya existe (por ejemplo en produccion), no se duplica.
-- Para cambiar el catalogo se escribe una migracion nueva (V7, V8...).
-- =============================================================================

INSERT INTO categoria (nombre, rango_edad, descripcion)
SELECT 'Prejuvenil', '14 años', 'Categoría Prejuvenil WSA — 14 años'
WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'Prejuvenil');

INSERT INTO categoria (nombre, rango_edad, descripcion)
SELECT 'Juvenil', '15-17 años', 'Categoría Juvenil WSA — 15 a 17 años'
WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'Juvenil');

INSERT INTO categoria (nombre, rango_edad, descripcion)
SELECT 'Mayores', '18+ años', 'Categoría Mayores WSA — 18 años en adelante'
WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'Mayores');
