-- Allow Borderoux talonarios to be registered without a printed ticket range.
ALTER TABLE reservas_borderoux_talonarios
    ALTER COLUMN numero_inicial DROP NOT NULL,
    ALTER COLUMN numero_final DROP NOT NULL;
