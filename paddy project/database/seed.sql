USE paddy_booking;

INSERT INTO procurement_centers (name, location, start_date, end_date, active) VALUES
('Thanjavur DPC', 'Thanjavur, Tamil Nadu', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), TRUE),
('Tiruvarur DPC', 'Tiruvarur, Tamil Nadu', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), TRUE),
('Nagapattinam DPC', 'Nagapattinam, Tamil Nadu', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), TRUE),
('Pudukkottai DPC', 'Pudukkottai, Tamil Nadu', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), TRUE);

-- 7 days x 4 slots per center. Slot 1 of day 1 at center 1 is pre-filled to demo "slot full".
INSERT INTO time_slots (center_id, slot_date, start_time, end_time, capacity, booked)
SELECT c.id, DATE_ADD(CURDATE(), INTERVAL d.n DAY), t.s, t.e, 20,
       CASE WHEN c.id = 1 AND d.n = 1 AND t.s = '08:00:00' THEN 20 ELSE 0 END
FROM procurement_centers c
CROSS JOIN (SELECT 1 n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6 UNION SELECT 7) d
CROSS JOIN (SELECT '08:00:00' s, '10:00:00' e UNION SELECT '10:00:00','12:00:00'
            UNION SELECT '13:00:00','15:00:00' UNION SELECT '15:00:00','17:00:00') t;
