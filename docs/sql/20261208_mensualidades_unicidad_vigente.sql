-- Execute in a transaction before deploying the matching application changes.
-- The unique index preserves cancelled/expired history and protects against
-- concurrent creation of two active charges for the same enrollment and month.
BEGIN;
ALTER TABLE reservas_periodo ADD COLUMN IF NOT EXISTS vigente boolean NOT NULL DEFAULT true;
UPDATE reservas_periodo rp
SET vigente = (NOT rp.estado AND UPPER(COALESCE(r.estado_reserva, '')) NOT IN ('CANCELADA', 'EXPIRADA'))
FROM reservas r WHERE r.id_reserva = rp.id_reserva;

ALTER TABLE reservas_periodo DROP CONSTRAINT IF EXISTS uk_res_periodo_base_estudiante_periodo;
DROP INDEX IF EXISTS uk_res_periodo_base_estudiante_periodo;
CREATE UNIQUE INDEX IF NOT EXISTS uk_res_periodo_inscripcion_mes_vigente
    ON reservas_periodo (id_inscripcion_escuela, mes, "año") WHERE vigente;

CREATE OR REPLACE FUNCTION actualizar_vigencia_periodo() RETURNS trigger AS $$
DECLARE estado_padre text;
BEGIN
    SELECT estado_reserva INTO estado_padre FROM reservas WHERE id_reserva = NEW.id_reserva FOR SHARE;
    NEW.vigente := NOT NEW.estado AND UPPER(COALESCE(estado_padre, '')) NOT IN ('CANCELADA', 'EXPIRADA');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
DROP TRIGGER IF EXISTS trg_vigencia_periodo ON reservas_periodo;
CREATE TRIGGER trg_vigencia_periodo BEFORE INSERT OR UPDATE OF id_reserva, estado ON reservas_periodo
    FOR EACH ROW EXECUTE FUNCTION actualizar_vigencia_periodo();

CREATE OR REPLACE FUNCTION actualizar_vigencia_periodos_reserva() RETURNS trigger AS $$
BEGIN
    UPDATE reservas_periodo SET vigente = (NOT estado AND UPPER(COALESCE(NEW.estado_reserva, '')) NOT IN ('CANCELADA', 'EXPIRADA'))
        WHERE id_reserva = NEW.id_reserva;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
DROP TRIGGER IF EXISTS trg_vigencia_periodos_reserva ON reservas;
CREATE TRIGGER trg_vigencia_periodos_reserva AFTER UPDATE OF estado_reserva ON reservas
    FOR EACH ROW WHEN (OLD.estado_reserva IS DISTINCT FROM NEW.estado_reserva)
    EXECUTE FUNCTION actualizar_vigencia_periodos_reserva();
COMMIT;
