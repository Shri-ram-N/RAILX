-- RAILX demo dataset
-- Run this ONLY after:
--   1. Clearing railx (not railx_test).
--   2. Starting RAILX and completing bootstrap admin setup.
--   3. Registering the demo passenger with shriram@gmail.com.
--
-- This script inserts railway master data plus 8 booking scenarios for that
-- passenger. Train schedules and inventory are illustrative demo data, not
-- official live railway timetables or availability.
--
-- Usage:
--   mysql -u root -p railx < railx_demo_seed.sql

USE railx;

SET @demo_email = 'shriram@gmail.com';
SET @demo_user_id = (
    SELECT id FROM users
    WHERE email = @demo_email AND role = 'PASSENGER' AND status = 'ACTIVE'
    LIMIT 1
);
SET @demo_profile_id = (
    SELECT passenger_profile_id FROM passenger_profiles
    WHERE user_id = @demo_user_id
    ORDER BY passenger_profile_id
    LIMIT 1
);

-- Stop if the passenger has not been registered or has no profile.
DROP PROCEDURE IF EXISTS validate_railx_demo_user;
DELIMITER //
CREATE PROCEDURE validate_railx_demo_user()
BEGIN
    IF @demo_user_id IS NULL OR @demo_profile_id IS NULL THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Register shriram@gmail.com in RAILX first and ensure the passenger profile exists.';
    END IF;
END//
DELIMITER ;
CALL validate_railx_demo_user();
DROP PROCEDURE validate_railx_demo_user;

START TRANSACTION;

-- ---------------------------------------------------------------------------
-- 1. Stations
-- ---------------------------------------------------------------------------
INSERT INTO stations (station_code, station_name, city, status) VALUES
('MAS', 'MGR Chennai Central', 'Chennai', 'ACTIVE'),
('AJJ', 'Arakkonam Junction', 'Arakkonam', 'ACTIVE'),
('KPD', 'Katpadi Junction', 'Vellore', 'ACTIVE'),
('SA',  'Salem Junction', 'Salem', 'ACTIVE'),
('ED',  'Erode Junction', 'Erode', 'ACTIVE'),
('CBE', 'Coimbatore Junction', 'Coimbatore', 'ACTIVE'),
('MS',  'Chennai Egmore', 'Chennai', 'ACTIVE'),
('TPJ', 'Tiruchirappalli Junction', 'Tiruchirappalli', 'ACTIVE'),
('DG',  'Dindigul Junction', 'Dindigul', 'ACTIVE'),
('MDU', 'Madurai Junction', 'Madurai', 'ACTIVE');

SET @mas = (SELECT station_id FROM stations WHERE station_code = 'MAS');
SET @ajj = (SELECT station_id FROM stations WHERE station_code = 'AJJ');
SET @kpd = (SELECT station_id FROM stations WHERE station_code = 'KPD');
SET @sa  = (SELECT station_id FROM stations WHERE station_code = 'SA');
SET @ed  = (SELECT station_id FROM stations WHERE station_code = 'ED');
SET @cbe = (SELECT station_id FROM stations WHERE station_code = 'CBE');
SET @ms  = (SELECT station_id FROM stations WHERE station_code = 'MS');
SET @tpj = (SELECT station_id FROM stations WHERE station_code = 'TPJ');
SET @dg  = (SELECT station_id FROM stations WHERE station_code = 'DG');
SET @mdu = (SELECT station_id FROM stations WHERE station_code = 'MDU');

-- ---------------------------------------------------------------------------
-- 2. Trains and illustrative future runs
-- ---------------------------------------------------------------------------
INSERT INTO trains (train_number, train_name, train_type, status) VALUES
('12673', 'Cheran Express', 'SUPERFAST', 'ACTIVE'),
('12675', 'Kovai Express', 'SUPERFAST', 'ACTIVE'),
('12635', 'Vaigai Express', 'SUPERFAST', 'ACTIVE');

SET @cheran = (SELECT id FROM trains WHERE train_number = '12673');
SET @kovai = (SELECT id FROM trains WHERE train_number = '12675');
SET @vaigai = (SELECT id FROM trains WHERE train_number = '12635');

