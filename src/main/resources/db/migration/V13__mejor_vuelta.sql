-- =============================================================================
-- V13 - Mejor tiempo de vuelta por atleta (Fase 4D)
--  Referencia (en segundos) para calcular el ritmo objetivo por bloque:
--  tiempo_objetivo = mejor_vuelta / (esfuerzo% / 100). Lo registra el entrenador.
-- =============================================================================
ALTER TABLE atleta ADD COLUMN mejor_vuelta_seg DOUBLE PRECISION;
