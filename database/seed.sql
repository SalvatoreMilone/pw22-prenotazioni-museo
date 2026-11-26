-- Set future visit times when you first load the demo data.
-- Fill only missing descriptions for matching demo visits on later runs.
INSERT INTO visit_slot (id, title, description, starts_at_utc, capacity)
VALUES
    (1, 'Visita alla collezione permanente', 'Un percorso tra opere e oggetti che raccontano la storia della collezione del museo.',
        TIMESTAMP(UTC_DATE() + INTERVAL 1 DAY, '09:00:00'), 8),
    (2, 'Visita guidata alla sala storica', 'Scopri gli ambienti della sala storica e le storie che custodiscono.',
        TIMESTAMP(UTC_DATE() + INTERVAL 2 DAY, '13:00:00'), 1),
    (3, 'Visita alla mostra temporanea', 'Una visita dedicata alla mostra temporanea e alle opere esposte.',
        TIMESTAMP(UTC_DATE() + INTERVAL 3 DAY, '10:00:00'), 6),
    (4, 'Visita al chiostro e al giardino', 'Un percorso tra il chiostro, le piante storiche e l’architettura del giardino.',
        TIMESTAMP(UTC_DATE() + INTERVAL 4 DAY, '11:00:00'), 10),
    (5, 'Laboratorio di osservazione delle opere', 'Una visita partecipata per imparare a leggere forme, colori e dettagli delle opere.',
        TIMESTAMP(UTC_DATE() + INTERVAL 5 DAY, '15:00:00'), 12),
    (6, 'Visita serale alla galleria', 'Una visita guidata in orario serale dedicata ai capolavori della galleria.',
        TIMESTAMP(UTC_DATE() + INTERVAL 6 DAY, '18:00:00'), 8)
AS demo
ON DUPLICATE KEY UPDATE description = IF(visit_slot.title = demo.title AND visit_slot.description = '',
    demo.description, visit_slot.description);
