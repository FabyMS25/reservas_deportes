-- Store rezagada activities at 100%; the user-facing form does not enter a percentage.
UPDATE reservas_borderoux rb
SET porcentaje_aplicado = 100.00
FROM reservas r
WHERE rb.id_reserva = r.id_reserva
  AND r.tipo_reserva = 'puntual_resagada'
  AND rb.porcentaje_aplicado IS NULL;

ALTER TABLE reservas_borderoux
    ALTER COLUMN porcentaje_aplicado SET NOT NULL;
