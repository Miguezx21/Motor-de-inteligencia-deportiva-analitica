-- =============================================================================
-- V14 - Tabla para identficar la procedencia de los atletas (Fase 4D)
-- De que club viene el atleta, si es de otro club o es independiente. Esto permite filtrar los atletas por procedencia.
-- =============================================================================
--  Inicicalmente todos los atletas son del mismo club (funcionalidad vista a furuto)
-- =============================================================================
ALTER TABLE atleta ADD COLUMN club_procedencia VARCHAR(255);