-- Use future demo dates relative to the current date. Adjust if running later.
INSERT INTO train_runs
(train_id, journey_date, arrival_datetime, departure_datetime, status, source_station_id, destination_station_id)
VALUES
(@cheran, '2026-12-20', '2026-12-21 05:30:00', '2026-12-20 22:00:00', 'SCHEDULED', @mas, @cbe),
(@kovai,  '2026-12-21', '2026-12-21 13:15:00', '2026-12-21 06:10:00', 'SCHEDULED', @mas, @cbe),
(@vaigai, '2026-12-22', '2026-12-22 21:30:00', '2026-12-22 13:50:00', 'SCHEDULED', @ms, @mdu);

SET @run_cheran = (SELECT train_run_id FROM train_runs WHERE train_id = @cheran AND journey_date = '2026-12-20');
SET @run_kovai  = (SELECT train_run_id FROM train_runs WHERE train_id = @kovai AND journey_date = '2026-12-21');
SET @run_vaigai = (SELECT train_run_id FROM train_runs WHERE train_id = @vaigai AND journey_date = '2026-12-22');

-- ---------------------------------------------------------------------------
-- 3. Complete routes (times are illustrative)
-- ---------------------------------------------------------------------------
INSERT INTO train_stops (train_run_id, station_id, stop_sequence, arrival_time, departure_time, day_offset) VALUES
(@run_cheran, @mas, 1, NULL,       '22:00:00', 0),
(@run_cheran, @ajj, 2, '23:05:00', '23:07:00', 0),
(@run_cheran, @kpd, 3, '00:05:00', '00:07:00', 1),
(@run_cheran, @sa,  4, '03:15:00', '03:17:00', 1),
(@run_cheran, @ed,  5, '04:10:00', '04:12:00', 1),
(@run_cheran, @cbe, 6, '05:30:00', NULL,       1),

(@run_kovai, @mas, 1, NULL,       '06:10:00', 0),
(@run_kovai, @ajj, 2, '07:15:00', '07:17:00', 0),
(@run_kovai, @kpd, 3, '08:10:00', '08:12:00', 0),
(@run_kovai, @sa,  4, '11:10:00', '11:12:00', 0),
(@run_kovai, @ed,  5, '12:00:00', '12:02:00', 0),
(@run_kovai, @cbe, 6, '13:15:00', NULL,       0),

(@run_vaigai, @ms,  1, NULL,       '13:50:00', 0),
(@run_vaigai, @tpj, 2, '19:00:00', '19:05:00', 0),
(@run_vaigai, @dg,  3, '20:20:00', '20:22:00', 0),
(@run_vaigai, @mdu, 4, '21:30:00', NULL,       0);

SET @cheran_from = (SELECT id FROM train_stops WHERE train_run_id = @run_cheran AND stop_sequence = 1);
SET @cheran_to   = (SELECT id FROM train_stops WHERE train_run_id = @run_cheran AND stop_sequence = 6);
SET @kovai_from  = (SELECT id FROM train_stops WHERE train_run_id = @run_kovai AND stop_sequence = 1);
SET @kovai_to    = (SELECT id FROM train_stops WHERE train_run_id = @run_kovai AND stop_sequence = 6);
SET @vaigai_from = (SELECT id FROM train_stops WHERE train_run_id = @run_vaigai AND stop_sequence = 1);
SET @vaigai_to   = (SELECT id FROM train_stops WHERE train_run_id = @run_vaigai AND stop_sequence = 4);

-- ---------------------------------------------------------------------------
-- 4. Coaches and berths
-- ---------------------------------------------------------------------------
INSERT INTO coaches (train_id, coach_number, class_type) VALUES
(@cheran, 'S1', 'SL'),
(@cheran, 'S2', 'SL'),
(@cheran, 'B1', 'THREE_AC'),
(@cheran, 'A1', 'TWO_AC'),
(@cheran, 'H1', 'FIRST_AC'),
(@cheran, 'D1', 'SECOND_SITTING'),
(@vaigai, 'D1', 'SECOND_SITTING');

