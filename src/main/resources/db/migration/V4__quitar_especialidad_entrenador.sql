-- =============================================================================
-- V4 - El entrenador ya no tiene "especialidad" (no aplica en el club).
-- La especialidad del ATLETA (Velocidad / Fondo) no se toca.
-- =============================================================================
ALTER TABLE entrenador DROP COLUMN especialidad;
