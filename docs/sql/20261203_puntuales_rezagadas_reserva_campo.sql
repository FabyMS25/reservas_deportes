-- Activity-based reservations store their complexes and optional sports fields
-- on each activity, so the parent reservation does not require a field.
ALTER TABLE reservas
    DROP CONSTRAINT IF EXISTS chk_reserva_campo;

ALTER TABLE reservas
    ADD CONSTRAINT chk_reserva_campo
    CHECK (
        (tipo_reserva IN ('borderoux', 'puntual_resagada') AND id_campo IS NULL)
        OR
        (tipo_reserva NOT IN ('borderoux', 'puntual_resagada') AND id_campo IS NOT NULL)
    );