-- Demo inventory is intentionally focused on supported schema classes.

SET @s1 = (SELECT id FROM coaches WHERE train_id = @cheran AND coach_number = 'S1');
SET @s2 = (SELECT id FROM coaches WHERE train_id = @cheran AND coach_number = 'S2');
SET @b1 = (SELECT id FROM coaches WHERE train_id = @cheran AND coach_number = 'B1');
SET @a1 = (SELECT id FROM coaches WHERE train_id = @cheran AND coach_number = 'A1');
SET @h1 = (SELECT id FROM coaches WHERE train_id = @cheran AND coach_number = 'H1');
SET @d1 = (SELECT id FROM coaches WHERE train_id = @cheran AND coach_number = 'D1');

INSERT INTO berths (coach_id, berth_number, berth_type, rac_eligible, rac_capacity) VALUES
(@s1, 1, 'LOWER',      FALSE, 0),
(@s1, 2, 'MIDDLE',     FALSE, 0),
(@s1, 3, 'UPPER',      FALSE, 0),
(@s1, 4, 'LOWER',      FALSE, 0),
(@s1, 5, 'MIDDLE',     FALSE, 0),
(@s1, 6, 'UPPER',      FALSE, 0),
(@s1, 7, 'SIDE_LOWER', TRUE,  2),
(@s1, 8, 'SIDE_UPPER', TRUE,  2),
(@s2, 1, 'LOWER',      FALSE, 0),
(@s2, 2, 'MIDDLE',     FALSE, 0),
(@b1, 1, 'LOWER',      FALSE, 0),
(@b1, 2, 'UPPER',      FALSE, 0),
(@a1, 1, 'LOWER',      FALSE, 0),
(@h1, 1, 'LOWER',      FALSE, 0),
(@d1, 1, 'SEAT',       FALSE, 0),
(@d1, 2, 'SEAT',       FALSE, 0);

SET @berth1 = (SELECT id FROM berths WHERE coach_id = @s1 AND berth_number = 1);
SET @berth2 = (SELECT id FROM berths WHERE coach_id = @s1 AND berth_number = 2);
SET @berth3 = (SELECT id FROM berths WHERE coach_id = @s1 AND berth_number = 3);
SET @berth4 = (SELECT id FROM berths WHERE coach_id = @s1 AND berth_number = 4);
SET @berth5 = (SELECT id FROM berths WHERE coach_id = @s1 AND berth_number = 5);
SET @berth6 = (SELECT id FROM berths WHERE coach_id = @s1 AND berth_number = 6);
SET @berth7 = (SELECT id FROM berths WHERE coach_id = @s1 AND berth_number = 7);

-- ---------------------------------------------------------------------------
-- 5. Bookings: all attached to shriram@gmail.com
-- ---------------------------------------------------------------------------

-- Booking 1: CONFIRMED, two passengers, successful UPI payment.
INSERT INTO bookings
(pnr, user_id, train_run_id, source_stop_id, destination_stop_id, travel_class, booking_status, payment_status, total_fare, created_at, payment_deadline)
VALUES
('RLX126730001', @demo_user_id, @run_cheran, @cheran_from, @cheran_to, 'SL', 'CONFIRMED', 'SUCCESS', 900.00, NOW() - INTERVAL 5 DAY, NULL);
SET @booking1 = LAST_INSERT_ID();

INSERT INTO booking_passengers
(booking_id, passenger_profile_id, passenger_name, passenger_age, passenger_gender, reservation_status, queue_position, fare)
VALUES
(@booking1, @demo_profile_id, 'Shriram Kumar', 26, 'MALE', 'CONFIRMED', NULL, 450.00),
(@booking1, NULL, 'Kavitha Shriram', 24, 'FEMALE', 'CONFIRMED', NULL, 450.00);
SET @bp11 = LAST_INSERT_ID();
SET @bp12 = LAST_INSERT_ID() + 1;

