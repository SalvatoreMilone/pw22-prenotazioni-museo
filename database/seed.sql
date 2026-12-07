-- Set future visit times when you first load the demo data.
-- Fill only missing descriptions for matching demo visits on later runs.
SET NAMES utf8mb4;

INSERT INTO visit_slot (id, title, description, starts_at_utc, capacity)
VALUES
    (1, 'Visita alla collezione permanente', 'Un percorso tra opere e oggetti che raccontano la storia della collezione del museo.',
        TIMESTAMP(UTC_DATE() + INTERVAL 1 DAY, '09:00:00'), 8),
    (2, 'Visita guidata alla sala storica', 'Scopri gli ambienti della sala storica e le storie che custodiscono.',
        TIMESTAMP(UTC_DATE() + INTERVAL 2 DAY, '13:00:00'), 1),
    (3, 'Visita alla mostra temporanea', 'Una visita dedicata alla mostra temporanea e alle opere esposte.',
        TIMESTAMP(UTC_DATE() + INTERVAL 3 DAY, '10:00:00'), 6),
    (4, 'Visita al chiostro e al giardino', 'Un percorso tra il chiostro, le piante storiche e l''architettura del giardino.',
        TIMESTAMP(UTC_DATE() + INTERVAL 4 DAY, '11:00:00'), 10),
    (5, 'Laboratorio di osservazione delle opere', 'Una visita partecipata per imparare a leggere forme, colori e dettagli delle opere.',
        TIMESTAMP(UTC_DATE() + INTERVAL 5 DAY, '15:00:00'), 12),
    (6, 'Visita serale alla galleria', 'Una visita guidata in orario serale dedicata ai capolavori della galleria.',
        TIMESTAMP(UTC_DATE() + INTERVAL 6 DAY, '18:00:00'), 8)
AS demo
ON DUPLICATE KEY UPDATE description = IF(visit_slot.title = demo.title AND visit_slot.description = '',
    demo.description, visit_slot.description);

-- Serialize this optional seed with reservations; never replace existing records.
START TRANSACTION;
SELECT id FROM visit_slot WHERE id IN (1, 3, 4) ORDER BY id FOR UPDATE;
INSERT INTO booking (reference, visit_slot_id, participant_count, created_at_utc, email, phone)
SELECT sample.reference, v.id, sample.participants, UTC_TIMESTAMP(6), sample.email, '+39 000 000 0000'
FROM (
    SELECT 'f2200000-0000-4000-8000-000000000001' AS reference, 1 AS visit_id,
        2 AS participants, 'alba@example.test' AS email
    UNION ALL SELECT 'f2200000-0000-4000-8000-000000000003', 3, 1, 'luca@example.test'
    UNION ALL SELECT 'f2200000-0000-4000-8000-000000000004', 4, 3, 'marta@example.test'
) AS sample
JOIN visit_slot v ON v.id = sample.visit_id
WHERE v.starts_at_utc > UTC_TIMESTAMP(6)
  AND NOT EXISTS (SELECT 1 FROM booking b WHERE b.reference = sample.reference)
  AND v.capacity - COALESCE((SELECT SUM(b.participant_count) FROM booking b WHERE b.visit_slot_id = v.id), 0)
      >= sample.participants;
COMMIT;
