-- New reservations require an observation through the application.
-- Historical rows may have no equivalent text, so do not invent or overwrite it.
ALTER TABLE reservas ADD COLUMN IF NOT EXISTS observaciones varchar(500);