INSERT INTO seat_allocations
(booking_passenger_id, train_run_id, berth_id, allocation_type, rac_position, from_sequence, to_sequence, status)
VALUES
(@bp11, @run_cheran, @berth1, 'CONFIRMED', NULL, 1, 6, 'ACTIVE'),
(@bp12, @run_cheran, @berth2, 'CONFIRMED', NULL, 1, 6, 'ACTIVE');

INSERT INTO payments
(booking_id, transaction_reference, idempotency_key, payment_method, amount, payment_status, created_at)
VALUES
(@booking1, 'DEMO-TXN-0001', 'DEMO-IDEM-0001', 'UPI', 900.00, 'SUCCESS', NOW() - INTERVAL 5 DAY);

-- Booking 2: CONFIRMED after a failed card attempt and successful retry.
INSERT INTO bookings
(pnr, user_id, train_run_id, source_stop_id, destination_stop_id, travel_class, booking_status, payment_status, total_fare, created_at, payment_deadline)
VALUES
('RLX126730002', @demo_user_id, @run_cheran, @cheran_from, @cheran_to, 'SL', 'CONFIRMED', 'SUCCESS', 450.00, NOW() - INTERVAL 4 DAY, NULL);
SET @booking2 = LAST_INSERT_ID();

INSERT INTO booking_passengers
(booking_id, passenger_profile_id, passenger_name, passenger_age, passenger_gender, reservation_status, queue_position, fare)
VALUES
(@booking2, NULL, 'Arun Kumar', 31, 'MALE', 'CONFIRMED', NULL, 450.00);
SET @bp21 = LAST_INSERT_ID();

INSERT INTO seat_allocations
(booking_passenger_id, train_run_id, berth_id, allocation_type, rac_position, from_sequence, to_sequence, status)
VALUES
(@bp21, @run_cheran, @berth3, 'CONFIRMED', NULL, 1, 6, 'ACTIVE');

INSERT INTO payments
(booking_id, transaction_reference, idempotency_key, payment_method, amount, payment_status, created_at)
VALUES
(@booking2, 'DEMO-TXN-0002-F', 'DEMO-IDEM-0002-F', 'CARD', 450.00, 'FAILED', NOW() - INTERVAL 4 DAY),
(@booking2, 'DEMO-TXN-0002-S', 'DEMO-IDEM-0002-S', 'CARD', 450.00, 'SUCCESS', NOW() - INTERVAL 4 DAY);

-- Booking 3: CONFIRMED, net banking.
INSERT INTO bookings
(pnr, user_id, train_run_id, source_stop_id, destination_stop_id, travel_class, booking_status, payment_status, total_fare, created_at, payment_deadline)
VALUES
('RLX126730003', @demo_user_id, @run_cheran, @cheran_from, @cheran_to, 'SL', 'CONFIRMED', 'SUCCESS', 450.00, NOW() - INTERVAL 3 DAY, NULL);
SET @booking3 = LAST_INSERT_ID();

INSERT INTO booking_passengers
(booking_id, passenger_profile_id, passenger_name, passenger_age, passenger_gender, reservation_status, queue_position, fare)
VALUES
(@booking3, NULL, 'Meena Devi', 29, 'FEMALE', 'CONFIRMED', NULL, 450.00);
SET @bp31 = LAST_INSERT_ID();

INSERT INTO seat_allocations
(booking_passenger_id, train_run_id, berth_id, allocation_type, rac_position, from_sequence, to_sequence, status)
VALUES
(@bp31, @run_cheran, @berth4, 'CONFIRMED', NULL, 1, 6, 'ACTIVE');

INSERT INTO payments
(booking_id, transaction_reference, idempotency_key, payment_method, amount, payment_status)
VALUES
(@booking3, 'DEMO-TXN-0003', 'DEMO-IDEM-0003', 'NET_BANKING', 450.00, 'SUCCESS');

-- Booking 4: RAC, position 1, successful payment.
INSERT INTO bookings
(pnr, user_id, train_run_id, source_stop_id, destination_stop_id, travel_class, booking_status, payment_status, total_fare, created_at, payment_deadline)
VALUES
('RLX126730004', @demo_user_id, @run_cheran, @cheran_from, @cheran_to, 'SL', 'CONFIRMED', 'SUCCESS', 450.00, NOW() - INTERVAL 2 DAY, NULL);
SET @booking4 = LAST_INSERT_ID();

INSERT INTO booking_passengers
(booking_id, passenger_profile_id, passenger_name, passenger_age, passenger_gender, reservation_status, queue_position, fare)
VALUES
(@booking4, NULL, 'Vignesh Raj', 22, 'MALE', 'RAC', NULL, 450.00);
SET @bp41 = LAST_INSERT_ID();

INSERT INTO seat_allocations
(booking_passenger_id, train_run_id, berth_id, allocation_type, rac_position, from_sequence, to_sequence, status)
VALUES
(@bp41, @run_cheran, @berth7, 'RAC', 1, 1, 6, 'ACTIVE');

INSERT INTO payments
(booking_id, transaction_reference, idempotency_key, payment_method, amount, payment_status)
VALUES
(@booking4, 'DEMO-TXN-0004', 'DEMO-IDEM-0004', 'UPI', 450.00, 'SUCCESS');

-- Booking 5: WAITLISTED, two passengers in queue positions 1 and 2.
INSERT INTO bookings
(pnr, user_id, train_run_id, source_stop_id, destination_stop_id, travel_class, booking_status, payment_status, total_fare, created_at, payment_deadline)
VALUES
('RLX126730005', @demo_user_id, @run_cheran, @cheran_from, @cheran_to, 'SL', 'CONFIRMED', 'SUCCESS', 900.00, NOW() - INTERVAL 2 DAY, NULL);
SET @booking5 = LAST_INSERT_ID();

INSERT INTO booking_passengers
(booking_id, passenger_profile_id, passenger_name, passenger_age, passenger_gender, reservation_status, queue_position, fare)
VALUES
(@booking5, NULL, 'Sathish Babu', 35, 'MALE', 'WAITLISTED', 1, 450.00),
(@booking5, NULL, 'Priya Sathish', 32, 'FEMALE', 'WAITLISTED', 2, 450.00);

INSERT INTO payments
(booking_id, transaction_reference, idempotency_key, payment_method, amount, payment_status)
VALUES
(@booking5, 'DEMO-TXN-0005', 'DEMO-IDEM-0005', 'UPI', 900.00, 'SUCCESS');

-- Booking 6: PARTIALLY_CANCELLED; one active confirmed passenger and one cancelled.
INSERT INTO bookings
(pnr, user_id, train_run_id, source_stop_id, destination_stop_id, travel_class, booking_status, payment_status, total_fare, created_at, payment_deadline)
VALUES
('RLX126730006', @demo_user_id, @run_cheran, @cheran_from, @cheran_to, 'SL', 'PARTIALLY_CANCELLED', 'SUCCESS', 900.00, NOW() - INTERVAL 1 DAY, NULL);
SET @booking6 = LAST_INSERT_ID();

INSERT INTO booking_passengers
(booking_id, passenger_profile_id, passenger_name, passenger_age, passenger_gender, reservation_status, queue_position, fare)
VALUES
(@booking6, NULL, 'Karthik S', 28, 'MALE', 'CONFIRMED', NULL, 450.00),
(@booking6, NULL, 'Divya Karthik', 27, 'FEMALE', 'CANCELLED', NULL, 450.00);
SET @bp61 = LAST_INSERT_ID();
SET @bp62 = LAST_INSERT_ID() + 1;

INSERT INTO seat_allocations
(booking_passenger_id, train_run_id, berth_id, allocation_type, rac_position, from_sequence, to_sequence, status)
VALUES
(@bp61, @run_cheran, @berth5, 'CONFIRMED', NULL, 1, 6, 'ACTIVE'),
(@bp62, @run_cheran, @berth6, 'CONFIRMED', NULL, 1, 6, 'CANCELLED');

INSERT INTO payments
(booking_id, transaction_reference, idempotency_key, payment_method, amount, payment_status)
VALUES
(@booking6, 'DEMO-TXN-0006', 'DEMO-IDEM-0006', 'CARD', 900.00, 'SUCCESS');

-- Booking 7: fully CANCELLED after successful payment.
INSERT INTO bookings
(pnr, user_id, train_run_id, source_stop_id, destination_stop_id, travel_class, booking_status, payment_status, total_fare, created_at, payment_deadline)
VALUES
('RLX126730007', @demo_user_id, @run_cheran, @cheran_from, @cheran_to, 'SL', 'CANCELLED', 'SUCCESS', 450.00, NOW() - INTERVAL 6 HOUR, NULL);
SET @booking7 = LAST_INSERT_ID();

INSERT INTO booking_passengers
(booking_id, passenger_profile_id, passenger_name, passenger_age, passenger_gender, reservation_status, queue_position, fare)
VALUES
(@booking7, NULL, 'Ramesh B', 40, 'MALE', 'CANCELLED', NULL, 450.00);
SET @bp71 = LAST_INSERT_ID();

INSERT INTO seat_allocations
(booking_passenger_id, train_run_id, berth_id, allocation_type, rac_position, from_sequence, to_sequence, status)
VALUES
(@bp71, @run_cheran, @berth6, 'CONFIRMED', NULL, 1, 6, 'CANCELLED');

INSERT INTO payments
(booking_id, transaction_reference, idempotency_key, payment_method, amount, payment_status)
VALUES
(@booking7, 'DEMO-TXN-0007', 'DEMO-IDEM-0007', 'WALLET', 450.00, 'SUCCESS');

-- Booking 8: PENDING_PAYMENT with a future deadline; scheduler should not expire it.
INSERT INTO bookings
(pnr, user_id, train_run_id, source_stop_id, destination_stop_id, travel_class, booking_status, payment_status, total_fare, created_at, payment_deadline)
VALUES
('RLX126730008', @demo_user_id, @run_cheran, @cheran_from, @cheran_to, 'SL', 'PENDING_PAYMENT', 'PENDING', 450.00, NOW(), NOW() + INTERVAL 30 MINUTE);
SET @booking8 = LAST_INSERT_ID();

INSERT INTO booking_passengers
(booking_id, passenger_profile_id, passenger_name, passenger_age, passenger_gender, reservation_status, queue_position, fare)
VALUES
(@booking8, NULL, 'Prakash M', 25, 'MALE', 'CONFIRMED', NULL, 450.00);
SET @bp81 = LAST_INSERT_ID();

INSERT INTO seat_allocations
(booking_passenger_id, train_run_id, berth_id, allocation_type, rac_position, from_sequence, to_sequence, status)
VALUES
(@bp81, @run_cheran, @berth6, 'CONFIRMED', NULL, 1, 6, 'ACTIVE');

INSERT INTO payments
(booking_id, transaction_reference, idempotency_key, payment_method, amount, payment_status)
VALUES
(@booking8, 'DEMO-TXN-0008', 'DEMO-IDEM-0008', 'UPI', 450.00, 'PENDING');

COMMIT;

-- ---------------------------------------------------------------------------
-- 6. Quick verification
-- ---------------------------------------------------------------------------
SELECT t.train_number, t.train_name, tr.journey_date, tr.status
FROM train_runs tr
JOIN trains t ON t.id = tr.train_id
ORDER BY tr.journey_date;

SELECT b.pnr, b.booking_status, b.payment_status, b.total_fare,
       COUNT(bp.id) AS passenger_count
FROM bookings b
JOIN users u ON u.id = b.user_id
LEFT JOIN booking_passengers bp ON bp.booking_id = b.id
WHERE u.email = @demo_email
GROUP BY b.id, b.pnr, b.booking_status, b.payment_status, b.total_fare
ORDER BY b.id;

SELECT b.pnr, bp.passenger_name, bp.reservation_status, bp.queue_position,
       sa.allocation_type, sa.rac_position, sa.status AS allocation_status
FROM bookings b
JOIN users u ON u.id = b.user_id
JOIN booking_passengers bp ON bp.booking_id = b.id
LEFT JOIN seat_allocations sa ON sa.booking_passenger_id = bp.id
WHERE u.email = @demo_email
ORDER BY b.id, bp.id;
